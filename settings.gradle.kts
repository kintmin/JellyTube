pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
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

rootProject.name = "JellyTube"
include(":android:app")
include(":android:benchmark")
include(":shared:presentation")
include(":shared:log")
include(":shared:music-theory")
include(":shared:domain")
include(":shared:data")
include(":shared:file-share")
include(":shared:designsystem")
include(":ios:shared")
include(":desktop")
