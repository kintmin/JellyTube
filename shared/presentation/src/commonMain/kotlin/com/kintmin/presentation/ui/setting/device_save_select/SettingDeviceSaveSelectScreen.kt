package com.kintmin.presentation.ui.setting.device_save_select

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.presentation.designsystem.component.BottomActionBar
import com.kintmin.presentation.designsystem.component.BottomActionButton
import com.kintmin.presentation.designsystem.component.JellyTubeChipDefaults
import com.kintmin.presentation.designsystem.component.list.EmptyStateView
import com.kintmin.presentation.designsystem.component.text_field.CollapsibleSearchField
import com.kintmin.presentation.designsystem.component.text_field.FloatingSearchFieldHeight
import com.kintmin.presentation.designsystem.component.text_field.SearchToggleButton
import com.kintmin.presentation.designsystem.component.text_field.floatingField
import com.kintmin.presentation.designsystem.component.top_app_bar.SelectionTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.platform.device.AppPermission
import com.kintmin.presentation.platform.device.DeviceSaveFlow
import com.kintmin.presentation.platform.device.SystemSettingsTarget
import com.kintmin.presentation.platform.device.deviceSaveFlow
import com.kintmin.presentation.platform.device.rememberPermissionController
import com.kintmin.presentation.platform.device.rememberSystemSettingsOpener
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.share.rememberAudioFileSharer
import com.kintmin.presentation.ui.setting.device_save_select.dialog.RingtoneDefaultChangeDialog
import com.kintmin.presentation.ui.setting.device_save_select.dialog.RingtoneTooLongDialog
import com.kintmin.presentation.ui.setting.device_save_select.dialog.StoragePermissionDialog
import com.kintmin.presentation.ui.setting.device_save_select.list.SettingDeviceSaveSelectListItemView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingDeviceSaveSelectScreen(
    navigateToBack: () -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
) {
    val viewModel = koinViewModel<SettingDeviceSaveSelectViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val permissionController = rememberPermissionController()
    val audioFileSharer = rememberAudioFileSharer()
    val systemSettingsOpener = rememberSystemSettingsOpener()
    var hasRequestedStoragePermission by remember { mutableStateOf(false) }
    var isStoragePermissionDialogVisible by remember { mutableStateOf(false) }
    var tooLongAudioMediaId by remember { mutableStateOf<Int?>(null) }
    var pendingRingtoneShare by remember {
        mutableStateOf<SettingDeviceSaveSelectEvent.ConfirmRingtoneShare?>(null)
    }

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is SettingDeviceSaveSelectEvent.ShowToast ->
                    toaster.show(event.message)

                is SettingDeviceSaveSelectEvent.ShowRingtoneTooLong ->
                    tooLongAudioMediaId = event.audioMediaId

                is SettingDeviceSaveSelectEvent.ConfirmRingtoneShare ->
                    pendingRingtoneShare = event
            }
        }
    }

    RingtoneTooLongDialog(
        isShow = tooLongAudioMediaId != null,
        onDismiss = { tooLongAudioMediaId = null },
        onConfirmEdit = { tooLongAudioMediaId?.let(navigateToAudioEdit) },
    )
    RingtoneDefaultChangeDialog(
        isShow = pendingRingtoneShare != null,
        onDismiss = { pendingRingtoneShare = null },
        onConfirmShare = {
            pendingRingtoneShare?.let { share ->
                if (!audioFileSharer.share(share.fileFullPath, share.title, share.artist)) {
                    toaster.show("공유 화면을 열 수 없습니다.")
                }
            }
        },
    )

    StoragePermissionDialog(
        isShow = isStoragePermissionDialogVisible,
        onOpenSettings = {
            isStoragePermissionDialogVisible = false
            if (!systemSettingsOpener.open(SystemSettingsTarget.AppPermissions)) {
                toaster.show("설정을 열 수 없습니다. 직접 설정 앱에서 허용해주세요.")
            }
        },
        onDismiss = { isStoragePermissionDialogVisible = false },
    )

    SettingDeviceSaveSelectScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        onClickSave = {
            // 저장 권한이 OS 버전별로 필요한지는 구현이 판단한다.
            if (permissionController.isGranted(AppPermission.MediaStorage)) {
                viewModel.sendIntent(SettingDeviceSaveSelectIntent.OnClickSaveToDevice)
            } else if (hasRequestedStoragePermission) {
                isStoragePermissionDialogVisible = true
            } else {
                hasRequestedStoragePermission = true
                permissionController.request(listOf(AppPermission.MediaStorage)) { result ->
                    if (result[AppPermission.MediaStorage] == true) {
                        viewModel.sendIntent(SettingDeviceSaveSelectIntent.OnClickSaveToDevice)
                    } else {
                        toaster.show("저장 권한이 없어 기기에 저장할 수 없습니다.")
                    }
                }
            }
        },
        sendIntent = viewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingDeviceSaveSelectScreen(
    uiState: SettingDeviceSaveSelectUiState,
    navigateToBack: () -> Unit,
    onClickSave: () -> Unit,
    sendIntent: (SettingDeviceSaveSelectIntent) -> Unit,
) {
    var isSearchFieldVisible by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    fun changeSearchText(text: String) {
        searchText = text
        sendIntent(SettingDeviceSaveSelectIntent.OnChangeSearchText(text))
    }
    fun closeSearchField() {
        isSearchFieldVisible = false
        changeSearchText("")
    }
    val isRingtoneShareFlow = deviceSaveFlow == DeviceSaveFlow.RingtoneShareSheet

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SelectionTopAppBar(
                title = if (isRingtoneShareFlow) "벨소리로 쓸 음원 선택" else "기기에 저장할 음원 선택",
                selectedCount = uiState.checkedItemCount,
                onClickBack = navigateToBack,
                onClearSelection = { sendIntent(SettingDeviceSaveSelectIntent.OnClickClearCheckedItemList) },
                actions = {
                    SearchToggleButton(
                        isSearchFieldVisible = isSearchFieldVisible,
                        contentDescription = "음원 검색",
                        onClick = {
                            if (isSearchFieldVisible) closeSearchField() else isSearchFieldVisible = true
                        },
                    )
                },
            )
        },
        bottomBar = {
            if (uiState.checkedItemCount == 0) return@Scaffold
            Column(modifier = Modifier.imePadding()) {
                if (!isRingtoneShareFlow) {
                    ExportTargetSelector(
                        selectedTargetList = uiState.selectedTargetList,
                        sendIntent = sendIntent,
                    )
                }
                BottomActionBar {
                    BottomActionButton(
                        text = when {
                            uiState.isSaving -> "저장 중…"
                            isRingtoneShareFlow -> "벨소리로 사용"
                            else -> "${uiState.checkedItemCount}개 기기에 저장"
                        },
                        enabled = uiState.isSaveEnabled,
                        onClick = onClickSave,
                    )
                }
            }
        },
    ) { innerPadding ->
        // 필드가 목록 위에 뜨므로 그만큼 목록 머리를 비워 첫 곡이 가려지지 않게 한다.
        val searchFieldInset by animateDpAsState(
            targetValue = if (isSearchFieldVisible) FloatingSearchFieldHeight else 0.dp,
            label = "searchFieldInset",
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            val audioMediaList = uiState.audioMediaList.orEmpty()
            if (uiState.audioMediaList?.isEmpty() == true) {
                EmptyStateView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = searchFieldInset + 48.dp),
                    icon = if (uiState.isFilteredBySearch) Icons.Rounded.SearchOff else Icons.Rounded.LibraryMusic,
                    title = if (uiState.isFilteredBySearch) "검색어와 일치하는 곡이 없습니다" else "아직 담긴 곡이 없습니다",
                    description = if (uiState.isFilteredBySearch) null else "가져오기 탭에서 곡을 먼저 가져와 주세요",
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = searchFieldInset,
                    bottom = innerPadding.calculateBottomPadding(),
                ),
            ) {
                items(
                    count = audioMediaList.size,
                    key = { index -> audioMediaList[index].id },
                ) { index ->
                    SettingDeviceSaveSelectListItemView(
                        modifier = Modifier.height(56.dp),
                        data = audioMediaList[index],
                        sendIntent = sendIntent,
                    )
                }
            }
            CollapsibleSearchField(
                visible = isSearchFieldVisible,
                value = searchText,
                placeholder = "음원 제목 검색",
                onValueChange = ::changeSearchText,
                onClose = ::closeSearchField,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExportTargetSelector(
    selectedTargetList: List<AudioExportTarget>,
    sendIntent: (SettingDeviceSaveSelectIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .padding(horizontal = screenHorizontalMargin)
            .fillMaxWidth()
            .floatingField(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large)
            .padding(16.dp),
    ) {
        Text(
            text = "어떤 용도로 쓸지 고르세요",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "고른 용도마다 복사본이 하나씩 생깁니다",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AudioExportTarget.entries.forEach { target ->
                val isSelected = selectedTargetList.contains(target)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        sendIntent(SettingDeviceSaveSelectIntent.OnToggleExportTarget(target))
                    },
                    label = {
                        Text(text = target.displayName)
                    },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                    colors = JellyTubeChipDefaults.filterChipColors(),
                )
            }
        }
    }
}

@Preview
@Composable
private fun ExportTargetSelectorPreview() {
    JellyTubeTheme {
        ExportTargetSelector(
            selectedTargetList = SettingDeviceSaveSelectUiState.DEFAULT_TARGET_LIST,
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun SettingDeviceSaveSelectScreenPreview() {
    JellyTubeTheme {
        SettingDeviceSaveSelectScreen(
            uiState = SettingDeviceSaveSelectUiState.getMock(),
            navigateToBack = {},
            onClickSave = {},
            sendIntent = {},
        )
    }
}
