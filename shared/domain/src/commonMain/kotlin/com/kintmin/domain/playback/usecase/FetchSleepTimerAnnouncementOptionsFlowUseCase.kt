package com.kintmin.domain.playback.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.playback.model.SleepTimerAnnouncementOptions
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class FetchSleepTimerAnnouncementOptionsFlowUseCase(
    private val fetchSleepTimerAnnouncementMediaIdFlowUseCase: FetchSleepTimerAnnouncementMediaIdFlowUseCase,
    private val audioMediaRepository: AudioMediaRepository,
    private val secretModeRepository: SecretModeRepository,
) {
    operator fun invoke(): Flow<SleepTimerAnnouncementOptions> = combine(
        fetchSleepTimerAnnouncementMediaIdFlowUseCase(),
        audioMediaRepository.getAudioMediaListBySecretFlow(),
        secretModeRepository.isEnabledFlow,
    ) { savedId, lists, isSecretModeEnabled -> resolve(savedId, lists.general, lists.secret, isSecretModeEnabled) }

    internal fun resolve(
        savedId: Int?,
        generalList: List<AudioMedia>,
        secretList: List<AudioMedia>,
        isSecretModeEnabled: Boolean,
    ): SleepTimerAnnouncementOptions {
        val generalSelectable = generalList.filter { it.fitsSleepTimerAnnouncement }
        val secretSelectable = secretList.filter { it.fitsSleepTimerAnnouncement }
        val selectedSecret = secretSelectable.firstOrNull { it.id == savedId }
        return SleepTimerAnnouncementOptions(
            selected = generalSelectable.firstOrNull { it.id == savedId } ?: selectedSecret,
            isSelectedHidden = selectedSecret != null && !isSecretModeEnabled,
            secretSelectable = if (isSecretModeEnabled) secretSelectable else emptyList(),
            generalSelectable = generalSelectable,
        )
    }
}
