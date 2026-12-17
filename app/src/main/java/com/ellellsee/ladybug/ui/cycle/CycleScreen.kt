package com.ellellsee.ladybug.ui.cycle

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
import androidx.compose.material.icons.outlined.AutoAwesome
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ellellsee.ladybug.domain.model.CycleCalendarDayCell
import com.ellellsee.ladybug.domain.model.CycleDayResolution
import com.ellellsee.ladybug.domain.model.CycleMonthCalendar
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import com.ellellsee.ladybug.domain.model.CyclePredictionForecast
import com.ellellsee.ladybug.domain.model.PhaseEditScope
import com.ellellsee.ladybug.domain.model.PredictedPhaseWindow
import com.ellellsee.ladybug.domain.model.PredictionConfidence
import com.ellellsee.ladybug.domain.usecase.BuildCycleMonthCalendarUseCase
import com.ellellsee.ladybug.domain.usecase.PredictCyclePhasesUseCase
import com.ellellsee.ladybug.ui.theme.LadybugTheme
import com.ellellsee.ladybug.ui.theme.LocalLadybugDarkTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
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
        onTogglePredictionsOnCalendar = viewModel::onTogglePredictionsOnCalendar,
        onSelectDate = viewModel::onSelectDate,
        onSelectPredictedDate = viewModel::onSelectPredictedDate,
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
    onTogglePredictionsOnCalendar: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onSelectPredictedDate: (LocalDate) -> Unit,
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

        // Monthly Calendar Card with connected logged & predicted phase bands
        state.calendar?.let { calendar ->
            CycleMonthCalendarCard(
                calendar = calendar,
                selectedDate = state.selectedDate,
                showPredictions = state.showPredictionsOnCalendar,
                hasForecast = state.forecast.hasEnoughData,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onTogglePredictions = onTogglePredictionsOnCalendar,
                onSelectDate = onSelectDate
            )
        }

        // Selected Day Detail Card (Large Phase Name + Timestamp/Forecast + Manual Edit)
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

        // Predictive Analysis Card (Upcoming Phases & Personalized Cycle Forecast)
        CycleForecastCard(
            forecast = state.forecast,
            activePhaseToday = state.calendar?.activePhaseToday,
            onSelectPredictedDate = onSelectPredictedDate
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CycleMonthCalendarCard(
    calendar: CycleMonthCalendar,
    selectedDate: LocalDate,
    showPredictions: Boolean,
    hasForecast: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onTogglePredictions: () -> Unit,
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

            // Phase Legend + Forecast Overlay Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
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

                if (hasForecast) {
                    Surface(
                        onClick = onTogglePredictions,
                        shape = RoundedCornerShape(999.dp),
                        color = if (showPredictions) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (showPredictions) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = if (showPredictions) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Forecast",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (showPredictions) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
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

    val isPredicted = cell.resolution.isPredicted

    val bandColor = when {
        style == null -> Color.Transparent
        isPredicted && cell.isCurrentMonth -> style.bandBackground.copy(alpha = 0.45f)
        isPredicted -> style.bandBackground.copy(alpha = 0.22f)
        cell.isCurrentMonth -> style.bandBackground
        else -> style.bandBackground.copy(alpha = 0.45f)
    }

    val dashedOutlineColor = if (isPredicted && style != null) {
        style.accent.copy(alpha = if (cell.isCurrentMonth) 0.5f else 0.26f)
    } else {
        Color.Transparent
    }

    val dayTextColor = when {
        isSelected -> style?.onAccent ?: MaterialTheme.colorScheme.onPrimary
        isPredicted && style != null -> style.onBand.copy(alpha = if (cell.isCurrentMonth) 0.86f else 0.44f)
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
        // Connected horizontal color band (solid for logged days, soft dashed-edge for predictions)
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
                    .then(
                        if (isPredicted) {
                            Modifier.drawBehind {
                                val stroke = 1.2.dp.toPx()
                                val dash = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
                                drawLine(
                                    color = dashedOutlineColor,
                                    start = Offset(0f, stroke / 2f),
                                    end = Offset(size.width, stroke / 2f),
                                    strokeWidth = stroke,
                                    pathEffect = dash
                                )
                                drawLine(
                                    color = dashedOutlineColor,
                                    start = Offset(0f, size.height - stroke / 2f),
                                    end = Offset(size.width, size.height - stroke / 2f),
                                    strokeWidth = stroke,
                                    pathEffect = dash
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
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
                        .then(
                            if (isPredicted) {
                                Modifier.border(1.dp, style.accent, CircleShape)
                            } else {
                                Modifier.background(style.accent)
                            }
                        )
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
                    } else if (isFuture && resolution?.isPredicted == true && style != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = style.bandBackground
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = style.accent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Predicted",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.onBand
                                )
                            }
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
            if (isFuture && resolution?.isPredicted == true && phase != null && style != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, style.accent, CircleShape)
                    )
                    Text(
                        text = phase.displayName,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = style.accent
                    )
                }

                val daysAhead = ChronoUnit.DAYS.between(today, selectedDate).toInt()
                val countdownLabel = formatDaysUntil(daysAhead)
                val dayNum = resolution.phaseDayNumber
                val windowStart = resolution.sourceEventDate
                val windowEnd = resolution.predictedWindowEndDate
                val rangeSuffix = if (windowStart != null && windowEnd != null) {
                    " (${windowStart.format(shortDateFormatter)} – ${windowEnd.format(shortDateFormatter)})"
                } else {
                    ""
                }
                val forecastDetail = buildString {
                    append(countdownLabel)
                    if (dayNum != null) {
                        append(" • Projected Day $dayNum")
                    }
                    append(rangeSuffix)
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
                        text = forecastDetail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = style.bandBackground.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = phase.guidanceSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.onBand,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Text(
                    text = "Forecast based on your cycle history — actual dates update automatically as you log.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (isFuture) {
                Text(
                    text = "Upcoming Day",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Log a cycle phase up through today to unlock upcoming phase forecasts for this date.",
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

@Composable
private fun CycleForecastCard(
    forecast: CyclePredictionForecast,
    activePhaseToday: CyclePhase?,
    onSelectPredictedDate: (LocalDate) -> Unit
) {
    val darkTheme = LocalLadybugDarkTheme.current
    val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card header + confidence badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Cycle Forecast",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Predicted upcoming phases",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (forecast.hasEnoughData) {
                    val (badgeBg, badgeFg) = when (forecast.confidence) {
                        PredictionConfidence.PERSONALIZED ->
                            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                        PredictionConfidence.ADAPTING ->
                            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                        PredictionConfidence.BASELINE ->
                            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = forecast.confidence.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (!forecast.hasEnoughData) {
                Text(
                    text = "Log your current cycle phase above (or sync with Health Connect) to generate upcoming phase predictions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Summary metrics strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ForecastStatTile(
                        label = "Est. Cycle",
                        value = "~${forecast.estimatedCycleLengthDays}d",
                        subtitle = if (forecast.completedCyclesCount > 0) {
                            "${forecast.completedCyclesCount} logged"
                        } else {
                            "baseline"
                        },
                        modifier = Modifier.weight(1f)
                    )

                    val cycleDayValue = forecast.currentCycleDay?.let { "Day $it" }
                        ?: activePhaseToday?.displayName
                        ?: "—"
                    val cycleDaySub = if (forecast.currentCycleDay != null) {
                        activePhaseToday?.displayName ?: "current"
                    } else {
                        "active"
                    }
                    ForecastStatTile(
                        label = if (forecast.currentCycleDay != null) "Cycle Day" else "Current",
                        value = cycleDayValue,
                        subtitle = cycleDaySub,
                        modifier = Modifier.weight(1f)
                    )

                    val nextPeriod = forecast.nextMenstrualWindow
                    ForecastStatTile(
                        label = "Next Period",
                        value = nextPeriod?.startDate?.format(shortDateFormatter) ?: "—",
                        subtitle = nextPeriod?.let { formatShortCountdown(it.daysUntilStart) } ?: "pending",
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // Upcoming phase windows (clickable to inspect on calendar)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    forecast.upcomingPhases.forEach { window ->
                        UpcomingPhaseRow(
                            window = window,
                            darkTheme = darkTheme,
                            dateFormatter = shortDateFormatter,
                            onClick = { onSelectPredictedDate(window.startDate) }
                        )
                    }
                }

                Text(
                    text = forecast.basisSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ForecastStatTile(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UpcomingPhaseRow(
    window: PredictedPhaseWindow,
    darkTheme: Boolean,
    dateFormatter: DateTimeFormatter,
    onClick: () -> Unit
) {
    val style = window.phase.visualStyle(darkTheme)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = style.bandBackground.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, style.accent.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(style.accent)
                )
                Column {
                    Text(
                        text = window.phase.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.onBand
                    )
                    Text(
                        text = "${window.startDate.format(dateFormatter)} – ${window.endDate.format(dateFormatter)} • ${window.durationDays}d",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.onBand.copy(alpha = 0.8f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = style.accent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = formatDaysUntil(window.daysUntilStart),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun formatDaysUntil(days: Int): String = when {
    days <= 0 -> "Today"
    days == 1 -> "Tomorrow"
    else -> "In $days days"
}

private fun formatShortCountdown(days: Int): String = when {
    days <= 0 -> "today"
    days == 1 -> "tomorrow"
    else -> "in ${days}d"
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
    val predictor = PredictCyclePhasesUseCase()
    val forecast = predictor(events, today)
    val builder = BuildCycleMonthCalendarUseCase()
    val month = YearMonth.of(2026, 12)
    return CycleUiState(
        displayedMonth = month,
        selectedDate = selectedDate,
        today = today,
        calendar = builder(month, events, today, forecast.predictedDays),
        selectedDayResolution = builder.resolveDay(selectedDate, events, today, forecast.predictedDays),
        forecast = forecast,
        showPredictionsOnCalendar = true,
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
                onTogglePredictionsOnCalendar = {},
                onSelectDate = {},
                onSelectPredictedDate = {},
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
                onTogglePredictionsOnCalendar = {},
                onSelectDate = {},
                onSelectPredictedDate = {},
                onToggleEditSelectedDay = {},
                onEditScopeChanged = {},
                onSelectPhaseForDate = {},
                onClearPhaseChangeOnSelectedDay = {}
            )
        }
    }
}
