package com.kintmin.data.local_datastore

import com.kintmin.domain.app_setting.model.ListeningModeCover
import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.model.ListeningModePanel
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ListeningModeLayoutJson(
    val cover: CoverJson,
    val lyrics: PanelJson,
    val lyricsLineCount: Int,
    val playbackBar: PanelJson,
    // 시계가 생기기 전에 저장된 배치에는 없다. 없으면 기본 배치의 값을 쓴다.
    val clock: PanelJson? = null,
    val pinsLyrics: Boolean = false,
    val pinsPlaybackBar: Boolean = false,
    val pinsDisc: Boolean = false,
    val pinsClock: Boolean? = null,
)

@Serializable
private data class CoverJson(val zoom: Float, val centerX: Float, val centerY: Float)

@Serializable
private data class PanelJson(val x: Float, val y: Float, val width: Float)

/** 모르는 필드가 생겨도 읽을 수 있게 한다. 앱을 되돌려 설치한 경우 등. */
private val layoutJsonFormat = Json { ignoreUnknownKeys = true }

internal fun ListeningModeLayout.toJson(): String = layoutJsonFormat.encodeToString(
    ListeningModeLayoutJson.serializer(),
    ListeningModeLayoutJson(
        cover = CoverJson(cover.zoom, cover.centerX, cover.centerY),
        lyrics = lyrics.toJson(),
        lyricsLineCount = lyricsLineCount,
        playbackBar = playbackBar.toJson(),
        clock = clock.toJson(),
        pinsLyrics = pinsLyrics,
        pinsPlaybackBar = pinsPlaybackBar,
        pinsDisc = pinsDisc,
        pinsClock = pinsClock,
    ),
)

/** 읽을 수 없으면 null. 배치를 잃을 뿐이라 기본 배치로 다시 시작하면 된다. */
internal fun String.toListeningModeLayoutOrNull(): ListeningModeLayout? = runCatching {
    val json = layoutJsonFormat.decodeFromString(ListeningModeLayoutJson.serializer(), this)
    ListeningModeLayout(
        cover = ListeningModeCover(json.cover.zoom, json.cover.centerX, json.cover.centerY),
        lyrics = json.lyrics.toPanel(),
        lyricsLineCount = json.lyricsLineCount,
        playbackBar = json.playbackBar.toPanel(),
        clock = json.clock?.toPanel() ?: ListeningModeLayout.DEFAULT.clock,
        pinsLyrics = json.pinsLyrics,
        pinsPlaybackBar = json.pinsPlaybackBar,
        pinsDisc = json.pinsDisc,
        pinsClock = json.pinsClock ?: ListeningModeLayout.DEFAULT.pinsClock,
    )
}.getOrNull()

private fun ListeningModePanel.toJson() = PanelJson(x, y, width)

private fun PanelJson.toPanel() = ListeningModePanel(x, y, width)
