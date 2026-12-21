plugins {
    alias(libs.plugins.koradest.kotlin.library)
}

dependencies {
    api(projects.core.ai.api)
    implementation(libs.javax.inject)
}
