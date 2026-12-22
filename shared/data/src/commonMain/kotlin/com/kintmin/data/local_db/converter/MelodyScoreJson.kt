package com.kintmin.data.local_db.converter

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 저장하는 악보의 모양. 다른 앱 버전이 쓴 것도 읽게 되므로 형식 번호를 함께 둔다. */
internal object MelodyScoreJson {

    private const val VERSION = 1

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(score: MelodyScore): String = json.encodeToString(
        Stored.serializer(),
        Stored(
            version = VERSION,
            bpm = score.bpm,
            layers = score.layers.map { layer ->
                StoredLayer(
                    instrument = layer.instrument.name,
                    notes = layer.notes.map { listOf(it.startTick, it.lengthTick, it.midi, it.velocity) },
                    volume = layer.volume,
                    isMuted = layer.isMuted,
                )
            },
        ),
    )

    /** 모르는 형식이면 null. 아는 부분만 읽으면 다음 자동 저장이 나머지를 지운다. */
    fun decode(text: String): MelodyScore? = runCatching {
        val stored = json.decodeFromString(Stored.serializer(), text)
        check(stored.version == VERSION)
        MelodyScore(
            bpm = stored.bpm,
            layers = stored.layers.map { layer ->
                MelodyNoteLayer(
                    instrument = MelodyInstrument.valueOf(layer.instrument),
                    notes = layer.notes.map { (start, length, midi, velocity) -> MelodyNote(start, length, midi, velocity) },
                    volume = layer.volume,
                    isMuted = layer.isMuted,
                )
            },
        )
    }.getOrNull()

    @Serializable
    private data class Stored(
        val version: Int,
        val bpm: Int,
        val layers: List<StoredLayer>,
    )

    @Serializable
    private data class StoredLayer(
        val instrument: String,
        /** `[startTick, lengthTick, midi, velocity]` */
        val notes: List<List<Int>>,
        val volume: Float,
        val isMuted: Boolean,
    )
}
