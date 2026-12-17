plugins {
    alias(libs.plugins.koradest.android.feature)
}

android {
    namespace = "com.nunziotech.koradest.feature.giochi"
}

dependencies {
    implementation(projects.core.games)
    implementation(libs.androidx.activity.compose)
}
