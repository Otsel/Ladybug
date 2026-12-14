package com.ladybug.app.ui.cycle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ladybug.app.domain.model.CycleCalendarDayCell
import com.ladybug.app.domain.model.CycleDayResolution
import com.ladybug.app.domain.model.CycleMonthCalendar
import com.ladybug.app.domain.model.CyclePhase
import com.ladybug.app.domain.model.CyclePhaseEvent
import com.ladybug.app.domain.model.PhaseEditScope
import com.ladybug.app.domain.usecase.BuildCycleMonthCalendarUseCase
import com.ladybug.app.ui.theme.LadybugTheme
import com.ladybug.app.ui.theme.LocalLadybugDarkTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CycleScreen(
    modifier: Modifier = Modifier,
    viewModel: CycleViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    CycleContent(
        state = state,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onJumpToToday = viewModel::onJumpToToday,
        onSelectDate = viewModel::onSelectDate,
        onToggleEditSelectedDay = viewModel::onToggleEditSelectedDay,
        onEditScopeChanged = viewModel::onEditScopeChanged,
        onSelectPhaseForDate = viewModel::onSelectPhaseForDate,
        onClearPhaseChangeOnSelectedDay = viewModel::onClearPhaseChangeOnSelectedDay,
        modifier = modifier
    )
}

@Composable
private fun CycleContent(
    state: CycleUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleEditSelectedDay: () -> Unit,
    onEditScopeChanged: (PhaseEditScope) -> Unit,
    onSelectPhaseForDate: (CyclePhase) -> Unit,
    onClearPhaseChangeOnSelectedDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!state.isViewingCurrentMonth) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    onClick = onJumpToToday,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Jump to Today",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Monthly Calendar Card with connected phase bands
        state.calendar?.let { calendar ->
            CycleMonthCalendarCard(
                calendar = calendar,
                selectedDate = state.selectedDate,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onSelectDate = onSelectDate
            )
        }

        // Selected Day Detail Card (Large Phase Name + Timestamp + Manual Edit)
        SelectedDayDetailCard(
            selectedDate = state.selectedDate,
            today = state.today,
            resolution = state.selectedDayResolution,
            isFuture = state.isSelectedDateFuture,
            isEditing = state.isEditingSelectedDay,
            selectedScope = state.selectedEditScope,
            canClearChange = state.canClearSelectedDayChange,
            onToggleEdit = onToggleEditSelectedDay,
            onScopeChanged = onEditScopeChanged,
            onSelectPhase = onSelectPhaseForDate,
            onClearChange = onClearPhaseChangeOnSelectedDay
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CycleMonthCalendarCard(
    calendar: CycleMonthCalendar,
    selectedDate: LocalDate,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    val weekdays = listOf("S", "M", "T", "W", "T", "F", "S")

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Month navigation header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }
                Text(
                    text = calendar.yearMonth.format(monthFormatter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar week rows (zero horizontal spacing so phase bands connect seamlessly)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                calendar.weeks.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEachIndexed { colIndex, cell ->
                            CycleCalendarDayCellView(
                                cell = cell,
                                colIndex = colIndex,
                                isSelected = cell.date == selectedDate,
                                onClick = { onSelectDate(cell.date) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )

            // Phase Legend
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val legendPhases = buildList {
                    add(CyclePhase.MENSTRUAL)
                    add(CyclePhase.FOLLICULAR)
                    add(CyclePhase.OVULATORY)
                    add(CyclePhase.LUTEAL)
                    if ((calendar.phaseDayCountsInMonth[CyclePhase.RECOVERY_MANUAL] ?: 0) > 0) {
                        add(CyclePhase.RECOVERY_MANUAL)
                    }
                }
                val darkTheme = LocalLadybugDarkTheme.current
                legendPhases.forEach { phase ->
                    val style = phase.visualStyle(darkTheme)
                    val count = calendar.phaseDayCountsInMonth[phase] ?: 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(style.accent)
                        )
                        Text(
                            text = if (count > 0) "${phase.displayName} ($count)" else phase.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleCalendarDayCellView(
    cell: CycleCalendarDayCell,
    colIndex: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = LocalLadybugDarkTheme.current
    val phase = cell.resolution.phase
    val style = phase?.visualStyle(darkTheme)

    val connectLeftInRow = cell.connectLeft && colIndex > 0
    val connectRightInRow = cell.connectRight && colIndex < 6

    val leftRadius = when {
        !cell.connectLeft -> 20.dp
        colIndex == 0 -> 6.dp
        else -> 0.dp
    }
    val rightRadius = when {
        !cell.connectRight -> 20.dp
        colIndex == 6 -> 6.dp
        else -> 0.dp
    }

    val bandShape = RoundedCornerShape(
        topStart = leftRadius,
        bottomStart = leftRadius,
        topEnd = rightRadius,
        bottomEnd = rightRadius
    )

    val bandColor = when {
        style == null -> Color.Transparent
        cell.isCurrentMonth -> style.bandBackground
        else -> style.bandBackground.copy(alpha = 0.45f)
    }

    val dayTextColor = when {
        isSelected -> style?.onAccent ?: MaterialTheme.colorScheme.onPrimary
        cell.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        !cell.isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        style != null -> style.onBand
        else -> MaterialTheme.colorScheme.onSurface
    }

    val selectedCircleColor = style?.accent ?: MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .height(46.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Connected horizontal color band
        if (style != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (connectLeftInRow) 0.dp else 3.dp,
                        end = if (connectRightInRow) 0.dp else 3.dp,
                        top = 4.dp,
                        bottom = 4.dp
                    )
                    .clip(bandShape)
                    .background(bandColor)
            )
        }

        // Day number + selection / today indicator + phase transition marker
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .then(
                    when {
                        isSelected -> Modifier.background(selectedCircleColor)
                        cell.isToday -> Modifier.border(
                            width = 1.5.dp,
                            color = style?.accent ?: MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        )
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = cell.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected || cell.isToday) FontWeight.Bold else FontWeight.Medium,
                color = dayTextColor
            )
            if (cell.resolution.isTransitionDay && style != null && !isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(style.accent)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedDayDetailCard(
    selectedDate: LocalDate,
    today: LocalDate,
    resolution: CycleDayResolution?,
    isFuture: Boolean,
    isEditing: Boolean,
    selectedScope: PhaseEditScope,
    canClearChange: Boolean,
    onToggleEdit: () -> Unit,
    onScopeChanged: (PhaseEditScope) -> Unit,
    onSelectPhase: (CyclePhase) -> Unit,
    onClearChange: () -> Unit
) {
    val darkTheme = LocalLadybugDarkTheme.current
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)
    val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    val phase = resolution?.phase
    val style = phase?.visualStyle(darkTheme)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = style?.accent?.copy(alpha = 0.25f)
                ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Selected date + edit trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = selectedDate.format(dateFormatter),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedDate == today) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (!isFuture) {
                    FilledTonalButton(
                        onClick = onToggleEdit,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEditing) "Close" else if (phase == null) "Set Phase" else "Change",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Large Phase Name display
            if (isFuture) {
                Text(
                    text = "Upcoming Day",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Your phase timeline fills in up through today. Select today or an earlier date to view or adjust your cycle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (phase != null && style != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(style.accent)
                    )
                    Text(
                        text = phase.displayName,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = style.accent
                    )
                }

                // Timestamp + Phase Day detail
                val changedMillis = resolution.changedAtMillis
                val sourceDate = resolution.sourceEventDate
                val dayNum = resolution.phaseDayNumber
                if (changedMillis != null) {
                    val formattedTime = formatPhaseTimestamp(changedMillis)
                    val timestampCaption = if (resolution.isTransitionDay) {
                        "Changed $formattedTime"
                    } else if (sourceDate != null && dayNum != null) {
                        "Day $dayNum • Started $formattedTime"
                    } else {
                        "Last updated $formattedTime"
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = timestampCaption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Phase guidance strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = style.bandBackground.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = phase.guidanceSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.onBand,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Text(
                    text = "No Phase Logged",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "No cycle selection was active on ${selectedDate.format(shortDateFormatter)}. Tap Set Phase to backfill your timeline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Expandable manual phase adjustment controls
            AnimatedVisibility(visible = isEditing && !isFuture) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.primaryContainer)

                    Text(
                        text = if (selectedDate == today) {
                            "Select today's cycle phase"
                        } else {
                            "Adjust phase for ${selectedDate.format(shortDateFormatter)}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (selectedDate.isBefore(today)) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            PhaseEditScope.entries.forEachIndexed { index, scope ->
                                SegmentedButton(
                                    selected = scope == selectedScope,
                                    onClick = { onScopeChanged(scope) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = PhaseEditScope.entries.size
                                    ),
                                    label = {
                                        Text(
                                            text = scope.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }

                        Text(
                            text = when (selectedScope) {
                                PhaseEditScope.FROM_THIS_DAY ->
                                    "Changes ${selectedDate.format(shortDateFormatter)} and carries forward until your next logged phase change."
                                PhaseEditScope.SINGLE_DAY_ONLY ->
                                    "Updates only ${selectedDate.format(shortDateFormatter)} without changing the days that follow."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CyclePhase.entries.forEach { option ->
                            val optionStyle = option.visualStyle(darkTheme)
                            val isCurrent = phase == option
                            FilterChip(
                                selected = isCurrent,
                                onClick = { onSelectPhase(option) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(optionStyle.accent)
                                    )
                                },
                                label = { Text(option.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = optionStyle.bandBackground,
                                    selectedLabelColor = optionStyle.onBand
                                )
                            )
                        }
                    }

                    if (canClearChange) {
                        TextButton(
                            onClick = onClearChange,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Remove phase change on ${selectedDate.format(shortDateFormatter)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sampleCyclePreviewState(
    selectedDate: LocalDate,
    isEditing: Boolean = false
): CycleUiState {
    val today = LocalDate.of(2026, 12, 14)
    val zone = ZoneId.of("America/New_York")
    val events = listOf(
        CyclePhaseEvent(
            date = LocalDate.of(2026, 11, 29),
            phase = CyclePhase.MENSTRUAL,
            changedAtMillis = LocalDate.of(2026, 11, 29).atTime(8, 15).atZone(zone).toInstant().toEpochMilli()
        ),
        CyclePhaseEvent(
            date = LocalDate.of(2026, 12, 4),
            phase = CyclePhase.FOLLICULAR,
            changedAtMillis = LocalDate.of(2026, 12, 4).atTime(7, 40).atZone(zone).toInstant().toEpochMilli()
        ),
        CyclePhaseEvent(
            date = LocalDate.of(2026, 12, 11),
            phase = CyclePhase.OVULATORY,
            changedAtMillis = LocalDate.of(2026, 12, 11).atTime(9, 10).atZone(zone).toInstant().toEpochMilli()
        ),
        CyclePhaseEvent(
            date = LocalDate.of(2026, 12, 14),
            phase = CyclePhase.LUTEAL,
            changedAtMillis = LocalDate.of(2026, 12, 14).atTime(8, 22).atZone(zone).toInstant().toEpochMilli()
        )
    )
    val builder = BuildCycleMonthCalendarUseCase()
    val month = YearMonth.of(2026, 12)
    return CycleUiState(
        displayedMonth = month,
        selectedDate = selectedDate,
        today = today,
        calendar = builder(month, events, today),
        selectedDayResolution = builder.resolveDay(selectedDate, events, today),
        isEditingSelectedDay = isEditing,
        canClearSelectedDayChange = events.any { it.date == selectedDate }
    )
}

@Preview(name = "Cycle Calendar & Day Detail", showSystemUi = true)
@Composable
private fun CycleScreenPreview() {
    LadybugTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CycleContent(
                state = sampleCyclePreviewState(selectedDate = LocalDate.of(2026, 12, 14)),
                onPreviousMonth = {},
                onNextMonth = {},
                onJumpToToday = {},
                onSelectDate = {},
                onToggleEditSelectedDay = {},
                onEditScopeChanged = {},
                onSelectPhaseForDate = {},
                onClearPhaseChangeOnSelectedDay = {}
            )
        }
    }
}

@Preview(name = "Edit Past Day Phase", showSystemUi = true)
@Composable
private fun CycleEditingPastDayPreview() {
    LadybugTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CycleContent(
                state = sampleCyclePreviewState(
                    selectedDate = LocalDate.of(2026, 12, 11),
                    isEditing = true
                ),
                onPreviousMonth = {},
                onNextMonth = {},
                onJumpToToday = {},
                onSelectDate = {},
                onToggleEditSelectedDay = {},
                onEditScopeChanged = {},
                onSelectPhaseForDate = {},
                onClearPhaseChangeOnSelectedDay = {}
            )
        }
    }
}
