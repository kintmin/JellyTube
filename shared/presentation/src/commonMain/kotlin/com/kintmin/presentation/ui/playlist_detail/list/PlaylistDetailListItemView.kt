package com.kintmin.presentation.ui.playlist_detail.list

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.animation.NowPlayingBars
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.artworkAccentFallback
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.theme.destructiveContent
import com.kintmin.presentation.theme.overlayContent
import com.kintmin.presentation.theme.overlayScrimStrong
import com.kintmin.presentation.component.artwork.AudioArtwork
import com.kintmin.presentation.component.JellyTubeDropdownMenu
import com.kintmin.presentation.component.artwork.rememberArtworkAccentColor
import com.kintmin.presentation.ui.playlist_detail.dialog.RemoveAudioMediaFromPlaylistDialog

@Composable
fun PlaylistDetailListItemView(
    modifier: Modifier,
    data: PlaylistDetailListItemUiState,
    canRemoveTrack: Boolean,
    isSecretPlaylist: Boolean,
    isNowPlaying: Boolean,
    isPlaying: Boolean,
    isDragging: Boolean,
    sendIntent: (PlaylistDetailListIntent) -> Unit,
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    var isShowRemoveDialog by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    // pointerInput 은 키만 비교하고 람다는 비교하지 않아, 아래 탭 처리가 첫 구성 시점의 값에
    // 묶인다.
    val isDraggingNow by rememberUpdatedState(isDragging)

    Card(
        modifier,
        shape = RectangleShape,
    ) {
        RemoveAudioMediaFromPlaylistDialog(
            showDialog = isShowRemoveDialog,
            onDismiss = { isShowRemoveDialog = false },
            mediaName = data.mediaName,
            isSecretPlaylist = isSecretPlaylist,
            removeFromPlaylist = {
                sendIntent(PlaylistDetailListIntent.OnClickRemoveFromPlaylist(data))
            },
            deleteAudioMedia = {
                sendIntent(PlaylistDetailListIntent.OnClickDeleteAudioMedia(data))
            },
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .indication(interactionSource = interactionSource, indication = LocalIndication.current)
                .pointerInput(data.id) {
                    detectTapGestures(
                        onPress = { offset ->
                            val press = PressInteraction.Press(offset)
                            interactionSource.emit(press)
                            val released = tryAwaitRelease()
                            val endInteraction = if (released) {
                                PressInteraction.Release(press)
                            } else {
                                PressInteraction.Cancel(press)
                            }
                            interactionSource.emit(endInteraction)
                        },
                        // 롱프레스는 호출부의 끌어서 순서 변경이 받는다. 여기서 받으면 그쪽이 굶는다.
                        //
                        // 들린 뒤 **움직이지 않고** 떼면 여기로 온다 — onLongPress 가 없어 탭
                        // 감지가 끝나지 않고, 끌기가 좌표를 소비하기 전이라 취소도 되지 않는다.
                        onTap = {
                            if (!isDraggingNow) {
                                sendIntent(PlaylistDetailListIntent.OnClickAudioItem(data))
                            }
                        },
                    )
                },
        ) {
            Row {
                AudioArtwork(
                    imageFileFullPath = data.imageFileFullPath,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .padding(8.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surface),
                    placeholderIconSize = 16.dp,
                ) {

                    if (data.isAudioUnavailable && !isNowPlaying) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(overlayScrimStrong),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LinkOff,
                                contentDescription = "원본 연결 끊김",
                                tint = overlayContent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (isNowPlaying) {
                        // 기둥 색이 바로 이 그림에서 나온 색이라, 색을 끌어올린 기준과 같은 scrim 을
                        // 깔아야 임의의 앨범아트 위에서도 대비가 지켜진다.
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(overlayScrimStrong),
                        )
                        // 기둥은 Canvas 라 스크린리더에 아무것도 남기지 않는다.
                        NowPlayingBars(
                            modifier = Modifier
                                .matchParentSize()
                                .semantics {
                                    contentDescription = if (isPlaying) "재생 중" else "일시정지"
                                },
                            isPlaying = isPlaying,
                            color = rememberArtworkAccentColor(data.imageFileFullPath)
                                ?: artworkAccentFallback,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .align(Alignment.CenterVertically)
                ) {
                    Text(
                        text = data.mediaName,
                        fontSize = 14.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = data.subTitle,
                        fontSize = 10.sp,
                        lineHeight = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier.align(Alignment.CenterVertically),
                ) {
                    IconButton(onClick = { isMenuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "더보기",
                            tint = contentMuted,
                        )
                    }

                    JellyTubeDropdownMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("세부 정보") },
                            onClick = {
                                isMenuExpanded = false
                                sendIntent(PlaylistDetailListIntent.OnClickShowDetailAudioMedia(data))
                            },
                        )
                        DropdownMenuItem(
                            // 헤더의 "편집" 은 플레이리스트를 고친다. 이쪽은 곡이다.
                            text = { Text("음원 정보 수정") },
                            onClick = {
                                isMenuExpanded = false
                                sendIntent(PlaylistDetailListIntent.OnClickEditAudioMedia(data))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("플레이리스트 편집") },
                            onClick = {
                                isMenuExpanded = false
                                sendIntent(PlaylistDetailListIntent.OnClickEditPlaylist(data))
                            },
                        )
                        if (canRemoveTrack) {
                            DropdownMenuItem(
                                text = { Text("플레이리스트에서 빼기") },
                                colors = MenuDefaults.itemColors(textColor = destructiveContent),
                                onClick = {
                                    isMenuExpanded = false
                                    isShowRemoveDialog = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun PlaylistDetailListItemPreview() {
    JellyTubeTheme {
        PlaylistDetailListItemView(
            data = PlaylistDetailListItemUiState.getMock(),
            modifier = Modifier.height(80.dp),
            canRemoveTrack = true,
            isSecretPlaylist = false,
            isNowPlaying = false,
            isPlaying = false,
            isDragging = false,
            sendIntent = {},
        )
    }
}

@Preview
@Composable
fun PlaylistDetailListItemNowPlayingPreview() {
    JellyTubeTheme {
        PlaylistDetailListItemView(
            data = PlaylistDetailListItemUiState.getMock(),
            modifier = Modifier.height(80.dp),
            canRemoveTrack = true,
            isSecretPlaylist = false,
            isNowPlaying = true,
            isPlaying = true,
            isDragging = false,
            sendIntent = {},
        )
    }
}
