package com.kintmin.presentation.ui.ear_training.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.presentation.component.core.card.CardGrid
import com.kintmin.presentation.ui.ear_training.common.waterAccentContent
import com.kintmin.presentation.ui.ear_training.common.waterAccentFill
import com.kintmin.presentation.ui.ear_training.common.waterCardFill

private val TILE_MIN_WIDTH = 96.dp
private val TILE_MIN_HEIGHT = 84.dp
private val TILE_PICTURE_SIZE = DpSize(38.dp, 28.5.dp)

/** 섞어서 한 판과 게임 아홉. 누르면 고르기만 하고 시작하지 않는다. */
@Composable
internal fun ArcadeGamesView(
    selected: ArcadeGame?,
    bests: Map<ArcadeGame?, Int>,
    onSelect: (ArcadeGame?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GameTile(
            modifier = Modifier.fillMaxWidth(),
            title = MIX_TITLE,
            best = bests[null],
            isSelected = selected == null,
            onClick = { onSelect(null) },
        ) { MixTileContent(best = bests[null]) }
        CardGrid(items = ArcadeGame.entries, minCardWidth = TILE_MIN_WIDTH) { game, tileModifier ->
            GameTile(
                modifier = tileModifier,
                title = game.title,
                best = bests[game],
                isSelected = selected == game,
                onClick = { onSelect(game) },
            ) { GameTileContent(game = game, best = bests[game]) }
        }
    }
}

@Composable
private fun GameTile(
    title: String,
    best: Int?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.semantics {
            role = Role.RadioButton
            contentDescription = listOfNotNull(title, best?.let(::arcadeBestText)).joinToString()
        },
        selected = isSelected,
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (isSelected) waterAccentFill else waterCardFill,
        contentColor = if (isSelected) waterAccentContent else JellyTubeTheme.colors.overlayContent,
        border = BorderStroke(1.dp, if (isSelected) Color.Transparent else JellyTubeTheme.colors.overlayContentFaint),
        content = content,
    )
}

@Composable
private fun MixTileContent(best: Int?) {
    Row(
        modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = Icons.Rounded.Shuffle, contentDescription = null)
        Text(modifier = Modifier.weight(1f), text = MIX_TITLE, style = MaterialTheme.typography.labelLarge)
        BestDepth(best)
    }
}

@Composable
private fun GameTileContent(game: ArcadeGame, best: Int?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .heightIn(min = TILE_MIN_HEIGHT)
            .padding(start = 10.dp, top = 10.dp, end = 8.dp, bottom = 8.dp)
            .clearAndSetSemantics {},
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row {
            ArcadeGamePicture(modifier = Modifier.size(TILE_PICTURE_SIZE), game = game)
            Spacer(Modifier.weight(1f))
            BestDepth(best)
        }
        Text(modifier = Modifier.padding(top = 4.dp), text = game.title.inTwoLines, style = MaterialTheme.typography.labelLarge)
    }
}

/** 좁은 자리에서 저절로 바뀌는 줄은 낱말 가운데서 끊긴다. */
private val String.inTwoLines: String get() = substringBeforeLast(' ') + "\n" + substringAfterLast(' ')

/** 해 보지 않은 것에는 아무것도 적지 않는다. */
@Composable
private fun BestDepth(best: Int?) {
    if (best != null) Text(text = "${best}m", style = MaterialTheme.typography.labelMedium, maxLines = 1)
}

@Preview
@Composable
private fun ArcadeGamesViewPreview() {
    JellyTubeTheme {
        ArcadeGamesView(selected = ArcadeGame.CADENCE, bests = mapOf(null to 12, ArcadeGame.CHORD_KIND to 18), onSelect = {})
    }
}

@Preview
@Composable
private fun GameTilePreview() {
    JellyTubeTheme {
        GameTile(title = MIX_TITLE, best = 12, isSelected = false, onClick = {}) { MixTileContent(best = 12) }
    }
}

@Preview
@Composable
private fun MixTileContentPreview() {
    JellyTubeTheme { MixTileContent(best = null) }
}

@Preview
@Composable
private fun GameTileContentPreview() {
    JellyTubeTheme { GameTileContent(game = ArcadeGame.INTERVAL, best = 7) }
}

@Preview
@Composable
private fun BestDepthPreview() {
    JellyTubeTheme { BestDepth(best = 7) }
}
