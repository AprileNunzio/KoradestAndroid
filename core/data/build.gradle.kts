plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.nunziotech.koradest.core.data"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.database)
    implementation(projects.core.network)
    implementation(projects.core.payslip)
    implementation(projects.core.security)
    api(projects.module.profile)
    api(projects.module.family)
    api(projects.module.schools)
    api(projects.module.scoring)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.javax.inject)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
