package com.kintmin.buildSrc

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * 입력은 AGP 가 만드는 merged manifest 와 R8 이 만드는 usage.txt·configuration.txt 다 — 어느 것도
 * 우리가 소유하지 않아, 포맷이 바뀌면 읽는 쪽이 빈 결과를 돌려주고 **검사가 조용히 통과한다.**
 * 읽지 못했을 때 멈추는지를 여기서 고정한다.
 */
class R8KeepRuleVerificationTest {

    private val dir: File = Files.createTempDirectory("r8-keep").toFile()

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private val report = File(dir, "report.txt")
    private val appNamespace = "com.kintmin.jellytube"

    private fun file(name: String, text: String) = File(dir, name).apply { writeText(text) }

    private fun manifest(vararg names: String) = file(
        "AndroidManifest.xml",
        names.joinToString("\n") { """<meta-data android:name="$it" android:value="x"/>""" },
    )

    // ── 매니페스트가 이름으로 부르는 클래스 ──────────────────────────────────

    @Test
    fun `매니페스트 클래스가 살아 있으면 통과한다`() {
        val manifest = manifest("$appNamespace.JellyTubeApplication")
        val usage = file("usage.txt", "com.other.Gone\n")

        verifyManifestClassesSurvived(manifest, usage, report, appNamespace)
    }

    @Test
    fun `클래스가 통째로 지워지면 막는다`() {
        val manifest = manifest("$appNamespace.JellyTubeApplication")
        val usage = file("usage.txt", "$appNamespace.JellyTubeApplication\n")

        val error = assertFailsWith<R8KeepRuleViolation> {
            verifyManifestClassesSurvived(manifest, usage, report, appNamespace)
        }

        assertEquals(setOf(R8KeepRuleViolation.Kind.CLASS_REMOVED), error.kinds)
    }

    @Test
    fun `기본 생성자가 지워지면 막는다`() {
        val manifest = manifest("$appNamespace.JellyTubeApplication")
        val usage = file("usage.txt", "$appNamespace.JellyTubeApplication:\n    void <init>()\n")

        val error = assertFailsWith<R8KeepRuleViolation> {
            verifyManifestClassesSurvived(manifest, usage, report, appNamespace)
        }

        assertEquals(setOf(R8KeepRuleViolation.Kind.CONSTRUCTOR_REMOVED), error.kinds)
    }

    @Test
    fun `usage 파일이 없으면 통과가 아니라 실패다`() {
        val manifest = manifest("$appNamespace.JellyTubeApplication")

        assertFailsWith<IllegalStateException> {
            verifyManifestClassesSurvived(manifest, File(dir, "없는파일.txt"), report, appNamespace)
        }
    }

    @Test
    fun `앱 클래스를 하나도 읽지 못하면 실패다`() {
        // 읽는 정규식이 깨졌을 때의 모습 — 남의 클래스만 읽혔다.
        val manifest = manifest("com.other.Thing")
        val usage = file("usage.txt", "")

        val error = assertFailsWith<R8KeepRuleViolation> {
            verifyManifestClassesSurvived(manifest, usage, report, appNamespace)
        }

        assertEquals(setOf(R8KeepRuleViolation.Kind.NO_APP_CLASS_READ), error.kinds)
    }

    @Test
    fun `값에 접두사가 붙은 이름도 읽는다`() {
        val manifest = manifest("com.google.firebase.components:$appNamespace.Registrar")
        val usage = file("usage.txt", "")

        verifyManifestClassesSurvived(manifest, usage, report, appNamespace)

        assertEquals("$appNamespace.Registrar", report.readText().trim())
    }

    // ── 와일드카드 keep 규칙 ────────────────────────────────────────────────

    private val rule = "-keep class * implements com.example.Registrar"

    @Test
    fun `목록과 같으면 통과한다`() {
        val configuration = file("configuration.txt", "$rule\n")
        val reviewed = file("r8-wildcard-keeps.txt", "# 판정: 해롭지 않다\n$rule\n")

        verifyWildcardKeepsAreReviewed(configuration, reviewed, report)
    }

    @Test
    fun `규칙이 새로 들어오면 막는다`() {
        val configuration = file("configuration.txt", "$rule\n")
        val reviewed = file("r8-wildcard-keeps.txt", "")

        val error = assertFailsWith<R8KeepRuleViolation> {
            verifyWildcardKeepsAreReviewed(configuration, reviewed, report)
        }

        assertEquals(setOf(R8KeepRuleViolation.Kind.ADDED), error.kinds)
    }

    @Test
    fun `규칙이 사라지면 막는다`() {
        val configuration = file("configuration.txt", "")
        val reviewed = file("r8-wildcard-keeps.txt", "# 판정: 해롭지 않다\n$rule\n")

        val error = assertFailsWith<R8KeepRuleViolation> {
            verifyWildcardKeepsAreReviewed(configuration, reviewed, report)
        }

        assertEquals(setOf(R8KeepRuleViolation.Kind.GONE), error.kinds)
    }

    @Test
    fun `판정 없이 목록에 올린 규칙은 막는다`() {
        val configuration = file("configuration.txt", "$rule\n")
        val reviewed = file("r8-wildcard-keeps.txt", "# 나중에 보자\n$rule\n")

        val error = assertFailsWith<R8KeepRuleViolation> {
            verifyWildcardKeepsAreReviewed(configuration, reviewed, report)
        }

        assertEquals(setOf(R8KeepRuleViolation.Kind.UNJUDGED), error.kinds)
    }

    @Test
    fun `멤버를 지키는 규칙과 allowshrinking 은 함정이 아니다`() {
        val configuration = file(
            "configuration.txt",
            """
            -keep class * implements com.example.Safe { void <init>(); }
            -keep,allowshrinking class * implements com.example.Shrinkable
            -keep class com.example.Exact
            """.trimIndent() + "\n",
        )
        val reviewed = file("r8-wildcard-keeps.txt", "")

        verifyWildcardKeepsAreReviewed(configuration, reviewed, report)

        assertEquals("", report.readText().trim())
    }

    @Test
    fun `configuration 파일이 없으면 통과가 아니라 실패다`() {
        val reviewed = file("r8-wildcard-keeps.txt", "")

        assertFailsWith<IllegalStateException> {
            verifyWildcardKeepsAreReviewed(File(dir, "없는파일.txt"), reviewed, report)
        }
    }
}
