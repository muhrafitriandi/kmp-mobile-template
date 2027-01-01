rootProject.name = "Kmpmobiletemplate"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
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
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":androidApp")
include(":baselineprofile")
include(":composeApp")
include(":core:common")
include(":core:presentation")
include(":core:navigation")
include(":core:observability")
include(":core:network")
include(":core:database")
include(":core:datastore")
include(":core:security")
include(":core:testing")
include(":architecture-test")
include(":coverage")
include(":documentation")
include(":core:designsystem")
include(":core:background")
include(":core:platform")
include(":core:webview")
include(":core:notification")
include(":core:unlock")
include(":feature:articles:domain")
include(":feature:articles:data")
include(":feature:articles:testing")
include(":feature:articles:presentation")
include(":feature:settings:domain")
include(":feature:settings:data")
include(":feature:settings:testing")
include(":feature:settings:presentation")
include(":feature:registration:domain")
include(":feature:registration:data")
include(":feature:registration:testing")
include(":feature:registration:presentation")
include(":feature:backgroundtasks:domain")
include(":feature:backgroundtasks:data")
include(":feature:backgroundtasks:testing")
include(":feature:backgroundtasks:presentation")
include(":feature:publishers:domain")
include(":feature:publishers:data")
include(":feature:publishers:testing")
include(":feature:publishers:presentation")
include(":feature:webpages:presentation")
include(":feature:reminders:presentation")
include(":feature:privatenote:presentation")
include(":feature:reports:domain")
include(":feature:reports:data")
include(":feature:reports:testing")
include(":feature:reports:presentation")