package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.presentation.extension.text

@Composable
internal fun SeaCreatureStoryView(
    creature: SeaCreature,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.tertiary,
) {
    val text = creature.text
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = text.meaning, style = MaterialTheme.typography.labelLarge, color = accentColor)
        Text(text = text.story, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview
@Composable
private fun SeaCreatureStoryViewPreview() {
    JellyTubeTheme { SeaCreatureStoryView(creature = SeaCreature.SPERM_WHALE) }
}
