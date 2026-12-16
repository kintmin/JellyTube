package com.kintmin.presentation.designsystem

import java.io.File
import org.junit.Assert.assertTrue

/** [path] 는 `com/kintmin/presentation/` 아래 경로다. */
internal class SourceFile(val path: String, val lines: List<String>) {
    val name: String get() = path.substringAfterLast('/')
}

internal object PresentationSources {

    // 호스트 테스트는 모듈 디렉터리에서 돈다.
    private val roots = listOf("commonMain", "androidMain", "iosMain")
        .map { File("src/$it/kotlin/com/kintmin/presentation") }

    val files: List<SourceFile> by lazy {
        roots.forEach { assertTrue("소스 경로를 찾지 못했습니다: ${it.absolutePath}", it.isDirectory) }
        roots.flatMap { root ->
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .map { SourceFile(it.relativeTo(root).invariantSeparatorsPath, it.readLines()) }
                .toList()
        }
    }

    fun violations(files: List<SourceFile>, pattern: Regex): List<String> = files.flatMap { file ->
        file.lines.mapIndexedNotNull { index, line ->
            "${file.path}:${index + 1}: ${line.trim()}".takeIf { pattern.containsMatchIn(line) }
        }
    }
}

internal fun assertNoViolations(message: String, violations: List<String>) {
    assertTrue(violations.joinToString("\n", prefix = "$message\n"), violations.isEmpty())
}
