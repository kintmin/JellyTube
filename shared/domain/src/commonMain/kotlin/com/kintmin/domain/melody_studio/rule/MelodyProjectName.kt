package com.kintmin.domain.melody_studio.rule

object MelodyProjectName {

    fun suggest(existingNames: Collection<String>): String =
        generateSequence(1) { it + 1 }.map { "새 멜로디 $it" }.first { it !in existingNames }
}
