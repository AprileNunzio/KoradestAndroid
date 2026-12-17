plugins {
    alias(libs.plugins.koradest.android.feature)
}

android {
    namespace = "com.nunziotech.koradest.feature.blocchi"
}

dependencies {
    implementation(projects.core.games)
    implementation(projects.core.stage3d)
}
