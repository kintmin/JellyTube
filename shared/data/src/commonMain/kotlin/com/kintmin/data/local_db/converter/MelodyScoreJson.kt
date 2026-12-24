package com.kintmin.data.local_db.converter

import com.kintmin.data.local_db.mapper.toAudioEditTimelineOrNull
import com.kintmin.data.local_db.mapper.toTimelineJson
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** 저장하는 악보의 모양. 다른 앱 버전이 쓴 것도 읽게 되므로 형식 번호를 함께 둔다. */
internal object MelodyScoreJson {

    private const val VERSION = 2

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(score: MelodyScore): String = json.encodeToString(
        Stored.serializer(),
        Stored(
            version = VERSION,
            bpm = score.bpm,
            beatsPerBar = score.beatsPerBar,
            layers = score.layers.map { layer ->
                when (layer) {
                    is MelodyNoteLayer -> StoredLayer(
                        instrument = layer.instrument.name,
                        notes = layer.notes.map { listOf(it.startTick, it.lengthTick, it.midi, it.velocity) },
                        volume = layer.volume,
                        isMuted = layer.isMuted,
                    )

                    is MelodyAudioLayer -> StoredLayer(
                        audio = layer.toStoredAudio(),
                        volume = layer.volume,
                        isMuted = layer.isMuted,
                    )
                }
            },
            chords = score.chordSections.map { it.toJson() },
        ),
    )

    /** 모르는 형식이면 null. 아는 부분만 읽으면 다음 자동 저장이 나머지를 지운다. */
    fun decode(text: String): MelodyScore? = runCatching {
        val stored = json.decodeFromString(Stored.serializer(), text)
        check(stored.version in 1..VERSION)
        MelodyScore(
            bpm = stored.bpm,
            beatsPerBar = stored.beatsPerBar,
            layers = stored.layers.map { layer ->
                if (layer.audio == null) {
                    MelodyNoteLayer(
                        instrument = MelodyInstrument.valueOf(layer.instrument!!),
                        notes = layer.notes!!.map { (start, length, midi, velocity) -> MelodyNote(start, length, midi, velocity) },
                        volume = layer.volume,
                        isMuted = layer.isMuted,
                    )
                } else {
                    MelodyAudioLayer(
                        material = layer.audio.toMaterial(),
                        timeline = checkNotNull(layer.audio.timeline.toString().toAudioEditTimelineOrNull())
                            .copy(guaranteedEndMs = MelodyAudioLayer.GUARANTEED_END_MS),
                        volume = layer.volume,
                        isMuted = layer.isMuted,
                    )
                }
            },
            chordSections = stored.chords.map { it.toChordSection() },
        )
    }.getOrNull()

    private fun MelodyAudioLayer.toStoredAudio(): StoredAudio {
        val timeline = json.parseToJsonElement(timeline.toTimelineJson())
        return when (val material = material) {
            is MelodyMaterial.AppAudio -> StoredAudio(audioMediaId = material.audioMediaId, timeline = timeline)
            is MelodyMaterial.DeviceAudio -> StoredAudio(deviceUri = material.uri, title = material.title, timeline = timeline)
            is MelodyMaterial.CopiedAudio ->
                StoredAudio(copiedFileNameWithExt = material.fileNameWithExt, title = material.title, timeline = timeline)
        }
    }

    private fun StoredAudio.toMaterial(): MelodyMaterial = when {
        audioMediaId != null -> MelodyMaterial.AppAudio(audioMediaId)
        deviceUri != null -> MelodyMaterial.DeviceAudio(deviceUri, title.orEmpty())
        else -> MelodyMaterial.CopiedAudio(copiedFileNameWithExt!!, title.orEmpty())
    }

    @Serializable
    private data class Stored(
        val version: Int,
        val bpm: Int,
        /** 없으면 4박이다. 새 곡의 기본 박자가 바뀌어도 이미 저장한 악보의 박자는 그대로여야 한다. */
        val beatsPerBar: Int = 4,
        val layers: List<StoredLayer>,
        /** 붙인 화음의 흐름. 형식 번호 1 에는 없다. */
        val chords: List<JsonElement> = emptyList(),
    )

    @Serializable
    private data class StoredLayer(
        val instrument: String? = null,
        /** `[startTick, lengthTick, midi, velocity]` */
        val notes: List<List<Int>>? = null,
        /** 있으면 음원 레이어이고 [instrument] 와 [notes] 는 없다. */
        val audio: StoredAudio? = null,
        val volume: Float,
        val isMuted: Boolean,
    )

    /** 음원의 자리는 셋 중 하나만 있다. [timeline] 은 음원 편집의 배치와 같은 형식이다. */
    @Serializable
    private data class StoredAudio(
        val audioMediaId: Int? = null,
        val deviceUri: String? = null,
        val copiedFileNameWithExt: String? = null,
        /** 앱의 곡에는 남기지 않는다. 나중에 비밀 곡이 될 수 있다. */
        val title: String? = null,
        val timeline: JsonElement,
    )
}
