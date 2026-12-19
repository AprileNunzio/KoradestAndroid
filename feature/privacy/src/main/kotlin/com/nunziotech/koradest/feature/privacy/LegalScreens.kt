package com.nunziotech.koradest.feature.privacy

import android.content.Intent
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.core.net.toUri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val GaranteSite = "https://www.garanteprivacy.it"
private val Licences = listOf("licenses/sqlcipher.txt", "licenses/apache-2.0.txt")

internal fun LazyListScope.legalDocument(document: LegalDocument) {
    item(key = "legal-hero") {
        GradientCard(colors = document.colors, modifier = Modifier.appear(0), watermark = document.icon) {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                GlassBadge(document.icon)
                Text(
                    stringResource(document.title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                )
                Text(stringResource(document.subtitle), style = MaterialTheme.typography.bodyLarge, color = OnGradient)
            }
        }
    }
    items(document.sections.size, key = { "legal-$it" }) { index ->
        TextBlock(
            stringResource(document.sections[index].title),
            stringResource(document.sections[index].body),
        )
    }
    if (document == LegalDocument.RIGHTS || document == LegalDocument.PRIVACY) {
        item(key = "garante") { GaranteButton() }
    }
}

@Composable
private fun AppDetails() {
    val context = LocalContext.current
    val info = context.applicationInfo
    Text(
        stringResource(R.string.about_package, context.packageName),
        style = MaterialTheme.typography.bodyMedium,
        color = OnGradient,
    )
    Text(
        stringResource(R.string.about_android, androidName(info.minSdkVersion), androidName(info.targetSdkVersion)),
        style = MaterialTheme.typography.bodyMedium,
        color = OnGradient,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ExpressiveFilledTonalButton(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_LOCALE_SETTINGS, "package:${context.packageName}".toUri()),
                    )
                }
            },
            modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
        ) { Text(stringResource(R.string.about_language)) }
    }
}

private fun androidName(sdk: Int): String = when (sdk) {
    30 -> "11"
    31, 32 -> "12"
    33 -> "13"
    34 -> "14"
    35 -> "15"
    36 -> "16"
    37 -> "17"
    else -> "API $sdk"
}

@Composable
private fun TextBlock(title: String, body: String, modifier: Modifier = Modifier) {
    SurfaceCard(modifier = modifier) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun GaranteButton() {
    val uris = LocalUriHandler.current
    ExpressiveFilledTonalButton(
        onClick = { runCatching { uris.openUri(GaranteSite) } },
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(stringResource(R.string.settings_garante))
    }
}

internal fun LazyListScope.licencesPage() {
    item(key = "licences-intro") {
        TextBlock(stringResource(R.string.settings_licenses), stringResource(R.string.settings_licenses_intro))
    }
    items(Licences.size, key = { Licences[it] }) { index -> LicenceText(Licences[index]) }
}

@Composable
private fun LicenceText(path: String) {
    val assets = LocalContext.current.assets
    val text by produceState(initialValue = "", path) {
        value = withContext(Dispatchers.IO) {
            try {
                assets.open(path).bufferedReader().use { it.readText() }
            } catch (_: IOException) {
                ""
            }
        }
    }
    SurfaceCard {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(Spacing.M),
        )
    }
}

internal fun LazyListScope.aboutPage(version: String) {
    item(key = "about") {
        GradientCard(colors = Gradients.Hero, modifier = Modifier.appear(0), watermark = Icons.Filled.Hub) {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                GlassBadge(Icons.Filled.Hub)
                FittedSingleLineText(
                    text = "KORADEST",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = OnGradient,
                    minFontSize = 18.sp,
                )
                Text(
                    stringResource(R.string.settings_name_meaning),
                    style = MaterialTheme.typography.titleMedium,
                    color = OnGradient,
                )
                Text(stringResource(R.string.settings_author), style = MaterialTheme.typography.bodyLarge, color = OnGradient)
                Text(
                    stringResource(R.string.settings_version, version),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient,
                )
                AppDetails()
            }
        }
    }
}
