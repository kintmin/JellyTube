package com.kintmin.presentation.ui.pitch_poc

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.pitch.usecase.ExtractVocalNotesUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.AnalyzeVocalPitchPoc
import com.kintmin.presentation.port.model.PitchPocModel
import com.kintmin.presentation.port.model.PitchPocReport
import com.kintmin.presentation.ui.pitch_poc.navigation.PitchPocScreenRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class PitchPocViewModel constructor(
    savedStateHandle: SavedStateHandle,
    fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    private val analyzeVocalPitchPoc: AnalyzeVocalPitchPoc,
    private val extractVocalNotesUseCase: ExtractVocalNotesUseCase,
) : ViewModel() {
    private val audioMediaId = savedStateHandle.toRoute<PitchPocScreenRoute>().audioMediaId

    private val _uiState = MutableStateFlow(PitchPocUiState())
    val uiState: StateFlow<PitchPocUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<PitchPocEvent>(Channel.BUFFERED)
    val eventFlow: Flow<PitchPocEvent> = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val audioMedia = fetchAudioMediaDetailFlowUseCase(audioMediaId).firstOrNull()?.firstOrNull()?.audioMedia
                ?: return@launch
            _uiState.update {
                it.copy(audioMediaName = audioMedia.name, audioFileFullPath = audioMedia.audioFileFullPath)
            }
        }
    }

    private val intents = Channel<PitchPocIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: PitchPocIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: PitchPocIntent) {
        when (intent) {
            is PitchPocIntent.OnSelectModel -> _uiState.update { it.copy(selectedModel = intent.model) }
            PitchPocIntent.OnClickRun -> run()
        }
    }

    private fun run() {
        val state = _uiState.value
        val path = state.audioFileFullPath ?: return
        if (state.isRunning) return
        _uiState.update { it.copy(isRunning = true, progress = "준비 중", result = null) }
        viewModelScope.launch {
            analyzeVocalPitchPoc.analyze(path, state.selectedModel) { message ->
                _uiState.update { it.copy(progress = message) }
            }
                .onSuccess { report -> _uiState.update { it.copy(result = report.toResult(state.selectedModel)) } }
                .onFailure { eventChannel.send(PitchPocEvent.ShowToast(it.message ?: "실패")) }
            _uiState.update { it.copy(isRunning = false, progress = null) }
        }
    }

    private fun PitchPocReport.toResult(model: PitchPocModel): PitchPocResult {
        val notes = extractVocalNotesUseCase(f0Hz, hopMs)
        val voiced = f0Hz.count { it > 0f } * 100 / maxOf(f0Hz.size, 1)
        return PitchPocResult(
            modelLabel = model.label,
            metrics = listOfNotNull(
                "곡 길이" to "${audioSeconds.roundToInt()}초",
                "디코딩" to "${decodeMs.seconds()}초",
                ("분리" to "${separationMs.seconds()}초 (RTF ${(separationMs / 1000.0 / audioSeconds).round(3)})")
                    .takeIf { separationMs > 0 },
                "추론" to "${inferenceMs.seconds()}초 (RTF ${(inferenceMs / 1000.0 / audioSeconds).round(3)})",
                "최대 PSS" to "${peakPssMb}MB",
                "배터리 온도" to "${batteryTempBefore}℃ → ${batteryTempAfter}℃",
                "배터리" to "$batteryLevelBefore% → $batteryLevelAfter%",
                "유성 비율" to "$voiced%",
                "음표" to "${notes.size}개",
            ),
            notes = notes,
            durationMs = (audioSeconds * 1000).toLong(),
            dumpFilePath = dumpFilePath,
        )
    }

    private fun Long.seconds() = (this / 100.0).roundToInt() / 10.0

    private fun Double.round(digits: Int): Double {
        var scale = 1.0
        repeat(digits) { scale *= 10 }
        return (this * scale).roundToInt() / scale
    }
}
