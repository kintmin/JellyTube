package com.kintmin.presentation.ui.audio_media_detail.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.rule.MelodyAudioSource
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.textClipEntry
import com.kintmin.presentation.ui.audio_media_detail.AudioMediaDetailUiState
import kotlinx.coroutines.launch

/**
 * 음원의 제목과 메타 정보. [onClickSource] 는 출처를 열 수 있을 때만 쓰인다. 길게 누르면 그 주소를 복사한다.
 *
 * 출처는 웹 주소일 때만 누를 수 있다. 눌릴 수 없는 출처에 clickable 을 붙이면 눌러도 아무 일이
 * 일어나지 않는 자리가 생긴다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AudioMediaDetailInfoView(
    data: AudioMediaDetailUiState,
    onClickSource: (url: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val toaster = rememberToaster()
    val scope = rememberCoroutineScope()
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            text = data.audioMediaName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        if (data.artist.isNotBlank()) {
            Text(
                modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp),
                text = data.artist,
                style = MaterialTheme.typography.bodyLarge,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MetaField(
                modifier = Modifier.weight(1f),
                label = "재생 시간",
                value = data.playTime,
            )
            // 생성 시각이 "2026년 11월 20일 14시 30분" 이라 길다. 재생 시간은 짧으니 폭을 몰아준다.
            MetaField(
                modifier = Modifier.weight(3f),
                label = "생성 시각",
                value = data.audioMediaCreationTime,
            )
        }

        if (data.audioFileFormat.isNotEmpty()) {
            // 위 Row 와 같은 weight 를 써서 두 줄의 열 축이 어긋나지 않게 한다.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MetaField(
                    modifier = Modifier.weight(1f),
                    label = "음원 형식",
                    value = data.audioFileFormat,
                )
                MetaField(
                    modifier = Modifier.weight(3f),
                    label = "용량",
                    value = data.audioFileSizeText,
                )
            }
        }

        if (data.imageFileFormat.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MetaField(
                    modifier = Modifier.weight(1f),
                    label = "썸네일 형식",
                    value = data.imageFileFormat,
                )
                MetaField(
                    modifier = Modifier.weight(3f),
                    label = "해상도",
                    value = data.imageResolution,
                )
            }
        }

        data.deviceAudioState?.let { state ->
            MetaField(
                modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
                label = "원본",
                value = when (state) {
                    AudioMediaDetailUiState.DeviceAudioState.Linked -> "기기 파일에 연결됨"
                    AudioMediaDetailUiState.DeviceAudioState.Unavailable ->
                        "연결 끊김. 원본을 찾을 수 없습니다. 파일이 든 폴더를 다시 등록하면 이어집니다."
                },
                valueColor = if (state == AudioMediaDetailUiState.DeviceAudioState.Unavailable) {
                    JellyTubeTheme.colors.destructiveContent
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
            )
        }

        if (data.webViewUrl != null) {
            Row(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .combinedClickable(
                        onClick = { onClickSource(data.webViewUrl) },
                        onLongClick = {
                            scope.launch {
                                clipboard.setClipEntry(textClipEntry(data.webViewUrl))
                                toaster.show("출처를 복사했습니다.")
                            }
                        },
                    )
                    .padding(horizontal = screenHorizontalMargin, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 아이콘을 라벨 앞에 두면 "출처" 가 다른 라벨보다 안쪽에서 시작해 축이 어긋난다.
                MetaField(
                    modifier = Modifier.weight(1f),
                    label = "출처",
                    value = data.webViewUrl,
                    valueColor = JellyTubeTheme.colors.accentContent,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = JellyTubeTheme.colors.accentContent,
                )
            }
        } else if (data.source.isNotBlank()) {
            MetaField(
                modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
                label = "출처",
                value = if (MelodyAudioSource.isMelody(data.source)) "멜로디 만들기" else data.source,
            )
        }
    }
}

@Composable
private fun MetaField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onBackground,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = JellyTubeTheme.colors.contentMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
fun AudioMediaDetailInfoViewPreview() {
    JellyTubeTheme {
        AudioMediaDetailInfoView(
            data = AudioMediaDetailUiState.getMock(),
            onClickSource = {},
        )
    }
}

@Preview
@Composable
fun AudioMediaDetailInfoViewDeviceUnavailablePreview() {
    JellyTubeTheme {
        AudioMediaDetailInfoView(
            data = AudioMediaDetailUiState.getMock().copy(
                deviceAudioState = AudioMediaDetailUiState.DeviceAudioState.Unavailable,
                webViewUrl = null,
                source = "fileShare://sha256/a1b2c3",
            ),
            onClickSource = {},
        )
    }
}

@Preview
@Composable
fun AudioMediaDetailInfoViewNotOpenableSourcePreview() {
    JellyTubeTheme {
        AudioMediaDetailInfoView(
            data = AudioMediaDetailUiState.getMock().copy(
                source = "fileShare://a1b2c3d4e5f6",
                webViewUrl = null,
            ),
            onClickSource = {},
        )
    }
}

@Preview
@Composable
fun AudioMediaDetailInfoViewLongSourcePreview() {
    JellyTubeTheme {
        AudioMediaDetailInfoView(
            data = AudioMediaDetailUiState.getMock().copy(
                webViewUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PLabcdefghijklmnop&index=12",
            ),
            onClickSource = {},
        )
    }
}
