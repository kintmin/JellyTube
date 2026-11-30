package com.kintmin.presentation.playback_log

import com.kintmin.domain.secret_mode.usecase.FetchSecretAudioMediaIdListFlowUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import com.kintmin.log.secret
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * **[reason] 만 플랫폼 소유다.** 두 재생 엔진이 주는 이유가 같은 종류의 정보가 아니어서 —
 * 한쪽은 상태기계의 사유를, 다른 쪽은 호출 자리를 준다 — 공통 어휘로 맞추면 구분이 사라진다.
 *
 * **앱에 하나이고 [scope] 는 끝까지 산다.** 재생 기구가 내려간 뒤에도 다음 재생의 첫 줄을
 * 가릴 수 있어야 하므로 비밀 곡 목록 구독을 끊지 않는다.
 */
class PlaybackLog(
    private val appLog: AppLog,
    fetchSecretAudioMediaIdListFlowUseCase: FetchSecretAudioMediaIdListFlowUseCase,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {

    // 찍는 자리가 전부 동기라 그때 조회할 수 없다.
    private val secretAudioMediaIds =
        fetchSecretAudioMediaIdListFlowUseCase().map { it.toSet() }.stateIn(scope, SharingStarted.Eagerly, null)

    fun songChanged(mediaId: String?, title: String?, reason: String) =
        debug("곡 바뀜($reason): mediaId=$mediaId ${secret(title, isSecret(mediaId))}")

    fun playStateChanged(isPlaying: Boolean, mediaId: String?, reason: String) =
        debug("${if (isPlaying) "재생" else "일시정지"}($reason): mediaId=$mediaId")

    /**
     * 예외가 없는 플랫폼도 있다 — Swift 의 오류는 Kotlin 예외로 건너오지 못한다. 그러면 수집기가 [message]
     * 로 묶으므로 건마다 다른 값은 [detail] 과 [mediaId] 로 빼고 [message] 는 고정 문구로 둔다.
     */
    fun failed(message: String, mediaId: String?, throwable: Throwable? = null, detail: String? = null) =
        appLog.sendErrorLog(
            ErrorLog(
                LogTag.PLAYBACK,
                message,
                throwable,
                listOf("mediaId" to mediaId, "detail" to detail).mapNotNull { (key, value) -> value?.let { key to it } }.toMap(),
            ),
        )

    private fun isSecret(mediaId: String?): Boolean {
        val secretIds = secretAudioMediaIds.value ?: return true
        val id = mediaId?.toIntOrNull() ?: return true
        return id in secretIds
    }

    private fun debug(message: String) = appLog.sendDebugLog(DebugLog(LogTag.PLAYBACK, message))
}
