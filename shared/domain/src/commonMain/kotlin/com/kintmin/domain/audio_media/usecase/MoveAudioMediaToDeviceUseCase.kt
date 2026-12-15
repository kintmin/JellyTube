package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.secret_mode.rule.secretAudioMediaJudge
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog
import com.kintmin.log.secret

class MoveAudioMediaToDeviceUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(audioMedia: AudioMedia): Result<AudioMedia> {
        val isSecret = audioTrackRepository.secretAudioMediaJudge(appLog)(audioMedia.id)
        return suspendRunCatching {
            // 기기 음악 폴더는 다른 앱이 모두 읽는다.
            if (isSecret) throw IllegalStateException("비밀 곡은 기기로 옮기지 않습니다.")
            if (audioMedia.audioFile !is AudioFile.App) throw IllegalStateException("이미 기기 파일을 가리키는 곡입니다.")
            audioMediaRepository.moveAudioToDevice(audioMedia.id).getOrThrow()
        }.onFailure {
            appLog.sendErrorLog(ErrorLog(LOG_TAG, "기기로 옮기기 실패: ${secret(audioMedia.name, isSecret)}", it))
        }
    }
}

private const val LOG_TAG = "MoveAudioMediaToDevice"
