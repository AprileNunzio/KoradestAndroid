plugins {
    alias(libs.plugins.koradest.android.feature)
}

dependencies {
    implementation(projects.module.schools)
    implementation(projects.module.scoring)
    implementation(projects.module.profile)
    implementation(projects.module.family)
    implementation(libs.androidx.activity.compose)
}

android {
    namespace = "com.nunziotech.koradest.feature.servizi"
}
