plugins {
    alias(libs.plugins.koradest.android.library)
    alias(libs.plugins.koradest.android.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.nunziotech.koradest.core.database"
}

dependencies {
    implementation(projects.core.security)
    implementation(projects.core.model)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.sqlcipher.android)
    implementation(libs.androidx.sqlite.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
