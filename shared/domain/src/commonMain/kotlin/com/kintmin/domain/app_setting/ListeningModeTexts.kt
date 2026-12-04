package com.kintmin.domain.app_setting

import com.kintmin.domain.app_setting.model.ListeningModePanel
import com.kintmin.domain.app_setting.model.ListeningModeText

/** 감상모드에 직접 넣는 글씨. 한 줄이고, 지워서 없앤다. */
object ListeningModeTexts {
    /** 그 이상이면 표지가 글씨판이 된다. */
    const val MAX_COUNT = 5

    /** 한 줄로 띄우므로 길면 글자가 너무 작아진다. */
    const val MAX_LENGTH = 30

    private val NEW_TEXT_PANEL = ListeningModePanel(x = 0.35f, y = 0.45f, width = 0.3f)

    /** 상한에 닿았거나 빈 글씨면 그대로 돌려준다. */
    fun add(texts: List<ListeningModeText>, content: String): List<ListeningModeText> {
        val line = content.toSingleLine() ?: return texts
        if (texts.size >= MAX_COUNT) return texts
        val id = (texts.maxOfOrNull { it.id } ?: 0L) + 1
        return texts + ListeningModeText(id = id, content = line, panel = NEW_TEXT_PANEL)
    }

    /** 빈 글씨로 바꾸지 않는다 — 없애는 것은 [remove] 다. */
    fun edit(texts: List<ListeningModeText>, id: Long, content: String): List<ListeningModeText> {
        val line = content.toSingleLine() ?: return texts
        return texts.map { if (it.id == id) it.copy(content = line) else it }
    }

    fun remove(texts: List<ListeningModeText>, id: Long): List<ListeningModeText> = texts.filterNot { it.id == id }

    fun move(texts: List<ListeningModeText>, id: Long, panel: ListeningModePanel): List<ListeningModeText> =
        texts.map { if (it.id == id) it.copy(panel = panel) else it }

    private fun String.toSingleLine(): String? =
        lines().joinToString(" ") { it.trim() }.trim().take(MAX_LENGTH).takeIf { it.isNotEmpty() }
}
