package com.kintmin.presentation.ui.listening_mode.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.glassPlateBorder
import com.kintmin.presentation.theme.overlayContent

/** 켜고 끄는 것은 [Role.Checkbox], 하나만 고르는 것은 [Role.RadioButton] 이다. */
@Composable
fun ListeningModeOptionChip(
    label: String,
    selected: Boolean,
    role: Role,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .selectable(selected = selected, role = role, onClick = onClick)
            .height(36.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(overlayContent, shape) else Modifier.border(1.dp, glassPlateBorder, shape),
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val content = if (selected) MaterialTheme.colorScheme.background else overlayContent
        val icon = if (selected) Icons.Rounded.Check else leadingIcon
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(text = label, color = content, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Preview
@Composable
private fun ListeningModeOptionChipPreview() {
    JellyTubeTheme {
        Row {
            ListeningModeOptionChip(label = "가사", selected = true, role = Role.Checkbox) {}
            ListeningModeOptionChip(label = "시계", selected = false, role = Role.Checkbox) {}
        }
    }
}
