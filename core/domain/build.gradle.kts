plugins {
    alias(libs.plugins.koradest.kotlin.library)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.payslip)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.javax.inject)
}
