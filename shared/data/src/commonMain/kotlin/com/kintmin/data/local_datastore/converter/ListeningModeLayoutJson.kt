package com.kintmin.data.local_datastore.converter

import com.kintmin.domain.listening_mode.model.ListeningModeCamera
import com.kintmin.domain.listening_mode.model.ListeningModeCover
import com.kintmin.domain.listening_mode.model.ListeningModeEffects
import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModePanel
import com.kintmin.domain.listening_mode.model.ListeningModePin
import com.kintmin.domain.listening_mode.model.ListeningModePlaybackBarStyle
import com.kintmin.domain.listening_mode.model.ListeningModeScreenEffect
import com.kintmin.domain.listening_mode.model.ListeningModeText
import com.kintmin.domain.listening_mode.model.ListeningModeWeather
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ListeningModeLayoutJson(
    val cover: CoverJson,
    val lyrics: PanelJson,
    val lyricsLineCount: Int,
    val playbackBar: PanelJson,
    val playbackTime: PanelJson,
    val playbackBarStyle: ListeningModePlaybackBarStyle,
    val clock: PanelJson,
    val texts: List<TextJson>,
    val shown: Set<ListeningModePin>,
    val weather: ListeningModeWeather,
    val screenEffect: ListeningModeScreenEffect,
    val camera: ListeningModeCamera,
)

@Serializable
private data class CoverJson(val zoom: Float, val centerX: Float, val centerY: Float)

@Serializable
private data class PanelJson(val x: Float, val y: Float, val width: Float)

@Serializable
private data class TextJson(val id: Long, val content: String, val panel: PanelJson)

/** 모르는 필드가 생겨도 읽을 수 있게 한다. 앱을 되돌려 설치한 경우 등. */
private val layoutJsonFormat = Json { ignoreUnknownKeys = true }

internal fun ListeningModeLayout.toJson(): String = layoutJsonFormat.encodeToString(
    ListeningModeLayoutJson.serializer(),
    ListeningModeLayoutJson(
        cover = CoverJson(cover.zoom, cover.centerX, cover.centerY),
        lyrics = lyrics.toJson(),
        lyricsLineCount = lyricsLineCount,
        playbackBar = playbackBar.toJson(),
        playbackTime = playbackTime.toJson(),
        playbackBarStyle = playbackBarStyle,
        clock = clock.toJson(),
        texts = texts.map { TextJson(it.id, it.content, it.panel.toJson()) },
        shown = shown,
        weather = effects.weather,
        screenEffect = effects.screen,
        camera = effects.camera,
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
        playbackTime = json.playbackTime.toPanel(),
        playbackBarStyle = json.playbackBarStyle,
        clock = json.clock.toPanel(),
        texts = json.texts.map { ListeningModeText(it.id, it.content, it.panel.toPanel()) },
        shown = json.shown,
        effects = ListeningModeEffects(json.weather, json.screenEffect, json.camera),
    )
}.getOrNull()

private fun ListeningModePanel.toJson() = PanelJson(x, y, width)

private fun PanelJson.toPanel() = ListeningModePanel(x, y, width)
