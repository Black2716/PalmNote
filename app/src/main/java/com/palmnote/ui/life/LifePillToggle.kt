package com.palmnote.ui.life

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme

/** Life-module compatibility wrapper over the app-wide segmented control. */
@Composable
internal fun PillToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentDescriptions: List<String> = emptyList(),
    optionHeight: Dp = 22.dp,
    optionHorizontalPadding: Dp = 10.dp,
    labelFontSize: TextUnit = com.palmnote.ui.theme.TypeScale.labelM,
    selectedColor: Color = MaterialTheme.colorScheme.primary
) {
    com.palmnote.ui.components.PillToggle(
        options = options,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        contentDescriptions = contentDescriptions,
        optionHeight = optionHeight,
        optionHorizontalPadding = optionHorizontalPadding,
        labelFontSize = labelFontSize,
        selectedColor = selectedColor
    )
}
