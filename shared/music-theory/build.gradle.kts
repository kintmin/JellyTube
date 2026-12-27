plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    // Android 전용 API 를 쓰지 않으니 android 타깃은 두지 않는다.
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
