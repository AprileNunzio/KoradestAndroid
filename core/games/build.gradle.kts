plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.hilt)
}

android {
    namespace = "com.nunziotech.koradest.core.games"
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)
    implementation(projects.core.coins)
    implementation(libs.javax.inject)
}
