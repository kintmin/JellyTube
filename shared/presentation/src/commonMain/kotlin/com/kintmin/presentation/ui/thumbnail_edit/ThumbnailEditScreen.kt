package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.DetailTopAppBar
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailCanvasView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ThumbnailEditScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<ThumbnailEditViewModel>()

    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ThumbnailEditEvent.ShowToast -> toaster.show(event.message)
                ThumbnailEditEvent.NavigateToBack -> navigateToBack()
            }
        }
    }

    ThumbnailEditScreen(
        data = data,
        navigateToBack = navigateToBack,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun ThumbnailEditScreen(
    data: ThumbnailEditUiState,
    navigateToBack: () -> Unit,
    sendIntent: (ThumbnailEditIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "썸네일 편집",
                onClickBack = navigateToBack,
                actions = {
                    TextButton(
                        onClick = { sendIntent(ThumbnailEditIntent.OnClickSave) },
                        enabled = !data.isLoading && !data.isSaving,
                    ) {
                        Text(text = if (data.isSaving) "저장 중" else "저장")
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (data.isLoading) {
                CircularProgressIndicator()
            } else {
                ThumbnailCanvasView(
                    document = data.document,
                    images = data.images,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Preview
@Composable
private fun ThumbnailEditScreenPreview() {
    JellyTubeTheme {
        ThumbnailEditScreen(
            data = ThumbnailEditUiState.getMock(),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}
