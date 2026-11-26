plugins {
    alias(libs.plugins.koradest.kotlin.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(libs.kotlinx.serialization.json)
}
