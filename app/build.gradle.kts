plugins {
    alias(libs.plugins.koradest.android.application)
    alias(libs.plugins.koradest.android.compose)
    alias(libs.plugins.koradest.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.nunziotech.koradest"

    defaultConfig {
        applicationId = "com.nunziotech.koradest"
        versionCode = providers.gradleProperty("versionCode").map(String::toInt).getOrElse(2)
        versionName = providers.gradleProperty("versionName").getOrElse("2.0.0")
    }

    val keystorePath = providers.environmentVariable("KORADEST_KEYSTORE_PATH").orNull
    if (keystorePath != null) {
        signingConfigs {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.environmentVariable("KORADEST_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("KORADEST_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("KORADEST_KEY_PASSWORD").get()
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = true
            }
        }
        buildTypes {
            release {
                signingConfig = signingConfigs.getByName("release")
            }
        }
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
    implementation(projects.feature.anagrafica)
    implementation(projects.feature.famiglia)
    implementation(projects.feature.servizi)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.androidx.biometric)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
}
