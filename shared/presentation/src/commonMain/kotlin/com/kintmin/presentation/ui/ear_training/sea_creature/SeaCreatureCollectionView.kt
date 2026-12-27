package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.core.card.CardGrid
import com.kintmin.presentation.component.sea_creature.SeaCreatureImage
import com.kintmin.presentation.component.sea_creature.SeaCreatureShadow
import com.kintmin.presentation.component.sea_creature.drawing.descent
import com.kintmin.presentation.component.sea_creature.drawing.waterSurface
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.extension.text

private val CREATURE_MIN_WIDTH = 78.dp
private const val CREATURE_RATIO = 1.4f

/** 얕은 바다에서 깊은 바다까지, 만나는 차례로 이어지는 바다 생물. 만난 생물만 눌러서 다시 볼 수 있다. */
@Composable
internal fun SeaCreatureCollectionView(
    growth: SeaCreatureGrowth,
    onClickCreature: (SeaCreature) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(modifier = modifier) {
        Box(modifier = Modifier.fillMaxWidth().height(64.dp).background(waterSurface(air = MaterialTheme.colorScheme.background)))
        Sea.entries.forEach { sea ->
            Column(
                modifier = Modifier
                    .background(sea.descent)
                    .padding(if (sea == Sea.entries.last()) contentPadding else PaddingValues())
                    .padding(horizontal = screenHorizontalMargin, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.semantics(mergeDescendants = true) { heading() }) {
                    Text(text = sea.text.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = sea.text.theme,
                        style = MaterialTheme.typography.bodyMedium,
                        color = JellyTubeTheme.colors.overlayContentSecondary,
                    )
                }
                CardGrid(items = SeaCreature.entries.filter { it.sea == sea }, minCardWidth = CREATURE_MIN_WIDTH) { creature, modifier ->
                    if (growth.hasMet(creature)) {
                        MetCreatureView(modifier = modifier, creature = creature, onClick = { onClickCreature(creature) })
                    } else {
                        UnmetCreatureView(modifier = modifier, creature = creature)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetCreatureView(creature: SeaCreature, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick).padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SeaCreatureImage(modifier = Modifier.fillMaxWidth().aspectRatio(CREATURE_RATIO), creature = creature)
        Text(text = creature.text.name, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        Text(
            text = lengthText(creature.metAtMillimeters),
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.overlayContentSecondary,
        )
    }
}

@Composable
private fun UnmetCreatureView(creature: SeaCreature, modifier: Modifier = Modifier) {
    val metFrom = "${lengthText(creature.metAtMillimeters)}부터"
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = "아직 만나지 못한 생물, $metFrom" }.padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SeaCreatureShadow(modifier = Modifier.fillMaxWidth().aspectRatio(CREATURE_RATIO), creature = creature)
        Text(text = metFrom, style = MaterialTheme.typography.bodyMedium, color = JellyTubeTheme.colors.overlayContentSecondary)
    }
}

@Preview
@Composable
private fun SeaCreatureCollectionViewPreview() {
    JellyTubeTheme { SeaCreatureCollectionView(growth = SeaCreatureGrowth(lengthMillimeters = 420), onClickCreature = {}) }
}

@Preview
@Composable
private fun MetCreatureViewPreview() {
    JellyTubeTheme { MetCreatureView(creature = SeaCreature.COPEPOD, onClick = {}) }
}

@Preview
@Composable
private fun UnmetCreatureViewPreview() {
    JellyTubeTheme { UnmetCreatureView(creature = SeaCreature.ORCA) }
}
