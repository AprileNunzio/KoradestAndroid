plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.nunziotech.koradest.core.ai.orchestrator"
}

dependencies {
    api(projects.core.ai.api)
    implementation(projects.core.domain)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.javax.inject)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
