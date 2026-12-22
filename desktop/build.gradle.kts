import com.kintmin.buildSrc.AppConfiguration
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.aboutlibraries)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.materialIconsExtended)
    implementation(compose.components.uiToolingPreview)
    implementation(compose.components.resources)

    implementation(project(":shared:file-share"))
    implementation(project(":shared:designsystem"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    implementation(libs.jmdns)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
}

compose.resources {
    packageOfResClass = "com.kintmin.desktop.resources"
}

compose.desktop {
    application {
        mainClass = "com.kintmin.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Dmg)
            packageName = "Soundgrain File Share"
            packageVersion = AppConfiguration.DESKTOP_VERSION_NAME
            vendor = "kintmin"
            description = "Desktop file sharing client for Soundgrain"

            windows {
                menu = true
                shortcut = true
                perUserInstall = true
                dirChooser = true
                upgradeUuid = "8ebf0665-d668-4ea7-92f1-cc8da8a3b9da"
                iconFile.set(project.file("src/main/resources/icon.ico"))
            }
            macOS {
                bundleID = "com.kintmin.jellytube.desktop"
            }
        }
    }
}
