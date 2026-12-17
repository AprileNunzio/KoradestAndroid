plugins {
    alias(libs.plugins.koradest.android.feature)
}

android {
    namespace = "com.nunziotech.koradest.feature.scopa"
}

dependencies {
    implementation(projects.core.games)
}
