plugins {
    alias(libs.plugins.koradest.android.application)
    alias(libs.plugins.koradest.android.compose)
    alias(libs.plugins.koradest.android.hilt)
}

android {
    namespace = "com.nunziotech.koradest"

    defaultConfig {
        applicationId = "com.nunziotech.koradest"
        versionCode = 2
        versionName = "2.0.0"
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.domain)
    implementation(projects.core.data)
    implementation(projects.core.database)
    implementation(projects.core.network)
    implementation(projects.core.security)
    implementation(projects.core.designsystem)
    implementation(projects.feature.home)
    implementation(projects.feature.noipa)
    implementation(projects.feature.bilancio)
    implementation(projects.feature.scuola)
    implementation(projects.feature.assenze)
    implementation(projects.feature.privacy)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
}
