package com.kintmin.presentation.ui.playlist_detail.list

import androidx.compose.runtime.Immutable
import com.kintmin.domain.audio_track.model.AudioTrackAggregate
import com.kintmin.presentation.extension.Korean
import com.kintmin.presentation.extension.toKoreanParts
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// 아래 분해 캐시가 Lazy 필드라 안정성 추론이 깨진다. 그러면 행 비교가 내용 대조에서 인스턴스
// 대조로 내려가, 목록이 다시 방출될 때마다 보이는 행이 전부 다시 그려진다.
@Immutable
data class PlaylistDetailListItemUiState(
    val id: Int,
    val mediaName: String,
    val artist: String,
    val audioDuration: Duration?,
    val description: String,
    val source: String,
    val audioFileFullPath: String,
    val imageFileFullPath: String?,
    val sequence: Int,
    val playbackDeviceUri: String? = null,
    val isAudioUnavailable: Boolean = false,
) {
    // 검색은 글자마다 목록 전체를 훑는다. 제목 분해를 그때마다 하지 않도록 곡마다 한 번만 한다.
    internal val searchParts: List<Korean> by lazy { mediaName.toKoreanParts() }

    val subTitle: String get() = "$artist | $audioDurationString | $description"

    private val audioDurationString: String
        get() = audioDuration?.to_hh_colon_mm_colon_ss() ?: "알 수 없음"

    companion object {
        fun getMock(index: Int = 1) = PlaylistDetailListItemUiState(
            id = index,
            mediaName = "미디어",
            artist = "아티스트",
            audioDuration = 500.seconds,
            description = "설명설명설명설명",
            source = "https://example.com",
            audioFileFullPath = "",
            imageFileFullPath = null,
            sequence = index
        )

        fun getMockList() = List(5) { index -> getMock(index) }
    }
}

internal fun AudioTrackAggregate.toPlaylistDetailListItemUiState() = PlaylistDetailListItemUiState(
    id = audioMedia.id,
    mediaName = audioMedia.name,
    artist = audioMedia.artist,
    // 재생·표시 모두 편집본이 있으면 편집본 기준이다
    audioDuration = audioMedia.playbackDuration,
    description = audioMedia.description,
    source = audioMedia.source,
    audioFileFullPath = audioMedia.playbackLocation,
    imageFileFullPath = audioMedia.displayImageFileFullPath,
    sequence = audioTrack.trackSequence,
    playbackDeviceUri = audioMedia.playbackDeviceUri,
    isAudioUnavailable = audioMedia.isAudioUnavailable,
)
