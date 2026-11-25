import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        extensions.configure<ApplicationExtension> {
            configureAndroidCommon(this)
            defaultConfig {
                targetSdk = KoradestTargetSdk
            }
            buildFeatures {
                buildConfig = true
                resValues = false
                shaders = false
            }
            buildTypes {
                release {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    isDebuggable = false
                    isJniDebuggable = false
                    proguardFiles(
                        getDefaultProguardFile("proguard-android-optimize.txt"),
                        "proguard-rules.pro",
                    )
                }
                debug {
                    applicationIdSuffix = ".debug"
                    isMinifyEnabled = false
                }
            }
            androidResources {
                localeFilters += setOf("it", "en")
            }
            dependenciesInfo {
                includeInApk = false
                includeInBundle = false
            }
        }
        dependencies {
            add("testImplementation", lib("junit"))
            add("testImplementation", lib("kotlinx-coroutines-test"))
        }
    }
}
