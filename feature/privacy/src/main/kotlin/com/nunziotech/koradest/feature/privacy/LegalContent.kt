package com.nunziotech.koradest.feature.privacy

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.nunziotech.koradest.core.designsystem.rich.Gradients

internal data class LegalSection(@StringRes val title: Int, @StringRes val body: Int)

internal enum class LegalDocument(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    val icon: ImageVector,
    val colors: List<Color>,
    val sections: List<LegalSection>,
) {
    PRIVACY(
        R.string.legal_privacy_title, R.string.legal_privacy_subtitle, Icons.Filled.Policy, Gradients.Ocean,
        listOf(
            LegalSection(R.string.legal_privacy_h0, R.string.legal_privacy_b0),
            LegalSection(R.string.legal_privacy_h1, R.string.legal_privacy_b1),
            LegalSection(R.string.legal_privacy_h2, R.string.legal_privacy_b2),
            LegalSection(R.string.legal_privacy_h3, R.string.legal_privacy_b3),
            LegalSection(R.string.legal_privacy_h4, R.string.legal_privacy_b4),
            LegalSection(R.string.legal_privacy_h5, R.string.legal_privacy_b5),
            LegalSection(R.string.legal_privacy_h6, R.string.legal_privacy_b6),
            LegalSection(R.string.legal_privacy_h7, R.string.legal_privacy_b7),
            LegalSection(R.string.legal_privacy_h8, R.string.legal_privacy_b8),
            LegalSection(R.string.legal_privacy_h9, R.string.legal_privacy_b9),
            LegalSection(R.string.legal_privacy_h10, R.string.legal_privacy_b10),
        ),
    ),
    RIGHTS(
        R.string.legal_rights_title, R.string.legal_rights_subtitle, Icons.Filled.Gavel, Gradients.Violet,
        listOf(
            LegalSection(R.string.legal_rights_h0, R.string.legal_rights_b0),
            LegalSection(R.string.legal_rights_h1, R.string.legal_rights_b1),
            LegalSection(R.string.legal_rights_h2, R.string.legal_rights_b2),
            LegalSection(R.string.legal_rights_h3, R.string.legal_rights_b3),
            LegalSection(R.string.legal_rights_h4, R.string.legal_rights_b4),
            LegalSection(R.string.legal_rights_h5, R.string.legal_rights_b5),
            LegalSection(R.string.legal_rights_h6, R.string.legal_rights_b6),
        ),
    ),
    TERMS(
        R.string.legal_terms_title, R.string.legal_terms_subtitle, Icons.Filled.Description, Gradients.Slate,
        listOf(
            LegalSection(R.string.legal_terms_h0, R.string.legal_terms_b0),
            LegalSection(R.string.legal_terms_h1, R.string.legal_terms_b1),
            LegalSection(R.string.legal_terms_h2, R.string.legal_terms_b2),
            LegalSection(R.string.legal_terms_h3, R.string.legal_terms_b3),
            LegalSection(R.string.legal_terms_h4, R.string.legal_terms_b4),
            LegalSection(R.string.legal_terms_h5, R.string.legal_terms_b5),
        ),
    ),
    SECURITY(
        R.string.legal_security_title, R.string.legal_security_subtitle, Icons.Filled.Security, Gradients.Emerald,
        listOf(
            LegalSection(R.string.legal_security_h0, R.string.legal_security_b0),
            LegalSection(R.string.legal_security_h1, R.string.legal_security_b1),
            LegalSection(R.string.legal_security_h2, R.string.legal_security_b2),
            LegalSection(R.string.legal_security_h3, R.string.legal_security_b3),
            LegalSection(R.string.legal_security_h4, R.string.legal_security_b4),
        ),
    ),
    COOKIES(
        R.string.legal_cookies_title, R.string.legal_cookies_subtitle, Icons.Filled.Cookie, Gradients.Sunset,
        listOf(
            LegalSection(R.string.legal_cookies_h0, R.string.legal_cookies_b0),
            LegalSection(R.string.legal_cookies_h1, R.string.legal_cookies_b1),
            LegalSection(R.string.legal_cookies_h2, R.string.legal_cookies_b2),
        ),
    ),
    DATA(
        R.string.legal_data_title, R.string.legal_data_subtitle, Icons.Filled.Storage, Gradients.Berry,
        listOf(
            LegalSection(R.string.legal_data_h0, R.string.legal_data_b0),
            LegalSection(R.string.legal_data_h1, R.string.legal_data_b1),
            LegalSection(R.string.legal_data_h2, R.string.legal_data_b2),
            LegalSection(R.string.legal_data_h3, R.string.legal_data_b3),
            LegalSection(R.string.legal_data_h4, R.string.legal_data_b4),
            LegalSection(R.string.legal_data_h5, R.string.legal_data_b5),
        ),
    ),
}
