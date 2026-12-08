package com.kintmin.presentation.ui.pitch_poc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.port.model.PitchPocModel
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.DetailTopAppBar
import com.kintmin.presentation.ui.pitch_poc.view.NoteBarsView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PitchPocScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<PitchPocViewModel>()
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is PitchPocEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    PitchPocScreen(
        navigateToBack = navigateToBack,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun PitchPocScreen(
    navigateToBack: () -> Unit,
    data: PitchPocUiState,
    sendIntent: (PitchPocIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "음정 분석 PoC", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(data.audioMediaName, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PitchPocModel.entries.forEach { model ->
                    FilterChip(
                        selected = model == data.selectedModel,
                        onClick = { sendIntent(PitchPocIntent.OnSelectModel(model)) },
                        enabled = !data.isRunning,
                        label = { Text(model.label) },
                    )
                }
            }
            Button(
                onClick = { sendIntent(PitchPocIntent.OnClickRun) },
                enabled = !data.isRunning && data.audioFileFullPath != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (data.isRunning) "분석 중" else "분석 시작")
            }
            data.progress?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            data.result?.let { result ->
                Text(result.modelLabel, style = MaterialTheme.typography.titleSmall)
                result.metrics.forEach { (name, value) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text(value, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                NoteBarsView(notes = result.notes, durationMs = result.durationMs)
                Text(result.dumpFilePath, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Preview
@Composable
fun PitchPocScreenPreview() {
    JellyTubeTheme {
        PitchPocScreen(navigateToBack = {}, data = PitchPocUiState.preview(), sendIntent = {})
    }
}
