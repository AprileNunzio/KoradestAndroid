plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.hilt)
}

android {
    namespace = "com.nunziotech.koradest.core.ai.nano"
}

dependencies {
    api(projects.core.ai.api)
    implementation(projects.core.ai.fallback)
    implementation(libs.mlkit.genai.prompt)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.javax.inject)
}
