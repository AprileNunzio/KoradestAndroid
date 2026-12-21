plugins {
    alias(libs.plugins.koradest.kotlin.library)
}

dependencies {
    api(projects.core.model)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
}
