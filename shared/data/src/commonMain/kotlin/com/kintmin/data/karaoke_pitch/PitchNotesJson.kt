package com.kintmin.data.karaoke_pitch

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 저장하고 백업·이전으로 나르는 음표의 모양. 다른 앱 버전이 쓴 것도 읽게 되므로 형식 번호를 함께 둔다.
 * 분석 방식을 바꿔 옛 결과를 버려야 하면 [VERSION] 을 올린다 — 옛 결과는 null 로 읽혀 다시 분석하게 된다.
 */
internal object PitchNotesJson {

    const val VERSION = 1

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(notes: List<PitchNote>): String = json.encodeToString(
        Stored.serializer(),
        Stored(version = VERSION, notes = notes.map { listOf(it.startMs, it.endMs, it.midi.toLong()) }),
    )

    /** 읽지 못하거나 다른 형식 번호면 null. */
    fun decode(text: String): List<PitchNote>? {
        val stored = runCatching { json.decodeFromString(Stored.serializer(), text) }.getOrNull() ?: return null
        if (stored.version != VERSION) return null
        return stored.notes.map { PitchNote(startMs = it[0], endMs = it[1], midi = it[2].toInt()) }
    }

    @Serializable
    private data class Stored(
        val version: Int,
        /** `[startMs, endMs, midi]` */
        val notes: List<List<Long>>,
    )
}
