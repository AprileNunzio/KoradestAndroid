plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.hilt)
}

android {
    namespace = "com.nunziotech.koradest.core.coins"
}

dependencies {
    implementation(projects.core.security)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.javax.inject)
}
