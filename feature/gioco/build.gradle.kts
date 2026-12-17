plugins {
    alias(libs.plugins.koradest.android.feature)
}

android {
    namespace = "com.nunziotech.koradest.feature.gioco"
}

dependencies {
    implementation(projects.core.games)
}
