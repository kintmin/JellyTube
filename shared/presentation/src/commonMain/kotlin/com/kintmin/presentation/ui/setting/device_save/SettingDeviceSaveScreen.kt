package com.kintmin.presentation.ui.setting.device_save

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessAlarm
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.device.DeviceSaveFlow
import com.kintmin.presentation.platform.device.SystemSettingsTarget
import com.kintmin.presentation.platform.device.deviceSaveFlow
import com.kintmin.presentation.platform.device.rememberSystemSettingsOpener
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.setting.device_save.ringtone.SettingDeviceSaveRingtoneScreen
import com.kintmin.presentation.ui.setting.section.SettingActionGuideCardView

@Composable
fun SettingDeviceSaveScreen(
    navigateToBack: () -> Unit,
    navigateToDeviceSaveSelect: () -> Unit,
) {
    if (deviceSaveFlow != DeviceSaveFlow.MediaStore) {
        SettingDeviceSaveRingtoneScreen(
            navigateToBack = navigateToBack,
            onClickGoToSelect = navigateToDeviceSaveSelect,
            isOsSupported = deviceSaveFlow == DeviceSaveFlow.RingtoneShareSheet,
        )
        return
    }

    val toaster = rememberToaster()
    val systemSettingsOpener = rememberSystemSettingsOpener()

    SettingDeviceSaveScreen(
        navigateToBack = navigateToBack,
        onClickGoToSave = navigateToDeviceSaveSelect,
        onClickGoToAlarm = {
            if (!systemSettingsOpener.open(SystemSettingsTarget.Alarm)) {
                toaster.showLong("시계 앱을 열 수 없습니다. 시계 앱에서 직접 알람음을 설정해주세요.")
            }
        },
        onClickGoToSoundSetting = {
            if (!systemSettingsOpener.open(SystemSettingsTarget.Sound)) {
                toaster.showLong("소리 설정 화면을 열 수 없습니다.")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingDeviceSaveScreen(
    navigateToBack: () -> Unit,
    onClickGoToSave: () -> Unit,
    onClickGoToAlarm: () -> Unit,
    onClickGoToSoundSetting: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "알람음 및 벨소리로 쓰기",
                onClickBack = navigateToBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            // 저장하기 전에는 알람음·벨소리 목록에 나타나지 않는다. 그 순서를 단계 머리말이 말한다.
            StepGroup(title = "1단계: 기기에 저장") {
                SettingActionGuideCardView(
                    icon = Icons.Rounded.SaveAlt,
                    title = "기기에 파일 저장하러 가기",
                    descriptionList = listOf(
                        "음악 앱과 파일 관리자에서 바로 볼 수 있습니다",
                        "다른 앱에서도 저장한 음원을 쓸 수 있습니다",
                        "저장할 때 알람음, 알림음, 벨소리 중 쓸 용도를 고를 수 있습니다",
                    ),
                    onClick = onClickGoToSave,
                )
            }

            StepGroup(title = "2단계: 저장한 음원으로 설정") {
                SettingActionGuideCardView(
                    icon = Icons.Rounded.AccessAlarm,
                    title = "알람음으로 설정하러 가기",
                    descriptionList = listOf(
                        "원하는 알람을 고르고 알람음 설정으로 이동해주세요",
                        "알람음 목록에서 기기에 저장한 JellyTube 음원을 선택해주세요",
                        "짧은 음원은 다시 울림을 계속 반복으로 설정해주세요",
                    ),
                    onClick = onClickGoToAlarm,
                )

                SettingActionGuideCardView(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "알림음 및 벨소리 설정하러 가기",
                    descriptionList = listOf(
                        "소리 설정에서 전화 벨소리와 기본 알림음을 바꿀 수 있습니다",
                        "목록에서 기기에 저장한 JellyTube 음원을 선택해주세요",
                    ),
                    onClick = onClickGoToSoundSetting,
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StepGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = JellyTubeTheme.colors.contentMuted,
        )
        content()
    }
}

@Preview
@Composable
private fun StepGroupPreview() {
    JellyTubeTheme {
        StepGroup(title = "1단계: 기기에 저장") {
            SettingActionGuideCardView(
                icon = Icons.Rounded.SaveAlt,
                title = "기기에 파일 저장하러 가기",
                descriptionList = listOf("음악 앱과 파일 관리자에서 바로 볼 수 있습니다"),
                onClick = {},
            )
        }
    }
}

@Preview
@Composable
private fun SettingDeviceSaveScreenPreview() {
    JellyTubeTheme {
        SettingDeviceSaveScreen(
            navigateToBack = {},
            onClickGoToSave = {},
            onClickGoToAlarm = {},
            onClickGoToSoundSetting = {},
        )
    }
}
