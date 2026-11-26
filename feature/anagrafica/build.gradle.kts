plugins {
    alias(libs.plugins.koradest.android.feature)
}

dependencies {
    implementation(projects.module.profile)
}

android {
    namespace = "com.nunziotech.koradest.feature.anagrafica"
}
