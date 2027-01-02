package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.extension.text

@Composable
internal fun SeaNameView(sea: Sea) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = sea.text.name, style = MaterialTheme.typography.headlineMedium)
        Text(text = sea.text.theme, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun CreatureNameView(creature: SeaCreature) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {
            heading()
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = lengthText(creature.metAtMillimeters),
            style = MaterialTheme.typography.titleMedium,
            color = JellyTubeTheme.colors.accentLight,
        )
        Text(
            text = creature.text.name,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(maxFontSize = MaterialTheme.typography.displaySmall.fontSize),
        )
        Text(
            text = creature.text.meaning,
            style = MaterialTheme.typography.bodyLarge,
            color = JellyTubeTheme.colors.overlayContentSecondary,
        )
    }
}

@Preview
@Composable
private fun SeaNameViewPreview() {
    JellyTubeTheme { SeaNameView(Sea.COAST) }
}

@Preview
@Composable
private fun CreatureNameViewPreview() {
    JellyTubeTheme { CreatureNameView(SeaCreature.SPINY_LOBSTER) }
}
