package com.kintmin.buildSrc

import java.io.File

/*
 * 판정이 빌드 스크립트가 아니라 여기 있는 이유는 configuration cache 다 — 스크립트의 함수와
 * 최상위 값을 task action 이 참조하면 스크립트 객체를 직렬화할 수 없어 캐시가 버려진다.
 */

class R8KeepRuleViolation(val kinds: Set<Kind>, message: String) : IllegalStateException(message) {
    enum class Kind {
        USAGE_MISSING, NO_APP_CLASS_READ, CLASS_REMOVED, CONSTRUCTOR_REMOVED,
        CONFIGURATION_MISSING, REVIEWED_MISSING, UNJUDGED, ADDED, GONE,
    }
}

private fun verify(value: Boolean, kinds: Set<R8KeepRuleViolation.Kind>, message: () -> String) {
    if (!value) throw R8KeepRuleViolation(kinds, message())
}

/**
 * R8 가 지운 것의 목록(usage.txt)을 읽어, **매니페스트가 이름으로 가리키는 클래스**가 살아 있는지 본다.
 *
 * 매니페스트에만 이름이 적힌 클래스는 코드에서 참조되지 않으므로, keep 규칙이 멤버를 지키지 않으면
 * R8 이 기본 생성자를 지운다. 그러면 리플렉션 생성이 런타임에 조용히 실패하고, 한참 뒤 엉뚱한 자리에서
 * 터진다(ML Kit 의 ComponentRegistrar, androidx.startup 의 Initializer 가 이 모양이다).
 * 대조할 이름은 런타임이 읽는 그 매니페스트에서 그대로 긁는다 — 목록을 따로 적어 두면 어긋난다.
 */
fun verifyManifestClassesSurvived(manifest: File, usage: File, report: File, appNamespace: String) {
    verify(usage.exists(), setOf(R8KeepRuleViolation.Kind.USAGE_MISSING)) {
        "R8 의 usage.txt 가 없어 검사할 수 없다: $usage\n" +
            "AGP 가 경로를 옮겼거나 R8 이 돌지 않았다. 둘 다 검사가 꺼진 것이므로 실패로 둔다."
    }

    // android:name / android:value 에 실린 FQCN 꼴 문자열. 값에 접두사가 붙는 경우가 있어
    // (ML Kit 의 레지스트라 키는 `com.google.firebase.components:<FQCN>` 다) 마지막 콜론 뒤를 본다.
    // 권한·액션 이름도 같이 걸리지만 클래스가 아니라 usage.txt 에 없으므로 무해하다 —
    // 거르다가 진짜 클래스를 놓치는 쪽이 더 위험해서 느슨하게 둔다.
    val dollar = "$"
    val attribute = Regex("android:(?:name|value)=\"([^\"]+)\"")
    val looksLikeClass = Regex("^[a-z][\\w.]*(?:\\.[A-Z]\\w*)+(?:\\$dollar\\w+)*$")
    val named = attribute.findAll(manifest.readText())
        .map { it.groupValues[1].substringAfterLast(':') }
        .filter(looksLikeClass::matches)
        .toSortedSet()

    // 앱 자신의 클래스가 하나도 없으면 읽는 쪽이 깨진 것이다. 여기서 멈추지 않으면
    // 아무것도 못 읽은 검사가 조용히 통과한다 — usage.txt 쪽과 같은 이유로 실패로 둔다.
    verify(named.any { it.startsWith(appNamespace) }, setOf(R8KeepRuleViolation.Kind.NO_APP_CLASS_READ)) {
        "매니페스트에서 $appNamespace 의 클래스를 하나도 읽지 못했다. 읽는 규칙이 깨졌다: $manifest"
    }

    val removed = readRemovedByR8(usage)
    val broken = named.mapNotNull { name ->
        when {
            name in removed.classes -> R8KeepRuleViolation.Kind.CLASS_REMOVED to "$name — 클래스 전체가 지워졌다"
            removed.members[name].orEmpty().any { "<init>()" in it } ->
                R8KeepRuleViolation.Kind.CONSTRUCTOR_REMOVED to "$name — 기본 생성자가 지워졌다"
            else -> null
        }
    }
    verify(broken.isEmpty(), broken.map { it.first }.toSet()) {
        buildString {
            appendLine("매니페스트가 이름으로 가리키는 클래스를 R8 이 지웠다. 런타임에 리플렉션 생성이 조용히 실패한다.")
            broken.forEach { appendLine("  - ${it.second}") }
            appendLine("그 클래스를 만드는 쪽의 keep 규칙이 멤버를 지키는지 보라. 예:")
            appendLine("  -keep class * implements com.google.firebase.components.ComponentRegistrar { void <init>(); }")
        }
    }

    report.parentFile.mkdirs()
    report.writeText(named.joinToString("\n", postfix = "\n"))
}

/**
 * 멤버를 지키지 않는 와일드카드 keep 규칙을 모아, 사람이 판단해 적어 둔 목록과 대조한다.
 *
 * `-keep class * implements X` 는 R8 full mode 에서 클래스만 남기고 생성자를 지킨다는 보장이 없다.
 * 그 자체로 버그는 아니다 — 생성자를 부르는 코드가 따로 있으면 멀쩡하다. 그래서 자동으로 판정하지
 * 않고, **규칙이 새로 들어오거나 바뀌면 멈춰서 사람이 보게** 한다.
 */
fun verifyWildcardKeepsAreReviewed(configuration: File, reviewed: File, report: File) {
    verify(configuration.exists(), setOf(R8KeepRuleViolation.Kind.CONFIGURATION_MISSING)) {
        "R8 의 configuration.txt 가 없어 검사할 수 없다: $configuration"
    }

    // 라이브러리가 준 규칙이 통째로 합쳐져 있다. 멤버 명세(`{`)가 붙은 줄은 함정이 아니다.
    // 클래스 쪽 와일드카드는 `*` 말고 `io.ktor.client.engine.**` 처럼도 쓰고 `public` 같은 수식어가
    // 붙기도 한다. `-keepnames` 와 `allowshrinking` 은 "살아남으면" 을 전제로 한 다른 관용구라
    // 여기 범위가 아니다.
    val wildcardKeep = Regex(
        "^-keep(?:,[a-z,]+)?\\s+(?:(?:public|final|abstract)\\s+)*(?:class|interface)\\s+" +
            "[\\w.*]*\\*[\\w.*]*\\s+(?:implements|extends)\\s+[\\w.*]+\\s*\$"
    )
    val found = configuration.readLines()
        .map { it.trim() }
        .filter { wildcardKeep.matches(it) && "allowshrinking" !in it }
        .toSortedSet()

    val entries = readReviewedKeeps(reviewed)
    val unjudged = entries.filterValues { notes -> notes.none { it.startsWith(VERDICT_PREFIX) } }.keys
    verify(unjudged.isEmpty(), setOf(R8KeepRuleViolation.Kind.UNJUDGED)) {
        buildString {
            appendLine("${reviewed.name} 의 규칙에 판정이 없다. 규칙 바로 위에 `# $VERDICT_PREFIX` 로 시작하는 줄을 적어라.")
            unjudged.forEach { appendLine("  $it") }
        }
    }

    val added = found - entries.keys
    val gone = entries.keys - found
    val changes = buildSet {
        if (added.isNotEmpty()) add(R8KeepRuleViolation.Kind.ADDED)
        if (gone.isNotEmpty()) add(R8KeepRuleViolation.Kind.GONE)
    }
    verify(changes.isEmpty(), changes) {
        buildString {
            appendLine("멤버를 지키지 않는 와일드카드 keep 규칙이 달라졌다. ${reviewed.name} 을 고쳐라.")
            added.forEach { appendLine("  + $it   ← 새로 들어왔다. 해로운지 보고 근거와 함께 추가하라.") }
            gone.forEach { appendLine("  - $it   ← 더 이상 없다. 목록에서 빼라.") }
            appendLine("판단할 때는 R8 설정에서 그 규칙 위의 `# ... section is <라이브러리>` 주석으로 출처를 본다:")
            appendLine("  $configuration")
        }
    }

    report.parentFile.mkdirs()
    report.writeText(found.joinToString("\n", postfix = "\n"))
}

/** 규칙마다 사람이 내린 판정이 있어야 한다. 근거 없이 목록에 올려 두는 것을 막는다. */
private val VERDICT_PREFIX = "판정:"

private class RemovedByR8(val classes: Set<String>, val members: Map<String, List<String>>)

/** usage.txt 는 지워진 클래스를 들여쓰기 없는 줄로, 지워진 멤버를 그 아래 들여쓴 줄로 적는다. */
private fun readRemovedByR8(usage: File): RemovedByR8 {
    val classes = mutableSetOf<String>()
    val members = mutableMapOf<String, MutableList<String>>()
    var current: String? = null
    usage.forEachLine { line ->
        when {
            line.isBlank() -> Unit
            line.first().isWhitespace() -> current?.let { members.getOrPut(it) { mutableListOf() } += line.trim() }
            // 끝에 콜론이 없으면 클래스가 통째로 지워진 것이고, 있으면 아래 멤버만 지워진 것이다.
            else -> current = line.removeSuffix(":").also { if (!line.endsWith(":")) classes += it }
        }
    }
    return RemovedByR8(classes, members)
}

/** 규칙 한 줄과, 그 바로 위에 붙은 주석 줄들(판단 근거)을 짝지어 읽는다. */
private fun readReviewedKeeps(reviewed: File): Map<String, List<String>> {
    verify(reviewed.exists(), setOf(R8KeepRuleViolation.Kind.REVIEWED_MISSING)) { "${reviewed.name} 이 없다: $reviewed" }
    val entries = linkedMapOf<String, List<String>>()
    val notes = mutableListOf<String>()
    reviewed.forEachLine { line ->
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> notes.clear()
            trimmed.startsWith("#") -> notes += trimmed.removePrefix("#").trim()
            else -> {
                entries[trimmed] = notes.filter { it.isNotEmpty() }
                notes.clear()
            }
        }
    }
    return entries
}
