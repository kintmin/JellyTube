package com.kintmin.presentation.ui.melody_edit.material

import com.kintmin.domain.audio_edit.model.AudioWaveform
import com.kintmin.domain.audio_edit.usecase.ExtractAudioWaveformUseCase
import com.kintmin.domain.audio_edit.usecase.MeasureAudioDurationUseCase
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.usecase.FetchMelodyMaterialSourceFlowUseCase
import com.kintmin.domain.melody_studio.usecase.OpenMelodySoundUseCase
import com.kintmin.presentation.component.audio_timeline.waveformBucketCount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 음원의 소리와 제목, 파형을 불러와 지켜본다. 한 번 연 음원은 [load] 가 받은 scope 가 끝날 때까지 놓지 않는다. */
class MelodyMaterialLoader(
    private val openMelodySoundUseCase: OpenMelodySoundUseCase,
    private val fetchMelodyMaterialSourceFlowUseCase: FetchMelodyMaterialSourceFlowUseCase,
    private val measureAudioDurationUseCase: MeasureAudioDurationUseCase,
    private val extractAudioWaveformUseCase: ExtractAudioWaveformUseCase,
) {
    private val _states = MutableStateFlow<Map<MelodyMaterial, MelodyMaterialUiState>>(emptyMap())
    val states: StateFlow<Map<MelodyMaterial, MelodyMaterialUiState>> = _states.asStateFlow()

    private val jobs = mutableMapOf<MelodyMaterial, Job>()

    /** 기기가 함께 돌릴 수 있는 디코더 수가 정해져 있어 파형은 한 번에 하나씩 읽는다. */
    private val waveformMutex = Mutex()

    fun load(scope: CoroutineScope, materials: Set<MelodyMaterial>) {
        for (material in materials) {
            jobs.getOrPut(material) {
                scope.launch {
                    launch { openMelodySoundUseCase(material).collect { sound -> update(material) { it.copy(sound = sound) } } }
                    launch { observeSource(material) }
                }
            }
        }
    }

    /** 끊긴 음원을 다시 고르면 위치가 그대로여도 이제는 읽힐 수 있다. 권한을 되돌려 준 경우가 그렇다. */
    fun reopenIfDisconnected(scope: CoroutineScope, material: MelodyMaterial) {
        if (_states.value[material]?.sound != MelodySound.Disconnected) return
        jobs.remove(material)?.cancel()
        _states.update { it - material }
        load(scope, setOf(material))
    }

    /** 소리 스레드가 부른다. */
    fun pcmOf(material: MelodyMaterial): MelodyPcm? = (_states.value[material]?.sound as? MelodySound.Playable)?.pcm

    /** scope 가 끝난 뒤 음원을 모두 놓을 때까지 기다린다. */
    suspend fun awaitReleased() = jobs.values.joinAll()

    private suspend fun observeSource(material: MelodyMaterial) {
        fetchMelodyMaterialSourceFlowUseCase(material)
            .onEach { source -> update(material) { it.copy(title = source?.title) } }
            .map { it?.location }
            .distinctUntilChanged()
            .collectLatest { location ->
                update(material) { it.copy(durationMs = null, waveform = AudioWaveform.EMPTY) }
                if (location == null) return@collectLatest
                val durationMs = measureAudioDurationUseCase(location).getOrNull() ?: return@collectLatest
                update(material) { it.copy(durationMs = durationMs) }
                waveformMutex.withLock {
                    // 파형이 없어도 배치는 고칠 수 있다.
                    extractAudioWaveformUseCase(location, waveformBucketCount(durationMs))
                        .catch { update(material) { it.copy(waveform = AudioWaveform.EMPTY) } }
                        .collect { waveform -> update(material) { it.copy(waveform = waveform) } }
                }
            }
    }

    private fun update(material: MelodyMaterial, transform: (MelodyMaterialUiState) -> MelodyMaterialUiState) {
        _states.update { it + (material to transform(it[material] ?: MelodyMaterialUiState())) }
    }
}
