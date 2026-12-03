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
        exclusiveContent {
            forRepository { maven("https://redirector.kotlinlang.org/maven/compose-dev") }
            filter { includeModuleByRegex("org\\.jetbrains\\.skiko", "skiko-android.*") }
        }
    }
}

rootProject.name = "JellyTube"
include(":android:app")
include(":android:benchmark")
include(":shared:presentation")
include(":shared:log")
include(":shared:domain")
include(":shared:data")
include(":shared:file-share")
include(":ios:shared")
include(":desktop")
