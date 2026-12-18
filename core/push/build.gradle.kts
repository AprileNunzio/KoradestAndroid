plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.hilt)
}

android {
    namespace = "com.nunziotech.koradest.core.push"
}

dependencies {
    implementation(projects.core.inbox)
    implementation(libs.androidx.core.ktx)
    implementation(libs.firebase.messaging)
    implementation(libs.javax.inject)
}
