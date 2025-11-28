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
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "BPM Run"

include(":app")
include(":core:common")
include(":core:database")
include(":core:sensors")
include(":core:audio")
include(":core:ui")
include(":core:testing")
include(":feature:running")
include(":feature:music")
include(":feature:history")
