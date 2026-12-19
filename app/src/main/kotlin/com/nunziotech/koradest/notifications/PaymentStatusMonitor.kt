package com.nunziotech.koradest.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.nunziotech.koradest.MainActivity
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.domain.calc.InstallmentStage
import com.nunziotech.koradest.core.domain.calc.NextPaymentForecaster
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.security.SecurePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class PaymentStatusMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val noipa: NoipaRepository,
    private val settings: SettingsRepository,
    private val preferences: SecurePreferences,
    private val clock: Clock,
) {

    suspend fun evaluateAndNotify(allowRemoteVerify: Boolean) {
        if (!hasNotificationPermission(context)) return
        if (!settings.observe().first().reminders) return
        val session = noipa.observeSession().first()
        if (allowRemoteVerify && session is SessionState.Active) {
            noipa.verifyPendingInstallments()
        }
        val archive = noipa.observeArchive().first()
        val snapshot = noipa.observeSnapshot().first()
        val today = LocalDate.now(clock)
        checkEstimate(snapshot.payslips, snapshot.upcomingPayments, today)
        val reports = SchoolRecords.evaluateInstallments(
            rows = archive.school,
            paymentDetails = archive.payments,
            payslips = snapshot.payslips,
            today = today,
            installmentDetails = archive.installmentDetails,
        )
        val currentMap = reports.associate { report ->
            SchoolRecords.periodKey(report.period) to "${report.stage.name}|${report.payableOn?.toString().orEmpty()}"
        }
        val previousRaw = preferences.getString(KeyInstallmentDigest)
        val serialized = encodeDigest(currentMap)
        if (previousRaw == null) {
            if (currentMap.isNotEmpty()) {
                preferences.putString(KeyInstallmentDigest, serialized)
            }
            return
        }
        val previousMap = decodeDigest(previousRaw)
        var newDateDetected = false
        var stageAdvanced = false
        for ((periodKey, currentValue) in currentMap) {
            val previousValue = previousMap[periodKey] ?: continue
            if (previousValue == currentValue) continue
            val prevParts = previousValue.split('|')
            val currParts = currentValue.split('|')
            val prevStage = prevParts.getOrNull(0)?.let(::parseStage)
            val currStage = currParts.getOrNull(0)?.let(::parseStage)
            val prevDate = prevParts.getOrNull(1).orEmpty()
            val currDate = currParts.getOrNull(1).orEmpty()
            if (prevDate.isBlank() && currDate.isNotBlank()) {
                newDateDetected = true
            }
            if (prevStage != null && currStage != null && stageRank(currStage) > stageRank(prevStage) &&
                currStage in NotifiableStages
            ) {
                stageAdvanced = true
            }
        }
        preferences.putString(KeyInstallmentDigest, serialized)
        when {
            newDateDetected -> postNotification(
                id = NotificationIdDate,
                titleRes = R.string.notif_payment_date_title,
                textRes = R.string.notif_payment_date_text,
            )
            stageAdvanced -> postNotification(
                id = NotificationIdStage,
                titleRes = R.string.notif_payment_stage_title,
                textRes = R.string.notif_payment_stage_text,
            )
            allowRemoteVerify && session is SessionState.SignedOut && reports.any { it.isPending } -> {
                maybeNotifyPendingCheck(today)
            }
        }
    }

    private suspend fun checkEstimate(
        payslips: List<com.nunziotech.koradest.core.model.Payslip>,
        upcoming: List<com.nunziotech.koradest.core.model.UpcomingPayment>,
        today: LocalDate,
    ) {
        val stored = preferences.getString(KeyEstimate)?.split('|')
        val month = stored?.getOrNull(0)?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        val estimated = stored?.getOrNull(1)?.toLongOrNull()
        if (month != null && estimated != null) {
            val real = upcoming.filter { payment -> payment.payableOn?.let(YearMonth::from) == month }.sumOf { it.netCents }
                .takeIf { it > 0L }
                ?: payslips.filter { it.referenceMonth == month }.sumOf { it.netCents }.takeIf { it > 0L }
            if (real != null) {
                val diff = real - estimated
                val text = context.getString(
                    R.string.notif_estimate_text,
                    MoneyFormatter.format(real),
                    MoneyFormatter.format(kotlin.math.abs(diff)),
                    context.getString(if (diff >= 0L) R.string.notif_estimate_more else R.string.notif_estimate_less),
                )
                postNotification(NotificationIdEstimate, R.string.notif_estimate_title, R.string.notif_estimate_title, text)
                preferences.remove(KeyEstimate)
                return
            }
        }
        val forecast = NextPaymentForecaster.forecast(payslips, today) ?: return
        preferences.putString(KeyEstimate, "${forecast.month}|${forecast.expectedNetCents}")
    }

    private suspend fun maybeNotifyPendingCheck(today: LocalDate) {
        val lastDay = preferences.getString(KeyLastNudgeDay)?.toLongOrNull() ?: 0L
        val todayEpoch = today.toEpochDay()
        if (todayEpoch - lastDay < NudgeCooldownDays) return
        preferences.putString(KeyLastNudgeDay, todayEpoch.toString())
        postNotification(
            id = NotificationIdPendingNudge,
            titleRes = R.string.notif_pending_check_title,
            textRes = R.string.notif_pending_check_text,
        )
    }

    private fun postNotification(id: Int, titleRes: Int, textRes: Int, textOverride: String? = null) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            manager.createNotificationChannel(
                NotificationChannel(
                    ChannelPaymentUpdates,
                    context.getString(R.string.notif_channel_updates),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.notif_channel_updates_description)
                },
            )
            val open = PendingIntent.getActivity(
                context,
                id,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = Notification.Builder(context, ChannelPaymentUpdates)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(context.getString(titleRes))
                .setContentText(textOverride ?: context.getString(textRes))
                .setCategory(Notification.CATEGORY_STATUS)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            manager.notify(id, notification)
        }
    }

    private fun encodeDigest(map: Map<String, String>): String =
        map.entries.sortedBy { it.key }.joinToString(";") { "${it.key}=${it.value}" }

    private fun decodeDigest(raw: String): Map<String, String> =
        raw.split(';').mapNotNull { entry ->
            val idx = entry.indexOf('=')
            if (idx <= 0) null else entry.substring(0, idx) to entry.substring(idx + 1)
        }.toMap()

    private fun parseStage(name: String): InstallmentStage? =
        InstallmentStage.entries.firstOrNull { it.name == name }

    private fun stageRank(stage: InstallmentStage): Int = when (stage) {
        InstallmentStage.ELABORATING -> 0
        InstallmentStage.SCHOOL_AUTHORIZED -> 1
        InstallmentStage.WAITING_FUNDS -> 2
        InstallmentStage.PAYMENT_AUTHORIZED -> 3
        InstallmentStage.PAID -> 4
        InstallmentStage.CANCELLED_OR_BLOCKED -> -1
    }

    companion object {
        private const val KeyInstallmentDigest = "notif_installment_digest"
        private const val KeyLastNudgeDay = "notif_last_pending_nudge_day"
        private const val ChannelPaymentUpdates = "noipa_payment_updates"
        private const val NotificationIdDate = 401
        private const val NotificationIdStage = 402
        private const val NotificationIdPendingNudge = 403
        private const val NotificationIdEstimate = 404
        private const val KeyEstimate = "notif_payment_estimate"
        private const val NudgeCooldownDays = 3L
        private val NotifiableStages = setOf(
            InstallmentStage.SCHOOL_AUTHORIZED,
            InstallmentStage.PAYMENT_AUTHORIZED,
            InstallmentStage.PAID,
        )

        fun hasNotificationPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
}
