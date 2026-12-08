plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.hilt)
}

android {
    namespace = "com.nunziotech.koradest.core.security"
}

dependencies {
    api(libs.tink.android)
    api(libs.androidx.datastore.preferences)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.javax.inject)
}
