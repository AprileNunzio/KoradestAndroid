plugins {
    alias(libs.plugins.koradest.android.application)
    alias(libs.plugins.koradest.android.compose)
    alias(libs.plugins.koradest.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

if (layout.projectDirectory.file("google-services.json").asFile.exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

android {
    namespace = "com.nunziotech.koradest"

    val gitCommitCount = providers.exec {
        commandLine("git", "rev-list", "--count", "HEAD")
        isIgnoreExitValue = true
    }.standardOutput.asText.map { it.trim().toIntOrNull() ?: 63 }

    val resolvedVersionCode = providers.gradleProperty("versionCode")
        .map(String::toInt)
        .orElse(gitCommitCount)

    val resolvedVersionName = providers.gradleProperty("versionName")
        .orElse(resolvedVersionCode.map { "2.0.$it" })

    defaultConfig {
        applicationId = "com.nunziotech.koradest"
        versionCode = resolvedVersionCode.get()
        versionName = resolvedVersionName.get()
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    buildTypes {
        getByName("release") {
            ndk { debugSymbolLevel = "SYMBOL_TABLE" }
        }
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

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.module.profile)
    implementation(projects.core.domain)
    implementation(projects.core.data)
    implementation(projects.core.database)
    implementation(projects.core.network)
    implementation(projects.core.coins)
    implementation(projects.core.security)
    implementation(projects.core.designsystem)
    implementation(projects.feature.home)
    implementation(projects.feature.noipa)
    implementation(projects.feature.bilancio)
    implementation(projects.feature.assenze)
    implementation(projects.feature.privacy)
    implementation(projects.feature.anagrafica)
    implementation(projects.feature.servizi)
    implementation(projects.feature.gioco)
    implementation(projects.feature.giochi)
    implementation(projects.feature.blocchi)
    implementation(projects.feature.gemme)
    implementation(projects.feature.scopa)
    implementation(projects.feature.korapet)
    implementation(projects.core.games)
    implementation(projects.core.notices)
    implementation(projects.core.appupdate)
    implementation(projects.core.push)
    implementation(projects.core.inbox)
    implementation(projects.feature.inbox)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.androidx.biometric)
    implementation(projects.core.ai.api)
    implementation(projects.core.ai.fallback)
    implementation(projects.core.ai.nano)
    implementation(projects.core.ai.orchestrator)
    implementation(projects.module.schoollaws)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
