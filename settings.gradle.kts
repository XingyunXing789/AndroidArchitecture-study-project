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

rootProject.name = "AndroidArchitecture-study-project"

include(":app")
include(":feature:topics")
include(":feature:topicdetail")
include(":core:model")
include(":core:common")
include(":core:domain")
include(":core:data")
include(":core:database")
include(":core:designsystem")
include(":core:testing")
