plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.compose)
}

android {
    namespace = "com.nunziotech.koradest.core.designsystem"
}

dependencies {
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material3.adaptive.navigation.suite)
    api(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.collections.immutable)
}
