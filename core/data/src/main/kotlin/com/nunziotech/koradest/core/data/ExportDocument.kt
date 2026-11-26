@file:UseSerializers(InstantSerializer::class)

package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.AuditLogEntry
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.InstantSerializer
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.SalaryConfig
import com.nunziotech.koradest.core.model.SchoolProfile
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import kotlinx.serialization.json.Json

@Serializable
internal data class ExportDocument(
    val formatVersion: Int,
    val generatedAt: Instant,
    val school: SchoolProfile?,
    val absences: List<Absence>,
    val budgetEntries: List<BudgetEntry>,
    val salaryConfig: SalaryConfig?,
    val noipa: NoipaSnapshot,
    val consents: List<ConsentRecord>,
    val settings: AppSettings,
    val auditLog: List<AuditLogEntry>,
) {
    companion object {
        const val CurrentVersion = 1
        val Format = Json {
            prettyPrint = true
            encodeDefaults = true
        }
    }
}
