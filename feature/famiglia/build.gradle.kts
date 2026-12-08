plugins {
    alias(libs.plugins.koradest.android.feature)
}

dependencies {
    implementation(projects.module.family)
}

android {
    namespace = "com.nunziotech.koradest.feature.famiglia"
}
