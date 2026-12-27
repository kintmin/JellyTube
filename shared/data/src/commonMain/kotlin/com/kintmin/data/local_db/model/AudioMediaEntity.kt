package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.kintmin.domain.audio_media.rule.AudioMediaTextLimit
import kotlin.time.Clock

/**
 * [source] 는 받은 주소 그대로이고 고유 제약이 없다. 같은 영상도 주소 모양이 달라 문자열로는
 * 같은 곡을 가릴 수 없어, 받을 때 도메인이 같은 곡 키로 가린다.
 */
@Entity(
    tableName = "AUDIO_MEDIA",
    indices = [
        Index(value = ["source"]),
        Index(value = ["deviceAudioUri"], unique = true),
        Index(value = ["deviceAudioSha256"]),
    ],
)
data class AudioMediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val source: String,
    val name: String,
    val artist: String,
    val description: String,
    val rawAudioDurationSeconds: Long? = null,
    /** 앱이 가진 원본 파일명. [deviceAudioUri] 와 둘 중 하나만 채운다. */
    val audioFileNameWithExt: String?,
    val imageFileNameWithExt: String? = null,
    /**
     * 사용자가 고른 썸네일 파일명. null이면 받아 온 정본([imageFileNameWithExt])을 쓴다.
     * 정본 파일은 바꾼 뒤에도 지우지 않아 언제든 되돌릴 수 있다.
     */
    val customImageFileNameWithExt: String? = null,
    val lyricFileNameWithExt: String? = null,
    val tjKaraokeNumber: String? = null,
    /**
     * 편집본 파일명. null이면 편집본이 없다는 뜻이고 원본([audioFileNameWithExt])을 그대로 쓴다.
     * 원본 파일은 편집 후에도 지우지 않아 언제든 되돌릴 수 있다.
     */
    val editedAudioFileNameWithExt: String? = null,
    /** 편집본 길이(초). [editedAudioFileNameWithExt]와 항상 같이 채우고 같이 비운다. */
    val editedAudioDurationSeconds: Long? = null,
    val rawCreatedTime: Long = Clock.System.now().toEpochMilliseconds(),
    /** 사용자가 가사를 붙이거나 고친 시각. 받을 때 자동으로 붙은 가사는 남기지 않는다. 가사를 지우면 비운다. */
    val lyricsEditedTime: Long? = null,
    /** 음원 편집을 저장하거나 임시 저장한 시각. 원본으로 되돌리면 비운다. */
    val audioEditedTime: Long? = null,
    /** 기기에 있는 원본의 content URI. 원본을 앱이 갖지 않는 곡이다. */
    val deviceAudioUri: String? = null,
    /** 원본을 열지 못한 것을 마지막으로 알게 된 시각. 다시 열리면 비운다. */
    val audioUnavailableTime: Long? = null,
    /**
     * [deviceAudioUri] 가 가리키는 원본의 내용 해시. 원본을 잃은 곡을 같은 파일에 다시 잇는 열쇠다 —
     * 기기로 옮긴 곡은 [source] 가 받은 주소라 거기서 내용을 알 수 없다.
     */
    val deviceAudioSha256: String? = null,
    /** 썸네일 편집을 저장하거나 임시 저장한 시각. 편집 문서와 같이 채우고 같이 비운다. */
    val thumbnailEditedTime: Long? = null,
)

/**
 * 화면과 플레이리스트 커버에 쓸 썸네일 파일명. 고른 것이 있으면 그것, 없으면 정본.
 *
 * entity 바깥에 두는 이유는 Room 이 계산 프로퍼티를 컬럼으로 잡으려 들지 않게 하기 위해서다.
 */
internal val AudioMediaEntity.displayImageFileNameWithExt: String?
    get() = customImageFileNameWithExt ?: imageFileNameWithExt

/** 유튜브·파일 태그·다른 기기 어느 출처도 길이를 보장하지 않아 넣기 전에 자른다. */
internal fun AudioMediaEntity.clampText(): AudioMediaEntity = copy(
    name = AudioMediaTextLimit.clampName(name),
    artist = AudioMediaTextLimit.clampArtist(artist),
    description = AudioMediaTextLimit.clampDescription(description),
)
