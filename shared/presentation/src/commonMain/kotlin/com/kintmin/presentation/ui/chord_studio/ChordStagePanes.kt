package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.TitledRow
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import com.kintmin.presentation.ui.chord_studio.arrange.SongPlaybackView
import com.kintmin.presentation.ui.chord_studio.arrange.songPartItems
import com.kintmin.presentation.ui.chord_studio.link.LinkedChordsView
import com.kintmin.presentation.ui.chord_studio.link.nextChordItems
import com.kintmin.presentation.ui.chord_studio.option.ArrangeOptionsView
import com.kintmin.presentation.ui.chord_studio.option.ChordOptionsView
import com.kintmin.presentation.ui.chord_studio.option.FeelingOptions
import com.kintmin.presentation.ui.chord_studio.option.LinkOptionsView
import com.kintmin.presentation.ui.chord_studio.option.TuneOptionsView
import com.kintmin.presentation.ui.chord_studio.option.VaryOptionsView
import com.kintmin.presentation.ui.chord_studio.sample.DirectChordRow
import com.kintmin.presentation.ui.chord_studio.sample.chordSampleItems
import com.kintmin.presentation.ui.chord_studio.sample.songThemeItems
import com.kintmin.presentation.ui.chord_studio.tune.TuneEditorView
import com.kintmin.presentation.ui.chord_studio.tune.tuneItems
import com.kintmin.presentation.ui.chord_studio.vary.AccompanimentThumbnail
import com.kintmin.presentation.ui.chord_studio.vary.ChosenTechniquesView
import com.kintmin.presentation.ui.chord_studio.vary.techniqueItems
import kotlin.time.Duration

/** 단계마다 고르는 줄과 목록을 채운다. */
@Composable
internal fun ChordStagePanes(
    data: ChordStudioUiState,
    songPosition: State<Duration>,
    isSideBySide: Boolean,
    topBar: @Composable () -> Unit,
    sideActions: @Composable () -> Unit,
    bottomPadding: Dp,
    sendIntent: (ChordStudioIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val varied = data.varied
    val tune = data.tune
    val sung = data.sung
    val isDirect = data.choosingWay == ChoosingWay.DIRECT
    // 가로에서는 고르는 자리와 목록이 따로 스크롤되므로, 새로 고르면 목록을 맨 위로 되돌려야 한다.
    if (data.stage == Stage.CHOOSING || varied == null) {
        val soFar = data.soFar
        ChordPanes(
            modifier = modifier,
            isSideBySide = isSideBySide,
            topBar = topBar,
            pinned = { if (data.startingPoint == StartingPoint.CHORD && isDirect) DirectChordRow(data = data, sendIntent = sendIntent) },
            options = { ChordOptionsView(modifier = it, data = data, sendIntent = sendIntent) },
            listState = key(listOf(data.startingPoint, data.choosingWay, data.feeling).takeIf { isSideBySide }) {
                rememberLazyListState()
            },
            bottomPadding = bottomPadding,
        ) {
            if (data.startingPoint == StartingPoint.THEME) {
                songThemeItems(data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
            } else if (soFar == null) {
                chordSampleItems(data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
            } else {
                nextChordItems(progression = soFar, data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
            }
        }
    } else if (data.stage == Stage.LINKING) {
        val progression = varied.progression
        // 가로에서는 목록이 제 단을 따로 가져, 접으면 그 자리가 통째로 빈다.
        val isListShown = isSideBySide || !data.isSongOptionsFolded
        ChordPanes(
            modifier = modifier,
            isSideBySide = isSideBySide,
            topBar = topBar,
            sideActions = sideActions,
            pinned = { LinkedChordsView(varied = varied, data = data, sendIntent = sendIntent) },
            // 맨 뒤에 이을 것은 종류를 고르러 내려가 있어도 바로 이을 수 있어야 한다.
            pinnedBelow = { if (isDirect && data.selectedLink == null && isListShown) DirectChordRow(data = data, sendIntent = sendIntent) },
            options = { LinkOptionsView(modifier = it, progression = progression, data = data, sendIntent = sendIntent) },
            // 고른 화음을 고치거나 직접 고르는 동안에는 보던 곳을 지킨다.
            listState = key(
                data.selectedLink ?: progression.takeUnless { isDirect },
                listOf(data.choosingWay, data.feeling).takeIf { isSideBySide },
            ) {
                rememberLazyListState()
            },
            bottomPadding = bottomPadding,
        ) {
            if (isListShown) {
                nextChordItems(progression = progression, data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
            }
        }
    } else if (data.stage == Stage.VARYING) {
        ChordPanes(
            modifier = modifier,
            isSideBySide = isSideBySide,
            topBar = topBar,
            sideActions = sideActions,
            pinned = { LinkedChordsView(varied = varied, data = data, sendIntent = sendIntent) },
            pinnedBelow = {
                val accompaniment = @Composable { modifier: Modifier ->
                    Box(modifier = modifier) {
                        TitledRow(title = "반주") {
                            AccompanimentThumbnail(
                                modifier = Modifier.weight(1f).padding(start = 12.dp, end = screenHorizontalMargin),
                                varied = varied,
                                placement = data.placement,
                                soundingLink = data.soundingLink,
                            )
                        }
                    }
                }
                val chosen = @Composable { modifier: Modifier ->
                    Box(modifier = modifier) {
                        ChosenTechniquesView(
                            techniques = data.variation.techniques,
                            onClick = { sendIntent(ChordStudioIntent.OnClickShowTechnique(it)) },
                        )
                    }
                }
                if (isSideBySide) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        accompaniment(Modifier.weight(1f))
                        chosen(Modifier.weight(1f))
                    }
                } else {
                    accompaniment(Modifier)
                    chosen(Modifier)
                }
            },
            options = { VaryOptionsView(modifier = it, data = data, sendIntent = sendIntent) },
            listState = key(listOf(data.style, data.techniqueGroup).takeIf { isSideBySide }) { rememberLazyListState() },
            bottomPadding = bottomPadding,
        ) {
            techniqueItems(varied = varied, data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
        }
    } else if (data.stage == Stage.ARRANGING) {
        ChordPanes(
            modifier = modifier,
            isSideBySide = isSideBySide,
            topBar = topBar,
            sideActions = sideActions,
            pinned = {
                SongPlaybackView(
                    isPlaying = data.isSongPlaying,
                    position = songPosition,
                    length = data.songLength,
                    onClickPlayPause = { sendIntent(ChordStudioIntent.OnClickSongPlayPause) },
                    onSeek = { sendIntent(ChordStudioIntent.OnSeekSong(it)) },
                    onSeekFinished = { sendIntent(ChordStudioIntent.OnFinishSeekSong) },
                )
            },
            options = { ArrangeOptionsView(modifier = it, data = data, sendIntent = sendIntent) },
            listState = key(data.songForm.takeIf { isSideBySide }) { rememberLazyListState() },
            bottomPadding = bottomPadding,
        ) {
            songPartItems(data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
        }
    } else if (data.stage == Stage.CHOOSING_TUNE || tune == null || sung == null) {
        ChordPanes(
            modifier = modifier,
            isSideBySide = isSideBySide,
            topBar = topBar,
            sideActions = sideActions,
            pinned = { LinkedChordsView(varied = varied, data = data, sendIntent = sendIntent) },
            options = {
                Column(modifier = it) {
                    FeelingOptions(
                        selected = data.feeling,
                        onSelect = { feeling -> sendIntent(ChordStudioIntent.OnSelectFeeling(feeling)) },
                    )
                }
            },
            listState = key(data.feeling.takeIf { isSideBySide }) { rememberLazyListState() },
            bottomPadding = bottomPadding,
        ) {
            tuneItems(varied = varied, data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
        }
    } else {
        val editor = @Composable { TuneEditorView(varied = varied, sung = sung, data = data, sendIntent = sendIntent) }
        ChordPanes(
            modifier = modifier,
            isSideBySide = isSideBySide,
            topBar = topBar,
            // 가로에서는 높이가 모자라 함께 스크롤되게 둔다.
            pinned = { if (!isSideBySide) editor() },
            // 마디를 고른 동안에는 그 마디에 하는 일만 보인다. 함께 두면 무엇이 그 마디만 바꾸는지 알 수 없다.
            options = {
                if (data.selectedBar == null) {
                    TuneOptionsView(modifier = it, tune = tune, barCount = sung.skeleton.size, sendIntent = sendIntent)
                }
            },
            listState = rememberLazyListState(),
            bottomPadding = bottomPadding,
        ) {
            if (isSideBySide) {
                item {
                    Row {
                        Box(modifier = Modifier.weight(1f)) { editor() }
                        sideActions()
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun ChordStagePanesPreview() {
    JellyTubeTheme {
        ChordStagePanes(
            data = ChordStudioUiState(stage = Stage.LINKING, progression = ChordProgression(ChordKind.MAJOR)),
            songPosition = remember { mutableStateOf(Duration.ZERO) },
            isSideBySide = false,
            topBar = {},
            sideActions = {},
            bottomPadding = 0.dp,
            sendIntent = {},
        )
    }
}
