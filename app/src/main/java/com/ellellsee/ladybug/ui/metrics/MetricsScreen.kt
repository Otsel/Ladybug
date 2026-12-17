package com.ellellsee.ladybug.ui.metrics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ellellsee.ladybug.domain.model.DailyCaloriePoint
import com.ellellsee.ladybug.domain.model.DailyProteinPoint
import com.ellellsee.ladybug.domain.model.MetricWidgetType
import com.ellellsee.ladybug.domain.model.MetricsOverview
import com.ellellsee.ladybug.domain.model.MetricsPreferences
import com.ellellsee.ladybug.domain.model.WeightChartRange
import com.ellellsee.ladybug.domain.model.WeeklyWeightPoint
import com.ellellsee.ladybug.ui.theme.LadybugTheme
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun MetricsScreen(
    modifier: Modifier = Modifier,
    viewModel: MetricsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    MetricsContent(
        state = state,
        onSelectCalorieDay = viewModel::onSelectCalorieDay,
        onSelectWeightWeek = viewModel::onSelectWeightWeek,
        onSelectProteinDay = viewModel::onSelectProteinDay,
        onToggleWeightUnit = viewModel::onToggleWeightUnit,
        onWeightRangeSelected = viewModel::onWeightRangeSelected,
        onOpenLogWeight = viewModel::onOpenLogWeight,
        onOpenEditStartWeight = viewModel::onOpenEditStartWeight,
        onDismissWeightDialog = viewModel::onDismissWeightDialog,
        onWeightInputChanged = viewModel::onWeightInputChanged,
        onWeightDateChanged = viewModel::onWeightDateChanged,
        onSaveWeight = viewModel::onSaveWeight,
        onOpenCustomizeSheet = viewModel::onOpenCustomizeSheet,
        onDismissCustomizeSheet = viewModel::onDismissCustomizeSheet,
        onToggleWidgetVisibility = viewModel::onToggleWidgetVisibility,
        onMoveWidget = viewModel::onMoveWidget,
        onOpenProteinAdjust = viewModel::onOpenProteinAdjust,
        onDismissProteinAdjust = viewModel::onDismissProteinAdjust,
        onSaveProteinGramsPerKg = viewModel::onSaveProteinGramsPerKg,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetricsContent(
    state: MetricsUiState,
    onSelectCalorieDay: (Int) -> Unit,
    onSelectWeightWeek: (Int) -> Unit,
    onSelectProteinDay: (Int) -> Unit,
    onToggleWeightUnit: () -> Unit,
    onWeightRangeSelected: (WeightChartRange) -> Unit,
    onOpenLogWeight: () -> Unit,
    onOpenEditStartWeight: () -> Unit,
    onDismissWeightDialog: () -> Unit,
    onWeightInputChanged: (String) -> Unit,
    onWeightDateChanged: (LocalDate) -> Unit,
    onSaveWeight: () -> Unit,
    onOpenCustomizeSheet: () -> Unit,
    onDismissCustomizeSheet: () -> Unit,
    onToggleWidgetVisibility: (MetricWidgetType) -> Unit,
    onMoveWidget: (MetricWidgetType, Boolean) -> Unit,
    onOpenProteinAdjust: () -> Unit,
    onDismissProteinAdjust: () -> Unit,
    onSaveProteinGramsPerKg: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val overview = state.overview

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Compact controls bar for unit toggle & widget customization
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Overview & Trends",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onToggleWeightUnit,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                ) {
                    Text(
                        text = if (state.preferences.useImperialWeight) "lbs" else "kg",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    onClick = onOpenCustomizeSheet,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Customize metrics",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Customize",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (overview != null) {
            val visibleWidgets = state.preferences.visibleWidgets
            if (visibleWidgets.isEmpty()) {
                EmptyWidgetsCard(onCustomize = onOpenCustomizeSheet)
            } else {
                visibleWidgets.forEach { widget ->
                    when (widget) {
                        MetricWidgetType.CALORIES -> SevenDayCaloriesWidgetCard(
                            overview = overview,
                            selectedIndex = state.selectedCalorieDayIndex,
                            onSelectDay = onSelectCalorieDay
                        )
                        MetricWidgetType.WEIGHT -> WeightTrendWidgetCard(
                            overview = overview,
                            useImperial = state.preferences.useImperialWeight,
                            selectedRange = state.preferences.weightChartRange,
                            selectedWeekIndex = state.selectedWeightWeekIndex,
                            onRangeSelected = onWeightRangeSelected,
                            onSelectWeek = onSelectWeightWeek,
                            onLogWeight = onOpenLogWeight,
                            onEditStartWeight = onOpenEditStartWeight
                        )
                        MetricWidgetType.PROTEIN -> SevenDayProteinWidgetCard(
                            overview = overview,
                            selectedIndex = state.selectedProteinDayIndex,
                            onSelectDay = onSelectProteinDay,
                            onAdjustGoal = onOpenProteinAdjust
                        )
                    }
                }
            }
        }
    }

    // Weight Log / Edit Start Weight Dialog
    val weightDialog = state.weightDialog
    if (weightDialog != null) {
        WeightEntryDialog(
            state = weightDialog,
            useImperial = state.preferences.useImperialWeight,
            onWeightChanged = onWeightInputChanged,
            onDateChanged = onWeightDateChanged,
            onSave = onSaveWeight,
            onDismiss = onDismissWeightDialog
        )
    }

    // Protein Goal Adjustment Dialog
    if (state.showProteinAdjustDialog) {
        ProteinGoalAdjustDialog(
            currentGramsPerKg = state.proteinGramsPerKg,
            userWeightKg = state.userWeightKg,
            onSave = onSaveProteinGramsPerKg,
            onDismiss = onDismissProteinAdjust
        )
    }

    // Customize Widgets Bottom Sheet
    if (state.showCustomizeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissCustomizeSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            CustomizeMetricsSheetContent(
                preferences = state.preferences,
                onToggleWidget = onToggleWidgetVisibility,
                onMoveWidget = onMoveWidget,
                onToggleWeightUnit = onToggleWeightUnit,
                onWeightRangeSelected = onWeightRangeSelected,
                onDone = onDismissCustomizeSheet
            )
        }
    }
}

@Composable
private fun MetricWidgetCard(
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    title: String,
    subtitle: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(iconContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                trailingAction?.invoke()
            }

            content()
        }
    }
}

@Composable
private fun SevenDayCaloriesWidgetCard(
    overview: MetricsOverview,
    selectedIndex: Int?,
    onSelectDay: (Int) -> Unit
) {
    val numberFormatter = NumberFormat.getIntegerInstance(Locale.US)
    val selectedDay = selectedIndex?.let { overview.calorieDays.getOrNull(it) }
    val subtitle = when (overview.calorieLoggedDaysCount) {
        0 -> "Past 7 days • No meals logged yet"
        7 -> "Past 7 days • All 7 days logged"
        else -> "Past 7 days • ${overview.calorieLoggedDaysCount} of 7 days logged"
    }

    MetricWidgetCard(
        icon = Icons.Outlined.LocalFireDepartment,
        iconTint = MaterialTheme.colorScheme.primary,
        iconContainer = MaterialTheme.colorScheme.primaryContainer,
        title = "7-Day Average Calories",
        subtitle = subtitle
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = numberFormatter.format(overview.sevenDayAverageCalories),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "kcal / day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                val pillText = if (selectedDay != null) {
                    "${selectedDay.dayLabel}: ${numberFormatter.format(selectedDay.calories)} kcal"
                } else {
                    "Goal ${numberFormatter.format(overview.dailyCalorieTarget)} kcal"
                }
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        SevenDayCalorieBarChart(
            days = overview.calorieDays,
            targetCalories = overview.dailyCalorieTarget,
            selectedIndex = selectedIndex,
            onSelectDay = onSelectDay
        )
    }
}

@Composable
private fun SevenDayCalorieBarChart(
    days: List<DailyCaloriePoint>,
    targetCalories: Int,
    selectedIndex: Int?,
    onSelectDay: (Int) -> Unit
) {
    val maxCal = max(
        (days.maxOfOrNull { it.calories } ?: 0),
        targetCalories
    ).coerceAtLeast(1000)
    val chartCeiling = (maxCal * 1.15f)
    val targetFraction = (targetCalories / chartCeiling).coerceIn(0f, 1f)
    val targetLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val barColor = MaterialTheme.colorScheme.primary
    val mutedBarColor = MaterialTheme.colorScheme.primaryContainer

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            // Dashed target line
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 18.dp, bottom = 24.dp)
            ) {
                val y = size.height * (1f - targetFraction)
                drawLine(
                    color = targetLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEachIndexed { index, day ->
                    val isSelected = selectedIndex == index
                    val heightFraction = if (day.hasData) {
                        (day.calories / chartCeiling).coerceIn(0.08f, 1f)
                    } else {
                        0.04f
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDay(index) }
                            .padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        // Compact value label above selected bar or latest logged bar
                        val showValueLabel = isSelected || (selectedIndex == null && index == days.lastIndex && day.hasData)
                        Text(
                            text = if (showValueLabel && day.hasData) "${day.calories}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.height(16.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(if (isSelected) 24.dp else 20.dp)
                                    .fillMaxHeight(heightFraction)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(
                                        when {
                                            !day.hasData -> mutedBarColor.copy(alpha = 0.6f)
                                            isSelected -> barColor
                                            else -> barColor.copy(alpha = 0.78f)
                                        }
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = day.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected || index == days.lastIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected || index == days.lastIndex) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightTrendWidgetCard(
    overview: MetricsOverview,
    useImperial: Boolean,
    selectedRange: WeightChartRange,
    selectedWeekIndex: Int?,
    onRangeSelected: (WeightChartRange) -> Unit,
    onSelectWeek: (Int) -> Unit,
    onLogWeight: () -> Unit,
    onEditStartWeight: () -> Unit
) {
    val selectedWeek = selectedWeekIndex?.let { overview.weeklyWeightPoints.getOrNull(it) }
    val deltaKg = overview.totalWeightChangeKg
    val deltaContainer = when {
        abs(deltaKg) < 0.05 -> MaterialTheme.colorScheme.background
        deltaKg < 0 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val deltaTextColor = when {
        abs(deltaKg) < 0.05 -> MaterialTheme.colorScheme.onSurfaceVariant
        deltaKg < 0 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.tertiary
    }

    MetricWidgetCard(
        icon = Icons.AutoMirrored.Outlined.ShowChart,
        iconTint = MaterialTheme.colorScheme.secondary,
        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
        title = "Weight",
        subtitle = "Weekly average trend",
        trailingAction = {
            FilledTonalButton(
                onClick = onLogWeight,
                shape = RoundedCornerShape(999.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Log",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    ) {
        // Start, Current, Total Change strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WeightStatBox(
                label = "Start",
                value = formatWeightValue(overview.startWeightKg, useImperial),
                editable = true,
                onClick = onEditStartWeight,
                modifier = Modifier.weight(1f)
            )
            WeightStatBox(
                label = "Current",
                value = formatWeightValue(overview.currentWeightKg, useImperial),
                modifier = Modifier.weight(1f)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(deltaContainer)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Total Change",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatSignedWeightDelta(deltaKg, useImperial),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = deltaTextColor,
                    maxLines = 1
                )
            }
        }

        // Range selector + selected week pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WeightChartRange.entries.forEach { range ->
                    FilterChip(
                        selected = range == selectedRange,
                        onClick = { onRangeSelected(range) },
                        label = {
                            Text(
                                text = range.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.height(30.dp)
                    )
                }
            }
            if (selectedWeek != null) {
                Text(
                    text = "${selectedWeek.label}: ${formatWeightValue(selectedWeek.averageWeightKg, useImperial)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (overview.weeklyWeightPoints.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No weigh-ins logged in the last ${selectedRange.weeks} weeks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = onLogWeight) {
                        Text("Log Today's Weight")
                    }
                }
            }
        } else {
            WeeklyWeightLineChart(
                points = overview.weeklyWeightPoints,
                useImperial = useImperial,
                selectedIndex = selectedWeekIndex,
                onSelectWeek = onSelectWeek
            )
            if (overview.weeklyWeightPoints.size == 1) {
                Text(
                    text = "Showing your first week's average. Log weigh-ins across upcoming weeks to build your trend line.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeightStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (editable) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun WeeklyWeightLineChart(
    points: List<WeeklyWeightPoint>,
    useImperial: Boolean,
    selectedIndex: Int?,
    onSelectWeek: (Int) -> Unit
) {
    val displayValues = points.map {
        if (useImperial) it.averageWeightKg * LBS_PER_KG else it.averageWeightKg
    }
    val rawMin = displayValues.minOrNull() ?: 0.0
    val rawMax = displayValues.maxOrNull() ?: 0.0
    val padding = max(0.8, (rawMax - rawMin) * 0.25)
    val minAxis = rawMin - padding
    val maxAxis = rawMax + padding
    val axisSpan = (maxAxis - minAxis).coerceAtLeast(1.0)

    val lineColor = MaterialTheme.colorScheme.secondary
    val fillTop = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
    val fillBottom = MaterialTheme.colorScheme.secondary.copy(alpha = 0.0f)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val pointFill = MaterialTheme.colorScheme.surface
    val selectedColor = MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f", maxAxis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = String.format(Locale.US, "%.1f", (minAxis + maxAxis) / 2.0),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = String.format(Locale.US, "%.1f", minAxis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(points) {
                        detectTapGestures { tapOffset ->
                            if (points.isEmpty()) return@detectTapGestures
                            val horizontalPad = 12.dp.toPx()
                            val usableWidth = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
                            val closestIndex = points.indices.minByOrNull { idx ->
                                val x = if (points.size == 1) {
                                    size.width / 2f
                                } else {
                                    horizontalPad + (idx.toFloat() / (points.size - 1)) * usableWidth
                                }
                                abs(tapOffset.x - x)
                            }
                            if (closestIndex != null) {
                                onSelectWeek(closestIndex)
                            }
                        }
                    }
            ) {
                val topPad = 14.dp.toPx()
                val bottomPad = 14.dp.toPx()
                val horizontalPad = 12.dp.toPx()
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val plotWidth = (size.width - horizontalPad * 2f).coerceAtLeast(1f)

                // Subtle horizontal gridlines
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = topPad + plotHeight * fraction
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = displayValues.mapIndexed { index, value ->
                    val x = if (displayValues.size == 1) {
                        size.width / 2f
                    } else {
                        horizontalPad + (index.toFloat() / (displayValues.size - 1)) * plotWidth
                    }
                    val normalized = ((value - minAxis) / axisSpan).toFloat().coerceIn(0f, 1f)
                    val y = topPad + plotHeight * (1f - normalized)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].x, coords[i].y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, topPad + plotHeight)
                        lineTo(coords.first().x, topPad + plotHeight)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(fillTop, fillBottom),
                            startY = topPad,
                            endY = topPad + plotHeight
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Weekly average points
                coords.forEachIndexed { index, center ->
                    val isSelected = selectedIndex == index
                    val radius = if (isSelected) 6.5.dp.toPx() else 5.dp.toPx()
                    drawCircle(
                        color = if (isSelected) selectedColor else pointFill,
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = if (isSelected) selectedColor else lineColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }
        }

        // X-axis week labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 50.dp),
            horizontalArrangement = if (points.size == 1) Arrangement.Center else Arrangement.SpaceBetween
        ) {
            val labelIndices = when {
                points.size <= 4 -> points.indices.toList()
                else -> listOf(0, points.size / 2, points.lastIndex).distinct()
            }
            labelIndices.forEach { idx ->
                Text(
                    text = points[idx].label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedIndex == idx) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun SevenDayProteinWidgetCard(
    overview: MetricsOverview,
    selectedIndex: Int?,
    onSelectDay: (Int) -> Unit,
    onAdjustGoal: () -> Unit
) {
    val selectedDay = selectedIndex?.let { overview.proteinDays.getOrNull(it) }

    MetricWidgetCard(
        icon = Icons.Outlined.FitnessCenter,
        iconTint = MaterialTheme.colorScheme.tertiary,
        iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
        title = "7-Day Protein Goal",
        subtitle = "Daily target: ${overview.dailyProteinTargetGrams}g",
        trailingAction = {
            TextButton(onClick = onAdjustGoal) {
                Text(
                    text = "Adjust",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${overview.proteinGoalMetCount} / 7",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "days met",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selectedDay?.isGoalMet == true) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                }
            ) {
                val pillText = if (selectedDay != null) {
                    val status = if (selectedDay.isGoalMet) "Met" else "Under"
                    "${selectedDay.dayLabel}: ${selectedDay.proteinGrams}g • $status"
                } else {
                    "Avg ${overview.sevenDayAverageProteinGrams}g / day"
                }
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selectedDay?.isGoalMet == true) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        SevenDayProteinGoalChart(
            days = overview.proteinDays,
            targetGrams = overview.dailyProteinTargetGrams,
            selectedIndex = selectedIndex,
            onSelectDay = onSelectDay
        )
    }
}

@Composable
private fun SevenDayProteinGoalChart(
    days: List<DailyProteinPoint>,
    targetGrams: Int,
    selectedIndex: Int?,
    onSelectDay: (Int) -> Unit
) {
    val maxProtein = max(
        days.maxOfOrNull { it.proteinGrams } ?: 0,
        targetGrams
    ).coerceAtLeast(60)
    val chartCeiling = maxProtein * 1.15f
    val targetFraction = (targetGrams / chartCeiling).coerceIn(0f, 1f)
    val goalLineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
    val metColor = MaterialTheme.colorScheme.secondary
    val underColor = MaterialTheme.colorScheme.tertiary
    val emptyColor = MaterialTheme.colorScheme.tertiaryContainer

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
    ) {
        // Dashed protein goal reference line across bar region
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 52.dp)
        ) {
            val y = size.height * (1f - targetFraction)
            drawLine(
                color = goalLineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEachIndexed { index, day ->
                val isSelected = selectedIndex == index
                val heightFraction = if (day.hasData) {
                    (day.proteinGrams / chartCeiling).coerceIn(0.08f, 1f)
                } else {
                    0.05f
                }
                val barFill = when {
                    !day.hasData -> emptyColor.copy(alpha = 0.65f)
                    day.isGoalMet -> if (isSelected) metColor else metColor.copy(alpha = 0.85f)
                    else -> if (isSelected) underColor else underColor.copy(alpha = 0.65f)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDay(index) }
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(if (isSelected) 24.dp else 20.dp)
                                .fillMaxHeight(heightFraction)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(barFill)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Icon(
                        imageVector = if (day.isGoalMet) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.RadioButtonUnchecked
                        },
                        contentDescription = if (day.isGoalMet) {
                            "${day.dayLabel} protein goal met"
                        } else {
                            "${day.dayLabel} protein goal not met"
                        },
                        tint = when {
                            day.isGoalMet -> metColor
                            day.hasData -> underColor.copy(alpha = 0.7f)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = day.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected || index == days.lastIndex) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected || index == days.lastIndex) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWidgetsCard(onCustomize: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "All metric cards are hidden",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Tap Customize to turn on your favorite metric widgets.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(onClick = onCustomize) {
                Text("Customize Widgets")
            }
        }
    }
}

@Composable
private fun WeightEntryDialog(
    state: WeightLogDialogState,
    useImperial: Boolean,
    onWeightChanged: (String) -> Unit,
    onDateChanged: (LocalDate) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val today = LocalDate.now()
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    val unitLabel = if (useImperial) "lbs" else "kg"
    val errorText = state.validationError(useImperial)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (state.isEditingStartWeight) "Edit Start Weight" else "Log Weight")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!state.isEditingStartWeight) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { onDateChanged(state.selectedDate.minusDays(1)) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous day"
                            )
                        }
                        Text(
                            text = when (state.selectedDate) {
                                today -> "Today (${state.selectedDate.format(dateFormatter)})"
                                today.minusDays(1) -> "Yesterday (${state.selectedDate.format(dateFormatter)})"
                                else -> state.selectedDate.format(dateFormatter)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(
                            onClick = { onDateChanged(state.selectedDate.plusDays(1)) },
                            enabled = state.selectedDate.isBefore(today)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next day"
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.weightInput,
                    onValueChange = onWeightChanged,
                    label = { Text("Weight") },
                    suffix = { Text(unitLabel) },
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSave() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ProteinGoalAdjustDialog(
    currentGramsPerKg: Double,
    userWeightKg: Double,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var sliderValue by remember(currentGramsPerKg) {
        mutableFloatStateOf(currentGramsPerKg.toFloat().coerceIn(1.2f, 2.4f))
    }
    val roundedMultiplier = (sliderValue * 10f).roundToInt() / 10.0
    val dailyGrams = (userWeightKg * roundedMultiplier).roundToInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Daily Protein Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set your protein target relative to body weight. This updates both your Metrics tracker and Today dashboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f g / kg", roundedMultiplier),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${dailyGrams}g / day",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 1.2f..2.4f,
                    steps = 11
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(roundedMultiplier) }) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CustomizeMetricsSheetContent(
    preferences: MetricsPreferences,
    onToggleWidget: (MetricWidgetType) -> Unit,
    onMoveWidget: (MetricWidgetType, Boolean) -> Unit,
    onToggleWeightUnit: () -> Unit,
    onWeightRangeSelected: (WeightChartRange) -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Customize Metrics",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Reorder or toggle which widget cards appear on your Metrics page.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                preferences.widgetOrder.forEachIndexed { index, widget ->
                    val isVisible = widget !in preferences.hiddenWidgets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = widget.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = widget.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onMoveWidget(widget, true) },
                            enabled = index > 0
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowUp,
                                contentDescription = "Move ${widget.title} up"
                            )
                        }
                        IconButton(
                            onClick = { onMoveWidget(widget, false) },
                            enabled = index < preferences.widgetOrder.lastIndex
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Move ${widget.title} down"
                            )
                        }
                        Switch(
                            checked = isVisible,
                            onCheckedChange = { onToggleWidget(widget) }
                        )
                    }
                    if (index < preferences.widgetOrder.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // Display units & range quick settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Weight Units",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferences.useImperialWeight,
                    onClick = { if (!preferences.useImperialWeight) onToggleWeightUnit() },
                    label = { Text("lbs") }
                )
                FilterChip(
                    selected = !preferences.useImperialWeight,
                    onClick = { if (preferences.useImperialWeight) onToggleWeightUnit() },
                    label = { Text("kg") }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Weight Window",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeightChartRange.entries.forEach { range ->
                    FilterChip(
                        selected = preferences.weightChartRange == range,
                        onClick = { onWeightRangeSelected(range) },
                        label = { Text(range.label) }
                    )
                }
            }
        }

        Button(
            onClick = onDone,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Done", fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun sampleMetricsOverview(): MetricsOverview {
    val today = LocalDate.of(2026, 12, 14)
    val calorieValues = listOf(1820, 1940, 1790, 1860, 2010, 1740, 1850)
    val proteinValues = listOf(108, 112, 92, 105, 116, 88, 104)
    val days = (6L downTo 0L).map { today.minusDays(it) }
    val labels = listOf("Tue", "Wed", "Thu", "Fri", "Sat", "Sun", "Today")

    return MetricsOverview(
        calorieDays = days.mapIndexed { i, date ->
            DailyCaloriePoint(date, labels[i], calorieValues[i], 1880)
        },
        sevenDayAverageCalories = calorieValues.average().roundToInt(),
        calorieLoggedDaysCount = 7,
        dailyCalorieTarget = 1880,
        startWeightKg = 65.5,
        currentWeightKg = 63.8,
        totalWeightChangeKg = -1.7,
        weeklyWeightPoints = listOf(
            WeeklyWeightPoint(today.minusWeeks(4), "Nov 16", 65.4, 4),
            WeeklyWeightPoint(today.minusWeeks(3), "Nov 23", 65.0, 5),
            WeeklyWeightPoint(today.minusWeeks(2), "Nov 30", 64.6, 4),
            WeeklyWeightPoint(today.minusWeeks(1), "Dec 7", 64.1, 6),
            WeeklyWeightPoint(today, "Dec 14", 63.8, 3)
        ),
        proteinDays = days.mapIndexed { i, date ->
            DailyProteinPoint(date, labels[i], proteinValues[i], 103)
        },
        proteinGoalMetCount = 5,
        dailyProteinTargetGrams = 103,
        sevenDayAverageProteinGrams = proteinValues.average().roundToInt()
    )
}

@Preview(name = "Metrics Tab - Calories & Weight", showSystemUi = true)
@Composable
private fun MetricsScreenPreview() {
    LadybugTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            MetricsContent(
                state = MetricsUiState(
                    overview = sampleMetricsOverview(),
                    preferences = MetricsPreferences()
                ),
                onSelectCalorieDay = {},
                onSelectWeightWeek = {},
                onSelectProteinDay = {},
                onToggleWeightUnit = {},
                onWeightRangeSelected = {},
                onOpenLogWeight = {},
                onOpenEditStartWeight = {},
                onDismissWeightDialog = {},
                onWeightInputChanged = {},
                onWeightDateChanged = {},
                onSaveWeight = {},
                onOpenCustomizeSheet = {},
                onDismissCustomizeSheet = {},
                onToggleWidgetVisibility = {},
                onMoveWidget = { _, _ -> },
                onOpenProteinAdjust = {},
                onDismissProteinAdjust = {},
                onSaveProteinGramsPerKg = {}
            )
        }
    }
}

@Preview(name = "7-Day Protein Goal Card")
@Composable
private fun SevenDayProteinWidgetPreview() {
    LadybugTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(16.dp)) {
                SevenDayProteinWidgetCard(
                    overview = sampleMetricsOverview(),
                    selectedIndex = 4,
                    onSelectDay = {},
                    onAdjustGoal = {}
                )
            }
        }
    }
}

@Preview(name = "Customize Metrics Sheet")
@Composable
private fun CustomizeMetricsSheetPreview() {
    LadybugTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CustomizeMetricsSheetContent(
                preferences = MetricsPreferences(),
                onToggleWidget = {},
                onMoveWidget = { _, _ -> },
                onToggleWeightUnit = {},
                onWeightRangeSelected = {},
                onDone = {}
            )
        }
    }
}
