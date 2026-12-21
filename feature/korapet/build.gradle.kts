plugins {
    alias(libs.plugins.koradest.android.feature)
}

android {
    namespace = "com.nunziotech.koradest.feature.korapet"
}

dependencies {
    implementation(projects.core.games)
    implementation(projects.core.coins)
    implementation(projects.core.ai.api)
}
