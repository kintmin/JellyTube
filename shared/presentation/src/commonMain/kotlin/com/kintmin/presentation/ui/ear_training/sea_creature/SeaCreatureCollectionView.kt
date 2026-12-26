package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.core.card.CardGrid
import com.kintmin.presentation.component.sea_creature.SeaCreatureShadow
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.extension.text

private val CARD_MIN_WIDTH = 78.dp
private const val CARD_TANK_RATIO = 1.4f

/** 만나는 차례로 늘어놓은 바다 생물. 만난 생물만 눌러서 다시 볼 수 있다. */
@Composable
internal fun SeaCreatureCollectionView(
    growth: SeaCreatureGrowth,
    onClickCreature: (SeaCreature) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Sea.entries.forEach { sea ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.semantics(mergeDescendants = true) { heading() }) {
                    Text(text = sea.text.name, style = MaterialTheme.typography.titleMedium)
                    Text(text = sea.text.theme, style = MaterialTheme.typography.bodyMedium, color = JellyTubeTheme.colors.contentMuted)
                }
                CardGrid(items = SeaCreature.entries.filter { it.sea == sea }, minCardWidth = CARD_MIN_WIDTH) { creature, modifier ->
                    if (growth.hasMet(creature)) {
                        MetCreatureCard(modifier = modifier, creature = creature, onClick = { onClickCreature(creature) })
                    } else {
                        UnmetCreatureView(modifier = modifier, creature = creature)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetCreatureCard(creature: SeaCreature, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        onClick = onClick,
    ) {
        SeaCreatureTank(modifier = Modifier.fillMaxWidth().aspectRatio(CARD_TANK_RATIO), creature = creature, isMoving = false)
        Column(modifier = Modifier.padding(8.dp)) {
            Text(text = creature.text.name, style = MaterialTheme.typography.labelLarge)
            Text(
                text = lengthText(creature.metAtMillimeters),
                style = MaterialTheme.typography.bodyMedium,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }
    }
}

/** 누를 수 있는 카드로 보이지 않게 바탕을 두지 않는다. */
@Composable
private fun UnmetCreatureView(creature: SeaCreature, modifier: Modifier = Modifier) {
    val metFrom = "${lengthText(creature.metAtMillimeters)}부터"
    Column(modifier = modifier.clearAndSetSemantics { contentDescription = "아직 만나지 못한 생물, $metFrom" }) {
        SeaCreatureShadow(
            modifier = Modifier.fillMaxWidth().aspectRatio(CARD_TANK_RATIO).clip(MaterialTheme.shapes.medium),
            creature = creature,
        )
        Text(
            modifier = Modifier.padding(8.dp),
            text = metFrom,
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Preview
@Composable
private fun SeaCreatureCollectionViewPreview() {
    JellyTubeTheme { SeaCreatureCollectionView(growth = SeaCreatureGrowth(lengthMillimeters = 420), onClickCreature = {}) }
}

@Preview
@Composable
private fun MetCreatureCardPreview() {
    JellyTubeTheme { MetCreatureCard(creature = SeaCreature.COPEPOD, onClick = {}) }
}

@Preview
@Composable
private fun UnmetCreatureViewPreview() {
    JellyTubeTheme { UnmetCreatureView(creature = SeaCreature.ORCA) }
}
