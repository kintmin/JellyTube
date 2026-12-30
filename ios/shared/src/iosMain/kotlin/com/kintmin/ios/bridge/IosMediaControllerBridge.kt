package com.kintmin.ios.bridge

/**
 * Swift 가 구현하는 오디오 재생 창구. 구현은 `MediaControllerEngine`(AVAudioEngine) 이다.
 *
 * 원시 조작만 받는다. 큐·셔플·반복은 플레이어가 원래 들고 있는 기능이라 Swift 에 맡기고,
 * 구간반복은 `IosPlaybackController` 가 쥔다.
 */
interface IosMediaControllerBridge {

    /** 여러 번 불려도 안전해야 한다. */
    fun initializeMediaController()

    /** 같은 목록이면 현재 재생을 끊지 않는다. */
    fun play(playlistId: Int, startMediaId: Int?, items: List<IosMediaItem>)

    fun pause()
    fun resume()
    fun playPrevious()
    fun playNext()

    /** 반복 중이면 마지막 곡에서도 참이다. */
    fun hasNext(): Boolean
    fun seek(positionMillis: Long)

    fun isPlaying(): Boolean

    /** 지금 걸려 있는 곡. 큐의 진실은 Swift 가 쥐므로 Kotlin 은 여기서만 읽는다. */
    fun playingItem(): IosMediaItem?

    /** 큐를 실제로 틀 순서대로. 섞기가 켜져 있으면 섞인 순서다. */
    fun playOrder(): List<IosMediaItem>

    /** 큐에 없는 곡이면 아무것도 하지 않는다. */
    fun skipTo(mediaId: String)

    fun containsItem(mediaId: String): Boolean

    fun currentPositionMillis(): Long
    fun durationMillis(): Long

    fun setShuffleMode(isShuffle: Boolean)
    fun setRepeatMode(isRepeat: Boolean)
    fun setPlaybackSpeed(speed: Float)
    fun setPlaybackPitchSemitone(semitone: Int)

    /** 재생 노드의 볼륨(0~1). 믹서가 아니라 노드를 깎아야 나중에 붙는 소리가 같이 줄지 않는다. */
    fun setVolume(volume: Float)

    fun addItem(item: IosMediaItem, atStart: Boolean)

    fun removeItem(mediaId: String)

    /** 재생을 멈추고 큐를 비운다. 한 곡씩 빼면 빠진 자리를 다음 곡이 이어받아 잠깐 재생된다. */
    fun clearQueue()

    fun replaceItem(mediaId: String, item: IosMediaItem)

    /** 재생을 다시 걸지 않고 표시 정보만 바꾼다. 재생 파일은 큐의 것을 그대로 쓴다. */
    fun updateItemInfo(mediaId: String, item: IosMediaItem)
}

/**
 * `MediaControlData` 의 거울. 원본은 presentation 에 있고 그 모듈은 프레임워크에 export
 * 되지 않아 Swift 가 볼 수 없다.
 *
 * [fileFullPath] 와 [artworkFileFullPath] 는 URL 이 아니라 파일 경로다.
 */
data class IosMediaItem(
    val mediaId: String,
    val fileFullPath: String,
    val title: String,
    val description: String,
    val artist: String,
    val durationMillis: Long,
    val artworkFileFullPath: String?,
)
