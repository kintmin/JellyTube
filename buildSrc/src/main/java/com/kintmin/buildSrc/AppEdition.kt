package com.kintmin.buildSrc

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * 출시 버전. Gradle 속성 [PROPERTY] 하나가 정하고, 앱 정체성(Android 는 빌드, iOS 는 Xcode 가 넘기는 속성)과
 * 공유 코드의 기능 목록이 모두 그 값을 따른다. 한 빌드는 한 버전만 만든다.
 */
enum class AppEdition(val propertyValue: String) {
    PERSONAL("personal"),
    STORE("store"),
    ;

    companion object {
        const val PROPERTY = "jellytube.edition"

        /** 속성이 없으면 개인용이다. 오타를 개인용으로 삼키면 스토어에 개인용이 올라가므로 모르는 값은 실패시킨다. */
        fun parse(value: String?): AppEdition {
            if (value == null) return PERSONAL
            return entries.firstOrNull { it.propertyValue == value }
                ?: error("$PROPERTY=$value 은 알 수 없는 출시 버전이다. ${entries.joinToString { it.propertyValue }} 중 하나여야 한다.")
        }
    }
}

/** 출시 버전이 사용자에게 보이는 이름. 홈 화면 이름과 앱 안 문구가 같은 값을 쓴다. */
fun AppEdition.releaseAppName(): String = when (this) {
    AppEdition.PERSONAL -> AppConfiguration.RELEASE_APP_NAME
    AppEdition.STORE -> StoreEditionConfiguration.RELEASE_APP_NAME
}

object StoreEditionConfiguration {
    const val APPLICATION_ID = "com.kintmin.soundgrain"
    const val RELEASE_APP_NAME = "소릿결"
    const val DEBUG_APP_NAME = "소릿결(개발)"
}

/** `shared:domain` 이 출시 버전을 상수로 읽게 소스를 만든다. 상수라서 꺼진 분기를 R8 이 지운다. */
abstract class GenerateEditionSourceTask : DefaultTask() {

    @get:Input
    abstract val storeEdition: Property<Boolean>

    @get:Input
    abstract val appName: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val root = outputDir.get().asFile
        root.deleteRecursively()
        val file = File(root, "com/kintmin/domain/edition/rule/BuildEdition.kt")
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.kintmin.domain.edition.rule
            |
            |// 빌드가 ${AppEdition.PROPERTY} 속성으로 만든다.
            |internal const val IS_STORE_EDITION: Boolean = ${storeEdition.get()}
            |
            |internal const val EDITION_APP_NAME: String = "${appName.get()}"
            |
            """.trimMargin(),
        )
    }
}
