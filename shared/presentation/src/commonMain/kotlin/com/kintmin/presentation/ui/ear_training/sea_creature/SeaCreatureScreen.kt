package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.animation.core.EaseIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.screen.windowSize
import com.kintmin.presentation.ui.ear_training.common.SeaEdge
import com.kintmin.presentation.ui.ear_training.common.fadeInto
import com.kintmin.presentation.ui.ear_training.common.shadeTop
import org.koin.compose.viewmodel.koinViewModel

/** 세로에서 바다가 차지하는 창 높이의 몫. 더 크면 자란 길이가 첫 화면에서 밀려난다. */
private const val SEA_HEIGHT_RATIO = .56f

@Composable
fun SeaCreatureScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<SeaCreatureViewModel>()
    val data by viewModel.uiState.collectAsState()
    SeaCreatureScreen(navigateToBack = navigateToBack, data = data)
}

@Composable
fun SeaCreatureScreen(navigateToBack: () -> Unit, data: SeaCreatureUiState) {
    var openedCreature by rememberSaveable { mutableStateOf<SeaCreature?>(null) }
    val isSideBySide = isLandscapeWindow()
    val background = MaterialTheme.colorScheme.background
    val scrim = JellyTubeTheme.colors.overlayScrim
    val scrollState = rememberScrollState()
    val seaHeight = with(LocalDensity.current) { (windowSize().height * SEA_HEIGHT_RATIO).toDp() }
    val collection = @Composable { modifier: Modifier, bottomPadding: PaddingValues ->
        SeaCreatureCollectionView(
            modifier = modifier,
            growth = data.growth,
            contentPadding = bottomPadding,
            onClickCreature = { openedCreature = it },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) SeaTopAppBar(scrollState = scrollState, onClickBack = navigateToBack) },
    ) { innerPadding ->
        val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
        if (isSideBySide) {
            val topBarHeight = innerPadding.calculateTopPadding() + JellyTubeTopAppBarDefaults.height
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    SeaCreatureTank(
                        modifier = Modifier.fillMaxSize().shadeTop(scrim, topBarHeight).fadeInto(background, SeaEdge.END),
                        growth = data.growth,
                        contentPadding = PaddingValues(start = 24.dp, top = topBarHeight / 2, end = 48.dp),
                    )
                    DetailTopAppBar(
                        title = SCREEN_TITLE,
                        onClickBack = navigateToBack,
                        colors = JellyTubeTopAppBarDefaults.colors(containerColor = Color.Transparent),
                    )
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(scrollState)) {
                    CurrentCreatureView(
                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding() + 16.dp),
                        growth = data.growth,
                    )
                    collection(Modifier.fadeInto(background, SeaEdge.START), bottomPadding)
                }
            }
        } else {
            val topBarHeight = innerPadding.calculateTopPadding()
            Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                SeaCreatureTank(
                    modifier = Modifier.fillMaxWidth().height(seaHeight).shadeTop(scrim, topBarHeight).fadeInto(background, SeaEdge.BOTTOM),
                    growth = data.growth,
                    contentPadding = PaddingValues(start = 12.dp, top = topBarHeight, end = 12.dp, bottom = seaHeight * .16f),
                )
                CurrentCreatureView(growth = data.growth)
                collection(Modifier, bottomPadding)
            }
        }
    }
    openedCreature?.let { SeaCreatureDetailSheet(creature = it, onDismissRequest = { openedCreature = null }) }
}

private const val SCREEN_TITLE = "바다 생물"

/** 맨 위에서는 바다가 비치고, 내릴수록 바탕이 차오른다. */
@Composable
private fun SeaTopAppBar(scrollState: ScrollState, onClickBack: () -> Unit) {
    val progress = with(LocalDensity.current) { EaseIn.transform((scrollState.value / 280.dp.toPx()).coerceAtMost(1f)) }
    DetailTopAppBar(
        title = SCREEN_TITLE,
        onClickBack = onClickBack,
        colors = JellyTubeTopAppBarDefaults.colors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = progress)),
    )
}

@Composable
private fun CurrentCreatureView(growth: SeaCreatureGrowth, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = screenHorizontalMargin),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SeaCreatureStatus(growth = growth)
        SeaCreatureStoryView(creature = growth.creature)
    }
}

@Preview
@Composable
private fun SeaCreatureScreenPreview() {
    JellyTubeTheme { SeaCreatureScreen(navigateToBack = {}, data = SeaCreatureUiState(SeaCreatureGrowth(lengthMillimeters = 420))) }
}

@Preview
@Composable
private fun SeaTopAppBarPreview() {
    JellyTubeTheme { SeaTopAppBar(scrollState = rememberScrollState(), onClickBack = {}) }
}

@Preview
@Composable
private fun CurrentCreatureViewPreview() {
    JellyTubeTheme { CurrentCreatureView(growth = SeaCreatureGrowth(lengthMillimeters = 420)) }
}
