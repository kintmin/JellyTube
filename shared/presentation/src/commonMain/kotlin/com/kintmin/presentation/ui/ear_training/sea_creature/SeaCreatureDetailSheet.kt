package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.SheetDragHandleHeight
import com.kintmin.presentation.component.core.fillUnderDragHandle
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.common.SeaEdge
import com.kintmin.presentation.ui.ear_training.common.fadeInto
import com.kintmin.presentation.ui.ear_training.common.shadeTop

private const val TANK_RATIO = 1.1f

/** 이미 만난 생물을 다시 본다. */
@Composable
internal fun SeaCreatureDetailSheet(creature: SeaCreature, onDismissRequest: () -> Unit) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) { SeaCreatureDetailView(creature = creature) }
}

@Composable
internal fun ColumnScope.SeaCreatureDetailView(creature: SeaCreature) {
    val surface = MaterialTheme.colorScheme.surface
    val scrim = JellyTubeTheme.colors.overlayScrim
    val story = @Composable { modifier: Modifier ->
        Column(
            modifier = modifier.keepScrollInsideSheet().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(modifier = Modifier.semantics { heading() }, text = creature.text.name, style = MaterialTheme.typography.titleLarge)
            SeaCreatureStoryView(creature = creature)
        }
    }
    if (isLandscapeWindow()) {
        Row(modifier = Modifier.fillUnderDragHandle().height(IntrinsicSize.Max)) {
            SeaCreatureTank(
                modifier = Modifier.weight(1f).heightIn(min = 240.dp).fillMaxHeight().fadeInto(surface, SeaEdge.END),
                creature = creature,
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 32.dp, bottom = 16.dp),
                isTouchable = true,
            )
            story(Modifier.weight(1f).padding(top = SheetDragHandleHeight))
        }
    } else {
        SeaCreatureTank(
            modifier = Modifier.fillUnderDragHandle().fillMaxWidth().aspectRatio(TANK_RATIO)
                .shadeTop(scrim, SheetDragHandleHeight).fadeInto(surface, SeaEdge.BOTTOM),
            creature = creature,
            contentPadding = PaddingValues(start = 12.dp, top = SheetDragHandleHeight, end = 12.dp, bottom = 40.dp),
            isTouchable = true,
        )
        story(Modifier.weight(1f, fill = false))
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
    JellyTubeTheme { Column { SeaCreatureDetailView(creature = SeaCreature.SPINY_LOBSTER) } }
}
