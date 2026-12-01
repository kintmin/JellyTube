import org.gradle.kotlin.dsl.`kotlin-dsl`

plugins {
    `kotlin-dsl`
}

repositories {
    mavenCentral()
}

// 판정 로직이 여기 있어 테스트가 가능하다. 메인 빌드는 buildSrc 의 jar 까지만 만들어 테스트를
// 돌리지 않으므로, CI 가 `-p buildSrc test` 로 따로 부른다.
dependencies {
    testImplementation(kotlin("test"))
}