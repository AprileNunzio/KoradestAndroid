plugins {
    alias(libs.plugins.koradest.android.feature)
}

android {
    namespace = "com.nunziotech.koradest.feature.privacy"
}

dependencies {
    implementation(projects.core.push)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
