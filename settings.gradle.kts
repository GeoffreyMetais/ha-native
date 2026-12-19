pluginManagement {
    repositories {
        google()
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

rootProject.name = "ha-native"

include(":app")
include(":core:model")
include(":core:domain")
include(":core:network")
include(":core:data")
include(":core:designsystem")
include(":feature:onboarding")
include(":feature:home")
include(":feature:controls")
include(":feature:settings")
