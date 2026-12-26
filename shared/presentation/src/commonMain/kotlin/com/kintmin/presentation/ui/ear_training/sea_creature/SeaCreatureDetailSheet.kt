package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.layout.isLandscapeWindow

/** 이미 만난 생물을 다시 본다. */
@Composable
internal fun SeaCreatureDetailSheet(creature: SeaCreature, onDismissRequest: () -> Unit) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        SeaCreatureDetailView(
            modifier = Modifier.weight(1f, fill = false).keepScrollInsideSheet().verticalScroll(rememberScrollState()),
            creature = creature,
        )
    }
}

@Composable
internal fun SeaCreatureDetailView(creature: SeaCreature, modifier: Modifier = Modifier) {
    val contentModifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
    val tank = @Composable { tankModifier: Modifier ->
        SeaCreatureTank(modifier = tankModifier.aspectRatio(TANK_RATIO).clip(MaterialTheme.shapes.large), creature = creature)
    }
    val story = @Composable {
        Text(modifier = Modifier.semantics { heading() }, text = creature.text.name, style = MaterialTheme.typography.titleLarge)
        SeaCreatureStoryView(creature = creature)
    }
    if (isLandscapeWindow()) {
        Row(modifier = contentModifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            tank(Modifier.weight(1f))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) { story() }
        }
    } else {
        Column(modifier = contentModifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            tank(Modifier.fillMaxWidth())
            story()
        }
    }
}

@Preview
@Composable
private fun SeaCreatureDetailSheetPreview() {
    JellyTubeTheme { SeaCreatureDetailSheet(creature = SeaCreature.SPINY_LOBSTER, onDismissRequest = {}) }
}

@Preview
@Composable
private fun SeaCreatureDetailViewPreview() {
    JellyTubeTheme { SeaCreatureDetailView(creature = SeaCreature.SPINY_LOBSTER) }
}
