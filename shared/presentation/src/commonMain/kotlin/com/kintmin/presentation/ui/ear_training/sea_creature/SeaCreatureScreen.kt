package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.component.sea_creature.SeaCreatureStatus
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import org.koin.compose.viewmodel.koinViewModel

internal const val TANK_RATIO = 1.7f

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
    val topBar = @Composable { DetailTopAppBar(title = "바다 생물", onClickBack = navigateToBack) }
    val creature = @Composable { CurrentCreatureView(growth = data.growth) }
    val collection = @Composable { SeaCreatureCollectionView(growth = data.growth, onClickCreature = { openedCreature = it }) }

    Scaffold(modifier = Modifier.fillMaxSize(), topBar = { if (!isSideBySide) topBar() }) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
        if (isSideBySide) {
            Row(modifier = contentModifier) {
                Column(modifier = Modifier.width(SideColumnWidth).fillMaxHeight()) {
                    topBar()
                    ScrollingPane { creature() }
                }
                ScrollingPane { collection() }
            }
        } else {
            ScrollingPane(modifier = contentModifier) {
                creature()
                collection()
            }
        }
    }
    openedCreature?.let { SeaCreatureDetailSheet(creature = it, onDismissRequest = { openedCreature = null }) }
}

@Composable
private fun ScrollingPane(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = screenHorizontalMargin)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp),
    ) { content() }
}

@Composable
private fun CurrentCreatureView(growth: SeaCreatureGrowth) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SeaCreatureTank(modifier = Modifier.fillMaxWidth().aspectRatio(TANK_RATIO).clip(MaterialTheme.shapes.large), growth = growth)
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
private fun CurrentCreatureViewPreview() {
    JellyTubeTheme { CurrentCreatureView(growth = SeaCreatureGrowth(lengthMillimeters = 420)) }
}
