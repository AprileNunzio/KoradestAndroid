import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("koradest.android.library")
        pluginManager.apply("koradest.android.compose")
        pluginManager.apply("koradest.android.hilt")
        pluginManager.apply(pluginId("kotlin-serialization"))
        dependencies {
            add("implementation", project(":core:model"))
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:designsystem"))
            add("implementation", lib("androidx-lifecycle-runtime-compose"))
            add("implementation", lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", lib("androidx-hilt-navigation-compose"))
            add("implementation", lib("androidx-navigation-compose"))
            add("implementation", lib("kotlinx-serialization-json"))
            add("implementation", lib("kotlinx-coroutines-android"))
            add("implementation", lib("kotlinx-collections-immutable"))
        }
    }
}
