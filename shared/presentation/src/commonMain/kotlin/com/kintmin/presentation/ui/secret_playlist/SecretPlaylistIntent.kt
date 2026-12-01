package com.kintmin.presentation.ui.secret_playlist

import com.kintmin.presentation.mvi.ThrottledIntent
import kotlin.time.Duration
import com.kintmin.presentation.ui.main.playlist.PlaylistIntent

sealed interface SecretPlaylistIntent {
    data class OnToggleSecretMode(val isEnabled: Boolean) : SecretPlaylistIntent
    data class OnSelectMinutes(val minutes: Int) : SecretPlaylistIntent

    /** 플레이리스트 카드를 홈과 같이 쓰므로 그 intent 를 그대로 받는다. */
    /**
     * 거르기 판정은 **싸고 있는 쪽이 한다.** 래퍼가 정하면 홈에서 일부러 거르지 않는 것까지
     * 비밀 화면에서만 걸러져, 같은 카드가 화면에 따라 다르게 동작한다.
     */
    data class OnPlaylistIntent(val intent: PlaylistIntent) : SecretPlaylistIntent, ThrottledIntent {
        override val throttleKey: Any get() = (intent as? ThrottledIntent)?.throttleKey ?: intent
        override val throttleWindow: Duration
            get() = (intent as? ThrottledIntent)?.throttleWindow ?: Duration.ZERO
    }
}
