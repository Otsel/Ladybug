package com.ellellsee.ladybug.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.DailyLog
import com.ellellsee.ladybug.domain.model.MacroTargets
import com.ellellsee.ladybug.domain.model.MealEntry
import com.ellellsee.ladybug.ui.cycle.visualStyle
import com.ellellsee.ladybug.ui.theme.LadybugTheme
import com.ellellsee.ladybug.ui.theme.LocalLadybugDarkTheme
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DashboardContent(
        state = state,
        onPhaseSelected = viewModel::onPhaseSelected,
        onLutealMaintenanceToggled = viewModel::onLutealMaintenanceToggled,
        onOpenWeighInDialog = viewModel::onOpenWeighInDialog,
        onDismissWeighInDialog = viewModel::onDismissWeighInDialog,
        onWeighInInputChanged = viewModel::onWeighInInputChanged,
        onSaveTodayWeighIn = viewModel::onSaveTodayWeighIn,
        onOpenQuickLogMeal = viewModel::onOpenQuickLogMeal,
        onEditMeal = viewModel::onEditMeal,
        onRequestDeleteMeal = viewModel::onRequestDeleteMeal,
        onDismissMealEditor = viewModel::onDismissMealEditor,
        onMealNameChanged = viewModel::onMealNameChanged,
        onMealProteinChanged = viewModel::onMealProteinChanged,
        onMealCarbsChanged = viewModel::onMealCarbsChanged,
        onMealFatChanged = viewModel::onMealFatChanged,
        onSaveMeal = viewModel::onSaveMeal,
        onDismissDeleteMeal = viewModel::onDismissDeleteMeal,
        onConfirmDeleteMeal = viewModel::onConfirmDeleteMeal,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun DashboardContent(
    state: DashboardUiState,
    onPhaseSelected: (CyclePhase) -> Unit,
    onLutealMaintenanceToggled: (Boolean) -> Unit,
    onOpenWeighInDialog: () -> Unit,
    onDismissWeighInDialog: () -> Unit,
    onWeighInInputChanged: (String) -> Unit,
    onSaveTodayWeighIn: () -> Unit,
    onOpenQuickLogMeal: () -> Unit,
    onEditMeal: (MealEntry) -> Unit,
    onRequestDeleteMeal: (MealEntry) -> Unit,
    onDismissMealEditor: () -> Unit,
    onMealNameChanged: (String) -> Unit,
    onMealProteinChanged: (String) -> Unit,
    onMealCarbsChanged: (String) -> Unit,
    onMealFatChanged: (String) -> Unit,
    onSaveMeal: () -> Unit,
    onDismissDeleteMeal: () -> Unit,
    onConfirmDeleteMeal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targets = state.macroTargets
    val numberFormatter = NumberFormat.getIntegerInstance(Locale.US)
    val darkTheme = LocalLadybugDarkTheme.current
    var showPhaseGuide by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Daily Weigh-In Prompt Tile (shown until user logs a weight today)
        AnimatedVisibility(visible = state.needsTodayWeighIn) {
            DailyWeighInPromptCard(onWeighInClick = onOpenWeighInDialog)
        }

        // Cycle Phase Selector
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Current Phase",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        CyclePhase.MENSTRUAL,
                        CyclePhase.FOLLICULAR,
                        CyclePhase.OVULATORY,
                        CyclePhase.LUTEAL
                    ).forEach { phase ->
                        FilterChip(
                            selected = state.selectedPhase == phase,
                            onClick = { onPhaseSelected(phase) },
                            label = { Text(phase.displayName) }
                        )
                    }
                }
                Text(
                    text = state.selectedPhase.guidanceSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val phaseStyle = state.selectedPhase.visualStyle(darkTheme)
                TextButton(
                    onClick = { showPhaseGuide = true },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "Learn More",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = phaseStyle.accent
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = phaseStyle.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Luteal Maintenance Toggle
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (targets?.isAdaptiveMaintenanceActive == true) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Luteal Maintenance Mode",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Temporarily pause your deficit during the luteal phase to support recovery and energy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.userProfile.phasePreferences.enableLutealMaintenance,
                    onCheckedChange = onLutealMaintenanceToggled
                )
            }
        }

        // Daily Macro & Calorie Card
        if (targets != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${numberFormatter.format(state.todayLog.caloriesConsumed)} / ${numberFormatter.format(targets.calories)} kcal",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = targets.adjustmentReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    MacroProgressRow(
                        label = "Protein",
                        consumed = state.todayLog.proteinGrams,
                        target = targets.proteinGrams
                    )
                    MacroProgressRow(
                        label = "Carbs",
                        consumed = state.todayLog.carbsGrams,
                        target = targets.carbsGrams
                    )
                    MacroProgressRow(
                        label = "Fats",
                        consumed = state.todayLog.fatGrams,
                        target = targets.fatGrams
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onOpenQuickLogMeal,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Quick Log Meal")
                    }
                }
            }
        }

        // Today's Meal Catalog
        MealCatalogCard(
            meals = state.todayMeals,
            onEditMeal = onEditMeal,
            onDeleteMeal = onRequestDeleteMeal
        )
    }

    // Quick Log / Edit Meal Modal Sheet
    val editorState = state.mealEditor
    if (editorState != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissMealEditor,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            MealEditorSheetContent(
                state = editorState,
                onNameChanged = onMealNameChanged,
                onProteinChanged = onMealProteinChanged,
                onCarbsChanged = onMealCarbsChanged,
                onFatChanged = onMealFatChanged,
                onSave = onSaveMeal,
                onCancel = onDismissMealEditor
            )
        }
    }

    // Cycle Phase Learn More Guide Sheet
    if (showPhaseGuide) {
        CyclePhaseGuideSheet(
            initialPhase = state.selectedPhase,
            onDismiss = { showPhaseGuide = false }
        )
    }

    // Daily Weigh-In Dialog
    val weighInDialog = state.weighInDialog
    if (weighInDialog != null) {
        DailyWeighInDialog(
            state = weighInDialog,
            useImperial = state.useImperialWeight,
            onWeightChanged = onWeighInInputChanged,
            onSave = onSaveTodayWeighIn,
            onDismiss = onDismissWeighInDialog
        )
    }

    // Delete Confirmation Dialog
    val pendingDelete = state.mealPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = onDismissDeleteMeal,
            title = { Text("Delete meal?") },
            text = {
                Text(
                    "Remove \"${pendingDelete.name}\" (${numberFormatter.format(pendingDelete.calories)} kcal) from today's log?"
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteMeal) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteMeal) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DailyWeighInPromptCard(
    onWeighInClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.MonitorWeight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Daily Weigh-In",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "You haven't weighed in yet today. Log it to update your weekly trend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onWeighInClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(
                    text = "Weigh In",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DailyWeighInDialog(
    state: DailyWeighInDialogState,
    useImperial: Boolean,
    onWeightChanged: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val unitLabel = if (useImperial) "lbs" else "kg"
    val errorText = state.validationError(useImperial)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Today's Weigh-In") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your current scale weight. Weekly averages smooth out normal day-to-day shifts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
private fun MealCatalogCard(
    meals: List<MealEntry>,
    onEditMeal: (MealEntry) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit
) {
    val numberFormatter = NumberFormat.getIntegerInstance(Locale.US)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Meals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    val countText = when (meals.size) {
                        1 -> "1 item"
                        else -> "${meals.size} items"
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (meals.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "No meals logged yet today. Tap Quick Log Meal above to calculate calories from your macros.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    meals.forEachIndexed { index, meal ->
                        MealCatalogItemRow(
                            meal = meal,
                            formattedCalories = numberFormatter.format(meal.calories),
                            onEdit = { onEditMeal(meal) },
                            onDelete = { onDeleteMeal(meal) }
                        )
                        if (index < meals.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MealCatalogItemRow(
    meal: MealEntry,
    formattedCalories: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = meal.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "$formattedCalories kcal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "${meal.proteinGrams}g P  •  ${meal.carbsGrams}g C  •  ${meal.fatGrams}g F",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit ${meal.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Delete ${meal.name}",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun MealEditorSheetContent(
    state: MealEditorState,
    onNameChanged: (String) -> Unit,
    onProteinChanged: (String) -> Unit,
    onCarbsChanged: (String) -> Unit,
    onFatChanged: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val numberFormatter = NumberFormat.getIntegerInstance(Locale.US)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = if (state.isEditing) "Edit Meal" else "Quick Log Meal",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        OutlinedTextField(
            value = state.nameInput,
            onValueChange = onNameChanged,
            label = { Text("Meal Name (optional)") },
            placeholder = { Text("e.g. Greek Yogurt Bowl") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Macro gram inputs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MacroGramField(
                label = "Protein",
                rateHint = "4 kcal/g",
                value = state.proteinInput,
                onValueChange = onProteinChanged,
                isError = state.validationError != null,
                imeAction = ImeAction.Next,
                onImeAction = { focusManager.moveFocus(FocusDirection.Right) },
                modifier = Modifier.weight(1f)
            )
            MacroGramField(
                label = "Carbs",
                rateHint = "4 kcal/g",
                value = state.carbsInput,
                onValueChange = onCarbsChanged,
                isError = state.validationError != null,
                imeAction = ImeAction.Next,
                onImeAction = { focusManager.moveFocus(FocusDirection.Right) },
                modifier = Modifier.weight(1f)
            )
            MacroGramField(
                label = "Fat",
                rateHint = "9 kcal/g",
                value = state.fatInput,
                onValueChange = onFatChanged,
                isError = state.validationError != null,
                imeAction = ImeAction.Done,
                onImeAction = {
                    focusManager.clearFocus()
                    onSave()
                },
                modifier = Modifier.weight(1f)
            )
        }

        state.validationError?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        // Live Calorie Calculator Summary Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Calculated Calories",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "P ${state.proteinCalories}  •  C ${state.carbsCalories}  •  F ${state.fatCalories} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${numberFormatter.format(state.calculatedCalories)} kcal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSave()
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .weight(2f)
                    .height(48.dp)
            ) {
                Text(
                    text = if (state.isEditing) "Save Changes" else "Add Meal",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MacroGramField(
    label: String,
    rateHint: String,
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text("0") },
            suffix = { Text("g") },
            isError = isError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onNext = { onImeAction() },
                onDone = { onImeAction() }
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = rateHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

@Composable
private fun MacroProgressRow(
    label: String,
    consumed: Int,
    target: Int
) {
    val progress = if (target > 0) (consumed.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${consumed}g / ${target}g",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(name = "Dashboard With Meal Catalog", showSystemUi = true)
@Composable
private fun DashboardWithMealsPreview() {
    val today = LocalDate.of(2026, 12, 14)
    val sampleMeals = listOf(
        MealEntry(
            id = 2,
            date = today,
            name = "Grilled Salmon Bowl",
            proteinGrams = 38,
            carbsGrams = 46,
            fatGrams = 18
        ),
        MealEntry(
            id = 1,
            date = today,
            name = "Greek Yogurt & Berries",
            proteinGrams = 24,
            carbsGrams = 32,
            fatGrams = 6
        )
    )
    LadybugTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DashboardContent(
                state = DashboardUiState(
                    todayLog = DailyLog(
                        date = today,
                        caloriesConsumed = sampleMeals.sumOf { it.calories },
                        proteinGrams = sampleMeals.sumOf { it.proteinGrams },
                        carbsGrams = sampleMeals.sumOf { it.carbsGrams },
                        fatGrams = sampleMeals.sumOf { it.fatGrams }
                    ),
                    todayMeals = sampleMeals,
                    macroTargets = MacroTargets(
                        calories = 1882,
                        proteinGrams = 103,
                        carbsGrams = 238,
                        fatGrams = 56,
                        estimatedMaintenanceCalories = 2132,
                        activePhase = CyclePhase.FOLLICULAR,
                        isAdaptiveMaintenanceActive = false,
                        adjustmentReason = "Lose 0.5 lb per week target (Follicular phase)."
                    )
                ),
                onPhaseSelected = {},
                onLutealMaintenanceToggled = {},
                onOpenWeighInDialog = {},
                onDismissWeighInDialog = {},
                onWeighInInputChanged = {},
                onSaveTodayWeighIn = {},
                onOpenQuickLogMeal = {},
                onEditMeal = {},
                onRequestDeleteMeal = {},
                onDismissMealEditor = {},
                onMealNameChanged = {},
                onMealProteinChanged = {},
                onMealCarbsChanged = {},
                onMealFatChanged = {},
                onSaveMeal = {},
                onDismissDeleteMeal = {},
                onConfirmDeleteMeal = {}
            )
        }
    }
}

@Preview(name = "Quick Log Meal Calculator")
@Composable
private fun QuickLogMealCalculatorPreview() {
    LadybugTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            MealEditorSheetContent(
                state = MealEditorState(
                    nameInput = "Avocado Chicken Wrap",
                    proteinInput = "34",
                    carbsInput = "40",
                    fatInput = "16"
                ),
                onNameChanged = {},
                onProteinChanged = {},
                onCarbsChanged = {},
                onFatChanged = {},
                onSave = {},
                onCancel = {}
            )
        }
    }
}

@Preview(name = "Today's Meal Catalog")
@Composable
private fun MealCatalogCardPreview() {
    val today = LocalDate.of(2026, 12, 14)
    LadybugTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            MealCatalogCard(
                meals = listOf(
                    MealEntry(
                        id = 2,
                        date = today,
                        name = "Grilled Salmon Bowl",
                        proteinGrams = 38,
                        carbsGrams = 46,
                        fatGrams = 18
                    ),
                    MealEntry(
                        id = 1,
                        date = today,
                        name = "Greek Yogurt & Berries",
                        proteinGrams = 24,
                        carbsGrams = 32,
                        fatGrams = 6
                    )
                ),
                onEditMeal = {},
                onDeleteMeal = {}
            )
        }
    }
}
