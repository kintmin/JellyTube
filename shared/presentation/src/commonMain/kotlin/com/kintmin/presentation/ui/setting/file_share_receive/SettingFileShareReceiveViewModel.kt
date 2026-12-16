package com.kintmin.presentation.ui.setting.file_share_receive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.local_network.FileShareServerController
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

    /**
     * 화면의 [ServerStatus] 는 서버 상태를 **수집해** 옮긴 것이라 한 디스패치 늦는다. 연타의
     * 두 번째가 그 사이에 들어오므로 서버 상태를 직접 본다.
     */
    private fun startServer() {
        if (fileShareServerController.isRunning.value) return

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

