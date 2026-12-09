package com.kintmin.presentation.ui.playlist_detail.header

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.domain.playlist.PlaylistTextLimit
import com.kintmin.presentation.theme.JellyTubeButtonColors
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.theme.overlayScrim
import com.kintmin.presentation.ui.common.AudioArtwork
import com.kintmin.presentation.ui.common.FullScreenImageViewer
import com.kintmin.presentation.ui.common.PlaybackToggleButton

@Composable
fun PlaylistDetailHeaderView(
    innerPaddingValues: PaddingValues,
    headerData: PlaylistDetailHeaderUiState,
    isBasePlaylist: Boolean,
    sendIntent: (PlaylistDetailHeaderIntent) -> Unit,
) {
    var isShowFullScreenImageViewer by remember { mutableStateOf(false) }

    FullScreenImageViewer(
        imageFileFullPath = if (isShowFullScreenImageViewer) headerData.imageFileFullPath else null,
        onDismiss = { isShowFullScreenImageViewer = false },
    )

    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(top = innerPaddingValues.calculateTopPadding())
                .padding(16.dp)
        ) {
            AudioArtwork(
                imageFileFullPath = headerData.imageFileFullPath,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .padding(bottom = 16.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(enabled = headerData.imageFileFullPath != null) { isShowFullScreenImageViewer = true },
                placeholderIconSize = 36.dp,
                overlay = {
                    if (headerData.hasTracks) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .clip(CircleShape)
                                .background(overlayScrim)
                                .clickable(role = Role.Button) {
                                    sendIntent(PlaylistDetailHeaderIntent.OnClickListeningMode)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                modifier = Modifier.size(18.dp),
                                imageVector = Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                tint = overlayContent,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "감상모드",
                                style = MaterialTheme.typography.labelLarge,
                                color = overlayContent,
                            )
                        }
                    }
                },
            )

            Column {
                Row(
                    modifier = Modifier
                        .wrapContentHeight()
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 제목이 weight 를 가져야 한다. 없으면 Row 가 weight 없는 이 Column 을 maxWidth
                    // 전부로 먼저 재서 긴 제목이 폭을 다 먹고, 아래 토글 둘이 폭 0 으로 사라진다.
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .wrapContentHeight(),
                    ) {
                        Text(
                            modifier = Modifier.padding(bottom = 4.dp),
                            text = headerData.name,
                            fontSize = 20.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = headerData.playlistSubtitle,
                            fontSize = 12.sp,
                            lineHeight = 10.sp,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    PlaybackToggleButton(
                        imageVector = Icons.Rounded.Shuffle,
                        label = "셔플",
                        isOn = headerData.isShuffling,
                        onClick = {
                            sendIntent(PlaylistDetailHeaderIntent.OnClickShuffle)
                        },
                    )
                    PlaybackToggleButton(
                        imageVector = Icons.Rounded.Repeat,
                        label = "반복",
                        isOn = headerData.isRepeating,
                        onClick = {
                            sendIntent(PlaylistDetailHeaderIntent.OnClickRepeat)
                        },
                    )
                }
                if (headerData.description.isNotEmpty()) {
                    Text(
                        modifier = Modifier.padding(bottom = 16.dp),
                        text = headerData.description,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            // 높이를 고정하면 글꼴 배율을 키웠을 때 글자 상하가 깎인다.
            Row(
                modifier = Modifier.heightIn(min = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isBasePlaylist) {
                    OutlinedButton(
                        onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickAdd) },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        colors = JellyTubeButtonColors.secondary(),
                    ) {
                        Icon(
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                        Text(text = "추가")
                    }
                }
                OutlinedButton(
                    onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickEdit) },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    colors = JellyTubeButtonColors.secondary(),
                ) {
                    Icon(
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = "편집")
                }
                Button(
                    onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickPlay) },
                    modifier = Modifier.weight(1f),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(text = "모두 재생")
                }
            }
        }
    }
}

@Preview
@Composable
fun MusicControlsPreview() {
    JellyTubeTheme {
        PlaylistDetailHeaderView(
            innerPaddingValues = PaddingValues(top = 24.dp),
            sendIntent = {},
            isBasePlaylist = false,
            headerData = PlaylistDetailHeaderUiState.getMock()
                .copy(isShuffling = false, isRepeating = false),
        )
    }
}

@Preview
@Composable
fun MusicControlsPlaybackTogglesOnPreview() {
    JellyTubeTheme {
        PlaylistDetailHeaderView(
            innerPaddingValues = PaddingValues(top = 24.dp),
            sendIntent = {},
            isBasePlaylist = false,
            headerData = PlaylistDetailHeaderUiState.getMock()
                .copy(isShuffling = true, isRepeating = true),
        )
    }
}

/** 상한까지 쓴 제목이 세 줄로 다 보이고 토글 둘도 남아야 한다. */
@Preview
@Composable
fun MusicControlsLongNamePreview() {
    JellyTubeTheme {
        PlaylistDetailHeaderView(
            innerPaddingValues = PaddingValues(top = 24.dp),
            sendIntent = {},
            isBasePlaylist = false,
            headerData = PlaylistDetailHeaderUiState.getMock()
                .copy(name = "가".repeat(PlaylistTextLimit.MAX_TITLE_LENGTH)),
        )
    }
}