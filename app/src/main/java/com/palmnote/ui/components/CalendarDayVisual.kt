package com.palmnote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.palmnote.app.R
import com.palmnote.ui.theme.TypeScale
import java.time.LocalDate

/** Domain-neutral visual data for one cell in a shared module calendar. */
data class CalendarDayVisual(
    val date: LocalDate,
    val isSelected: Boolean = false,
    val isToday: Boolean = false,
    val isInDisplayedPeriod: Boolean = true,
    val backgroundColor: Color = Color.Transparent,
    val textColor: Color? = null,
    val markers: List<Color> = emptyList(),
    val contentDescription: String? = null
)

/** Visual tokens shared by all module calendar grids. */
data class CalendarGridStyle(
    val horizontalGap: Dp = 7.dp,
    val verticalGap: Dp = horizontalGap,
    val selectionColor: Color,
    val dayTextStyle: TextStyle,
    val cornerRadius: Dp = 12.dp,
    val markerSize: Dp = 4.dp,
    val markerGap: Dp = 3.dp,
    val markerBottomPadding: Dp = 6.dp,
    val dateTextTopPadding: Dp = 4.dp,
    val todayBorderAlpha: Float = 0.28f
)

/** Shared weekday row used by the life and fitness calendars. */
@Composable
fun CalendarWeekdayHeader(
    labels: List<String>,
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 7.dp
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalGap)
    ) {
        labels.take(7).forEach { label ->
            Text(
                text = label,
                fontSize = TypeScale.labelS,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/** Shared seven-column date grid. Both modules provide their own date data and click behavior. */
@Composable
fun CalendarDayGrid(
    days: List<CalendarDayVisual>,
    style: CalendarGridStyle,
    modifier: Modifier = Modifier,
    onSelectDate: (LocalDate) -> Unit,
    onLongPressDate: ((LocalDate) -> Unit)? = null
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(style.verticalGap)
    ) {
        days.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(style.horizontalGap)
            ) {
                week.forEach { day ->
                    CalendarDateCell(
                        day = day,
                        modifier = Modifier.weight(1f),
                        style = style,
                        onClick = { onSelectDate(day.date) },
                        onLongClick = onLongPressDate?.let { callback -> { callback(day.date) } }
                    )
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Suppress("CyclomaticComplexMethod")
@Composable
private fun CalendarDateCell(
    day: CalendarDayVisual,
    modifier: Modifier,
    style: CalendarGridStyle,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    val shape = RoundedCornerShape(style.cornerRadius)
    val border = when {
        day.isSelected -> BorderStroke(1.dp, style.selectionColor)
        day.isToday -> BorderStroke(1.dp, style.selectionColor.copy(alpha = style.todayBorderAlpha))
        else -> null
    }
    val clickModifier = if (onLongClick == null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    }
    val defaultTextColor = if (day.isInDisplayedPeriod) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.outline
    }
    val resolvedTextColor = day.textColor ?: defaultTextColor

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(day.backgroundColor)
            .then(if (border == null) Modifier else Modifier.border(border, shape))
            .then(clickModifier)
            .then(day.contentDescription?.let { description ->
                Modifier.semantics { contentDescription = description }
            } ?: Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            style = style.dayTextStyle,
            fontWeight = if (day.isToday || day.isSelected) FontWeight.Bold else FontWeight.Normal,
            color = resolvedTextColor,
            // Keep the date on a stable centered baseline. Markers are overlaid at the bottom,
            // so adding a dot never shifts the day number upward relative to unmarked dates.
            modifier = Modifier.align(Alignment.Center)
        )
        if (day.markers.isNotEmpty()) {
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = style.markerBottomPadding),
                horizontalArrangement = Arrangement.spacedBy(style.markerGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                day.markers.forEach { color ->
                    Box(Modifier.size(style.markerSize).clip(CircleShape).background(color))
                }
            }
        }
    }
}

/** Monday-to-Sunday labels, localized in the shared component. */
@Composable
fun localizedCalendarWeekdays(): List<String> = listOf(
    androidx.compose.ui.res.stringResource(R.string.date_weekday_short_mon),
    androidx.compose.ui.res.stringResource(R.string.date_weekday_short_tue),
    androidx.compose.ui.res.stringResource(R.string.date_weekday_short_wed),
    androidx.compose.ui.res.stringResource(R.string.date_weekday_short_thu),
    androidx.compose.ui.res.stringResource(R.string.date_weekday_short_fri),
    androidx.compose.ui.res.stringResource(R.string.date_weekday_short_sat),
    androidx.compose.ui.res.stringResource(R.string.date_weekday_short_sun)
)
