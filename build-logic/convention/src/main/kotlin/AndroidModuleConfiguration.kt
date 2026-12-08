import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.withType

internal const val KoradestCompileSdk = 37
internal const val KoradestMinSdk = 30
internal const val KoradestTargetSdk = 37

internal fun Project.configureAndroidCommon(extension: CommonExtension) {
    extension.compileSdk = KoradestCompileSdk
    extension.compileSdkMinor = 2
    extension.defaultConfig.minSdk = KoradestMinSdk
    extension.defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    extension.compileOptions.sourceCompatibility = KoradestJavaVersion
    extension.compileOptions.targetCompatibility = KoradestJavaVersion

    extension.lint.abortOnError = true
    extension.lint.warningsAsErrors = true
    extension.lint.checkDependencies = true
    extension.lint.checkReleaseBuilds = true
    extension.lint.disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable", "Typos")

    extension.packaging.resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/**")

    tasks.withType<Test>().configureEach {
        useJUnit()
        testLogging.events("failed", "skipped")
    }
    configureKotlinCompiler()
}
