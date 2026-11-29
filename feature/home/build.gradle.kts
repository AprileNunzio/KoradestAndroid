plugins {
    alias(libs.plugins.koradest.android.feature)
}

android {
    namespace = "com.nunziotech.koradest.feature.home"
}

dependencies {
    implementation(projects.module.profile)
    implementation(projects.module.schools)
    implementation(projects.module.scoring)
}
