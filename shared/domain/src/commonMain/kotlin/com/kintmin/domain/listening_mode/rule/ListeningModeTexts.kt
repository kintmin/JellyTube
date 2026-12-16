package com.kintmin.domain.listening_mode.rule

import com.kintmin.domain.listening_mode.model.ListeningModePanel
import com.kintmin.domain.listening_mode.model.ListeningModeText

/** 감상모드에 직접 넣는 글씨. 한 줄이고, 지워서 없앤다. */
object ListeningModeTexts {
    /** 그 이상이면 표지가 글씨판이 된다. */
    const val MAX_COUNT = 5

    /** 한 줄로 띄우므로 길면 글자가 너무 작아진다. */
    const val MAX_LENGTH = 30

    private val NEW_TEXT_PANEL = ListeningModePanel(x = 0.35f, y = 0.45f, width = 0.3f)

    fun add(texts: List<ListeningModeText>, content: String): List<ListeningModeText> {
        val line = content.toSingleLine() ?: return texts
        if (texts.size >= MAX_COUNT) return texts
        val id = (texts.maxOfOrNull { it.id } ?: 0L) + 1
        return texts + ListeningModeText(id = id, content = line, panel = NEW_TEXT_PANEL)
    }

    fun edit(texts: List<ListeningModeText>, id: Long, content: String): List<ListeningModeText> {
        val line = content.toSingleLine() ?: return texts
        return texts.map { if (it.id == id) it.copy(content = line) else it }
    }

    fun remove(texts: List<ListeningModeText>, id: Long): List<ListeningModeText> = texts.filterNot { it.id == id }

    fun move(texts: List<ListeningModeText>, id: Long, panel: ListeningModePanel): List<ListeningModeText> =
        texts.map { if (it.id == id) it.copy(panel = panel) else it }

    private fun String.toSingleLine(): String? =
        lines().joinToString(" ") { it.trim() }.trim().takeCharacters(MAX_LENGTH).takeIf { it.isNotEmpty() }

    /** 이모지처럼 두 char 로 된 글자를 반으로 자르지 않는다. 반만 남으면 저장할 때 깨진 글자가 된다. */
    private fun String.takeCharacters(max: Int): String {
        val cut = take(max)
        return if (cut.isNotEmpty() && cut.last().isHighSurrogate()) cut.dropLast(1) else cut
    }
}
