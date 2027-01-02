package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.animation.core.EaseIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.component.sea_creature.drawing.approach
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.screen.windowSize
import com.kintmin.presentation.ui.ear_training.common.shadeTop
import org.koin.compose.viewmodel.koinViewModel

/** 세로에서 바다가 차지하는 창 높이의 몫. 더 크면 자란 길이가 첫 화면에서 밀려난다. */
private const val SEA_HEIGHT_RATIO = .56f

/** 창이 작아도 상단바 아래로 남기는 바다. 상단바가 바다보다 커지면 생물을 그리다 앱이 멈춘다. */
private val MIN_SEA_HEIGHT = 160.dp

@Composable
fun SeaCreatureScreen(navigateToBack: () -> Unit, isSharing: Boolean) {
    val viewModel = koinViewModel<SeaCreatureViewModel>()
    val data by viewModel.uiState.collectAsState()
    SeaCreatureScreen(navigateToBack = navigateToBack, data = data, isSharingAtFirst = isSharing)
}

@Composable
fun SeaCreatureScreen(navigateToBack: () -> Unit, data: SeaCreatureUiState, isSharingAtFirst: Boolean = false) {
    var openedCreature by rememberSaveable { mutableStateOf<SeaCreature?>(null) }
    var openedAchievement by rememberSaveable { mutableStateOf<Achievement?>(null) }
    var isSharing by rememberSaveable { mutableStateOf(isSharingAtFirst) }
    val isSideBySide = isLandscapeWindow()
    val scrim = JellyTubeTheme.colors.overlayScrim
    val scrollState = rememberScrollState()
    val (windowWidth, windowHeight) = with(LocalDensity.current) { windowSize().run { width.toDp() to height.toDp() } }
    val shelf = @Composable { AchievementShelfView(achievements = data.achievements, onClickAchievement = { openedAchievement = it }) }
    val shareAction = @Composable { ShareIconButton(enabled = data.achievements != null, onClick = { isSharing = true }) }
    val collection = @Composable { bottomPadding: PaddingValues ->
        SeaCreatureCollectionView(
            growth = data.growth,
            contentPadding = bottomPadding,
            hasWater = !isSideBySide,
            onClickCreature = { openedCreature = it },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) SeaTopAppBar(scrollState = scrollState, onClickBack = navigateToBack, action = shareAction) },
    ) { innerPadding ->
        val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
        if (isSideBySide) {
            val topBarHeight = innerPadding.calculateTopPadding() + JellyTubeTopAppBarDefaults.height
            Box(modifier = Modifier.fillMaxSize()) {
                SeaCreatureTank(
                    modifier = Modifier.fillMaxSize().shadeTop(scrim, topBarHeight),
                    growth = data.growth,
                    contentPadding = PaddingValues(start = 24.dp, top = topBarHeight / 2, end = windowWidth / 2 + 8.dp),
                    isTouchable = true,
                )
                DetailTopAppBar(
                    modifier = Modifier.width(windowWidth / 2),
                    title = SCREEN_TITLE,
                    onClickBack = navigateToBack,
                    actions = { shareAction() },
                    colors = JellyTubeTopAppBarDefaults.colors(containerColor = Color.Transparent),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .width(windowWidth / 2)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(0f to Color.Transparent, .1f to JellyTubeTheme.colors.overlayScrimSoft))
                        .padding(
                            top = innerPadding.calculateTopPadding(),
                            end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                        )
                        .verticalScroll(scrollState),
                ) {
                    CurrentCreatureView(modifier = Modifier.padding(top = 16.dp), growth = data.growth)
                    shelf()
                    collection(bottomPadding)
                }
            }
        } else {
            val topBarHeight = innerPadding.calculateTopPadding()
            val seaHeight = maxOf(windowHeight * SEA_HEIGHT_RATIO, topBarHeight + MIN_SEA_HEIGHT)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                Column(modifier = Modifier.background(data.growth.creature.sea.approach)) {
                    SeaCreatureTank(
                        modifier = Modifier.fillMaxWidth().height(seaHeight).shadeTop(scrim, topBarHeight),
                        growth = data.growth,
                        contentPadding = PaddingValues(start = 12.dp, top = topBarHeight, end = 12.dp, bottom = 24.dp),
                        hasWater = false,
                        isTouchable = true,
                    )
                    CurrentCreatureView(growth = data.growth)
                    shelf()
                }
                collection(bottomPadding)
            }
        }
    }
    openedCreature?.let { SeaCreatureDetailSheet(creature = it, onDismissRequest = { openedCreature = null }) }
    val achievements = data.achievements
    val achievement = openedAchievement
    if (achievements != null && achievement != null) {
        AchievementDetailSheet(achievement = achievement, achievements = achievements, onDismissRequest = { openedAchievement = null })
    }
    if (achievements != null && isSharing) {
        SeaCreatureShareSheet(growth = data.growth, achievements = achievements, onDismissRequest = { isSharing = false })
    }
}

private const val SCREEN_TITLE = "바다 생물"

/** 맨 위에서는 바다가 비치고, 내릴수록 바탕이 차오른다. */
@Composable
private fun SeaTopAppBar(scrollState: ScrollState, onClickBack: () -> Unit, action: @Composable () -> Unit) {
    val progress = with(LocalDensity.current) { EaseIn.transform((scrollState.value / 280.dp.toPx()).coerceAtMost(1f)) }
    DetailTopAppBar(
        title = SCREEN_TITLE,
        onClickBack = onClickBack,
        actions = { action() },
        colors = JellyTubeTopAppBarDefaults.colors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = progress)),
    )
}

@Composable
private fun ShareIconButton(enabled: Boolean, onClick: () -> Unit) {
    IconButton(enabled = enabled, onClick = onClick) { Icon(imageVector = Icons.Rounded.Share, contentDescription = "공유하기") }
}

/** 물 위에 얹는 글이라 포인트 색도 흰색으로 둔다. 물빛이 포인트 색과 비슷해 글자가 묻힌다. */
@Composable
private fun CurrentCreatureView(growth: SeaCreatureGrowth, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SeaCreatureStatus(growth = growth, accentColor = JellyTubeTheme.colors.overlayContent)
        SeaCreatureStoryView(creature = growth.creature, accentColor = JellyTubeTheme.colors.overlayContentSecondary)
    }
}

@Preview
@Composable
private fun SeaCreatureScreenPreview() {
    JellyTubeTheme {
        SeaCreatureScreen(navigateToBack = {}, data = SeaCreatureUiState(SeaCreatureGrowth(lengthMillimeters = 420), previewAchievements))
    }
}

@Preview
@Composable
private fun SeaTopAppBarPreview() {
    JellyTubeTheme {
        SeaTopAppBar(scrollState = rememberScrollState(), onClickBack = {}, action = { ShareIconButton(enabled = true, onClick = {}) })
    }
}

@Preview
@Composable
private fun ShareIconButtonPreview() {
    JellyTubeTheme { ShareIconButton(enabled = true, onClick = {}) }
}

@Preview
@Composable
private fun CurrentCreatureViewPreview() {
    JellyTubeTheme { CurrentCreatureView(growth = SeaCreatureGrowth(lengthMillimeters = 420)) }
}
