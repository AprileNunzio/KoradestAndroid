plugins {
    alias(libs.plugins.koradest.android.feature)
}

dependencies {
    implementation(projects.module.schools)
    implementation(projects.module.scoring)
    implementation(libs.androidx.activity.compose)
}

android {
    namespace = "com.nunziotech.koradest.feature.servizi"
}
