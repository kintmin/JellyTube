package com.kintmin.domain.melody_studio.rule

object MelodyProjectName {

    /** [title] 이 있으면 그 이름부터 권하고, 이미 있으면 번호를 붙인다. */
    fun suggest(existingNames: Collection<String>, title: String? = null): String =
        generateSequence(1) { it + 1 }
            .map { if (it == 1 && title != null) title else "${title ?: "새 멜로디"} $it" }
            .first { it !in existingNames }
}
