pluginManagement {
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
        google()
        mavenCentral()
    }
}

rootProject.name = "DirectDemocracy-Android"

include(":app")
include(":core:designsystem")
include(":core:model")
include(":core:datastore")
include(":core:analytics")
include(":core:network")
include(":core:data")
include(":feature:auth")
include(":feature:home")
include(":feature:bills")
include(":feature:briefing")
include(":feature:mp")
include(":feature:polls")
