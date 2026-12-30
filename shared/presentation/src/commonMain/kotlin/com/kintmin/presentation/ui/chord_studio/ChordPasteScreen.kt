package com.kintmin.presentation.ui.chord_studio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.presentation.platform.rememberToaster
import org.koin.compose.viewmodel.koinViewModel

/**
 * 만들던 곡 위에 덮어 띄워, 곡과 함께 들어 보며 [placement] 에 붙일 화음을 고른다. 붙인 화음을 다시 연 자리면 그 [link] 번째 화음부터
 * 바꾼다.
 */
@Composable
fun ChordPasteScreen(
    placement: ChordPlacement,
    link: Int?,
    pcmOf: (MelodyMaterial) -> MelodyPcm?,
    onPaste: (ChordPerformance) -> Unit,
    onClose: () -> Unit,
) {
    // 붙인 화음을 고치고 와도 새로 붙일 화음을 고르던 느낌과 소리는 그대로 남아야 한다.
    val viewModel = koinViewModel<ChordStudioViewModel>(key = "section".takeIf { placement.section != null })
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    LaunchedEffect(placement) { viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(placement, link, pcmOf)) }
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ChordStudioEvent.Paste -> onPaste(event.chords)
                is ChordStudioEvent.ShowToast -> toaster.show(event.message)
                // 새 프로젝트로 저장하는 길은 만들던 곡이 없을 때만 있다.
                is ChordStudioEvent.NavigateToMelodyEdit, ChordStudioEvent.NavigateToBack -> Unit
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ChordStudioIntent.OnStop) }
    DisposableEffect(Unit) {
        onDispose { viewModel.sendIntent(ChordStudioIntent.OnStop) }
    }

    // 다시 열 때 지난번에 붙인 자리가 잠깐 보이지 않게 한다.
    if (data.placement == placement) {
        ChordStudioScreen(
            navigateToBack = {
                viewModel.sendIntent(ChordStudioIntent.OnClosePlacement)
                onClose()
            },
            data = data,
            sendIntent = viewModel::sendIntent,
            songPosition = viewModel.songPosition.collectAsState(),
        )
    }
}
