package com.kintmin.jellytube.service.playback

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.kintmin.domain.listening_stats.model.ListenStartReason

/** 현재 곡이 바뀐 사건이 들은 기록에서 무엇인지. [restartsIfSame] 은 같은 곡이 다시 걸렸을 때 새로 듣기인지다. */
data class ListeningItemChange(val startReason: ListenStartReason, val restartsIfSame: Boolean)

fun listeningItemChangeOf(@Player.MediaItemTransitionReason transitionReason: Int): ListeningItemChange =
    when (transitionReason) {
        Player.MEDIA_ITEM_TRANSITION_REASON_AUTO -> ListeningItemChange(ListenStartReason.AUTO_ADVANCE, restartsIfSame = true)
        Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT -> ListeningItemChange(ListenStartReason.REPEAT, restartsIfSame = true)
        // 한 곡뿐인 목록에서 반복을 켜고 다음·이전을 누르면 같은 곡으로의 곡 이동이 온다.
        Player.MEDIA_ITEM_TRANSITION_REASON_SEEK -> ListeningItemChange(ListenStartReason.USER_SELECTED, restartsIfSame = true)
        // 목록만 바뀌고 듣던 곡은 그대로인 경우다 — 주변 곡을 갈거나 같은 곡의 파일을 바꿔 끼웠다.
        else -> ListeningItemChange(ListenStartReason.USER_SELECTED, restartsIfSame = false)
    }

/**
 * 곡 전환 없이 지금 곡을 처음부터 다시 듣게 하는 명령을 알린다. 재생기는 이것을 위치 이동으로만 알려
 * 탐색바와 구별할 수 없으므로, 세션이 내리는 명령을 여기서 가른다.
 *
 * 위치만 옮기는 명령(`seekTo(ms)`, 앞뒤로 감기)은 일부러 다루지 않는다 — 탐색바와 구간 반복이 쓰는 길이다.
 */
@OptIn(UnstableApi::class)
class RestartDetectingPlayer(player: Player, private val onRestart: () -> Unit) : ForwardingPlayer(player) {

    override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
        // 자리를 함께 넘기는 탐색도 있다. 처음이 아닌 위치로 가는 것은 탐색바와 같은 이동이다.
        val isRestart = isCurrentItem(mediaItemIndex) && positionMs <= 0L
        super.seekTo(mediaItemIndex, positionMs)
        if (isRestart) onRestart()
    }

    override fun seekToDefaultPosition(mediaItemIndex: Int) {
        val isCurrent = isCurrentItem(mediaItemIndex)
        super.seekToDefaultPosition(mediaItemIndex)
        if (isCurrent) onRestart()
    }

    /** 끝난 곡에서 재생을 누르면 세션이 이것을 부른다. */
    override fun seekToDefaultPosition() {
        val hasItem = currentMediaItem != null
        super.seekToDefaultPosition()
        if (hasItem) onRestart()
    }

    /** 앞 곡으로 가지 않았으면 지금 곡을 처음으로 되감은 것이다. */
    override fun seekToPrevious() {
        val index = currentMediaItemIndex
        val hadItem = currentMediaItem != null
        super.seekToPrevious()
        if (hadItem && currentMediaItemIndex == index) onRestart()
    }

    private fun isCurrentItem(mediaItemIndex: Int) = currentMediaItem != null && mediaItemIndex == currentMediaItemIndex
}
