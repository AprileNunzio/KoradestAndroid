pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "Koradest"

include(":app")
include(":core:model")
include(":core:domain")
include(":core:payslip")
include(":core:data")
include(":core:database")
include(":core:network")
include(":core:security")
include(":core:coins")
include(":core:games")
include(":core:stage3d")
include(":core:notices")
include(":core:appupdate")
include(":core:push")
include(":core:inbox")
include(":core:ai:api")
include(":core:ai:fallback")
include(":core:ai:orchestrator")
include(":core:ai:nano")
include(":core:designsystem")
include(":feature:home")
include(":feature:noipa")
include(":feature:bilancio")
include(":feature:assenze")
include(":feature:privacy")
include(":feature:anagrafica")
include(":feature:servizi")
include(":feature:gioco")
include(":feature:giochi")
include(":feature:blocchi")
include(":feature:gemme")
include(":feature:scopa")
include(":feature:korapet")
include(":feature:inbox")
include(":module:profile")
include(":module:family")
include(":module:schools")
include(":module:scoring")
include(":module:schoollaws")
