package com.kintmin.presentation.ui.setting.file_share_receive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.FileShareServerController
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingFileShareReceiveViewModel constructor(
    private val fileShareServerController: FileShareServerController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingFileShareReceiveUiState())
    val uiState: StateFlow<SettingFileShareReceiveUiState> = _uiState.asStateFlow()

    init {
        observeServerStatus()
    }

    private val intents = Channel<SettingFileShareReceiveIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: SettingFileShareReceiveIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: SettingFileShareReceiveIntent) {
        when (intent) {
            SettingFileShareReceiveIntent.OnClickStartServer -> startServer()
            SettingFileShareReceiveIntent.OnClickStopServer -> fileShareServerController.stop()
        }
    }

    private fun startServer() {
        if (_uiState.value.serverStatus == ServerStatus.RUNNING) return

        fileShareServerController.start()
    }

    private fun observeServerStatus() {
        viewModelScope.launch {
            fileShareServerController.isRunning.collect { isRunning ->
                _uiState.update {
                    it.copy(serverStatus = if (isRunning) ServerStatus.RUNNING else ServerStatus.STOPPED)
                }
            }
        }
    }
}

