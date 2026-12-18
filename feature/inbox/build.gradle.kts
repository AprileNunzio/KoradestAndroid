plugins {
    alias(libs.plugins.koradest.android.feature)
}

android {
    namespace = "com.nunziotech.koradest.feature.inbox"
}

dependencies {
    implementation(projects.core.inbox)
}
