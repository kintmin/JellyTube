package com.kintmin.presentation.ui.ear_training.arcade

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.presentation.component.core.card.StartCard
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import org.koin.compose.viewmodel.koinViewModel

private val CARD_GAP = 12.dp
private val CARD_MIN_WIDTH = 150.dp
private val CARD_MIN_HEIGHT = 88.dp

@Composable
fun ArcadeScreen(navigateToBack: () -> Unit, navigateToRun: (ArcadeGame?) -> Unit) {
    val viewModel = koinViewModel<ArcadeViewModel>()
    val data by viewModel.uiState.collectAsState()
    ArcadeScreen(navigateToBack = navigateToBack, navigateToRun = navigateToRun, data = data)
}

@Composable
fun ArcadeScreen(navigateToBack: () -> Unit, navigateToRun: (ArcadeGame?) -> Unit, data: ArcadeUiState) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "아케이드", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = screenHorizontalMargin)
                .padding(top = 8.dp, bottom = 24.dp),
        ) {
            StartCard(
                title = "섞어서 한 판",
                description = "일곱 가지 소리가 번갈아 나옵니다. 맞힐 때마다 1m씩 내려가고, 세 번 틀리면 끝납니다.",
                startText = "시작",
                note = data.bests?.get(null)?.let(::arcadeBestText),
                onClickStart = { navigateToRun(null) },
            )
            Text(
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp).semantics { heading() },
                text = "하나만 골라서",
                style = MaterialTheme.typography.titleSmall,
            )
            GameGrid(bests = data.bests, onClickGame = navigateToRun)
        }
    }
}

@Composable
private fun GameGrid(bests: Map<ArcadeGame?, Int>?, onClickGame: (ArcadeGame) -> Unit) {
    BoxWithConstraints {
        val minWidth = CARD_MIN_WIDTH * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val columns = ((maxWidth + CARD_GAP) / (minWidth + CARD_GAP)).toInt().coerceIn(1, ArcadeGame.entries.size)
        Column(verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            ArcadeGame.entries.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(CARD_GAP),
                ) {
                    row.forEach { game ->
                        GameCard(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            title = game.title,
                            // 아직 읽지 못했으면 줄만 비워 둔다.
                            note = if (bests == null) "" else bests[game]?.let(::arcadeBestText) ?: "기록 없음",
                            hasRecord = bests?.get(game) != null,
                            onClick = { onClickGame(game) },
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun GameCard(title: String, note: String, hasRecord: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().heightIn(min = CARD_MIN_HEIGHT).padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(lineBreak = LineBreak.Heading))
            Text(
                text = note,
                style = MaterialTheme.typography.labelLarge,
                color = if (hasRecord) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.contentMuted,
            )
        }
    }
}

@Preview
@Composable
private fun ArcadeScreenPreview() {
    JellyTubeTheme {
        ArcadeScreen(
            navigateToBack = {},
            navigateToRun = {},
            data = ArcadeUiState(bests = mapOf(null to 12, ArcadeGame.CHORD_KIND to 18, ArcadeGame.INTERVAL to 7)),
        )
    }
}

@Preview
@Composable
private fun GameGridPreview() {
    JellyTubeTheme { GameGrid(bests = mapOf(ArcadeGame.PITCH to 5), onClickGame = {}) }
}

@Preview
@Composable
private fun GameCardPreview() {
    JellyTubeTheme { GameCard(title = "어떤 기분일까", note = "최고 18m", hasRecord = true, onClick = {}) }
}
