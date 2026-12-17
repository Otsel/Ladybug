package com.ellellsee.ladybug.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.MacroTargets
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightGoal
import com.ellellsee.ladybug.ui.onboarding.MeasurementSystem
import com.ellellsee.ladybug.ui.theme.LadybugTheme
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadCurrentProfile()
    }

    LaunchedEffect(state.didSaveSuccessfully) {
        if (state.didSaveSuccessfully) {
            viewModel.onSaveHandled()
            onBack()
        }
    }

    ProfileScreen(
        state = state,
        onBack = onBack,
        onMeasurementSystemChanged = viewModel::onMeasurementSystemChanged,
        onAgeChanged = viewModel::onAgeChanged,
        onHeightFeetChanged = viewModel::onHeightFeetChanged,
        onHeightInchesChanged = viewModel::onHeightInchesChanged,
        onHeightCmChanged = viewModel::onHeightCmChanged,
        onWeightChanged = viewModel::onWeightChanged,
        onActivityLevelSelected = viewModel::onActivityLevelSelected,
        onGoalSelected = viewModel::onGoalSelected,
        onSaveChanges = viewModel::onSaveChanges,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onMeasurementSystemChanged: (MeasurementSystem) -> Unit,
    onAgeChanged: (String) -> Unit,
    onHeightFeetChanged: (String) -> Unit,
    onHeightInchesChanged: (String) -> Unit,
    onHeightCmChanged: (String) -> Unit,
    onWeightChanged: (String) -> Unit,
    onActivityLevelSelected: (ActivityLevel) -> Unit,
    onGoalSelected: (WeightGoal) -> Unit,
    onSaveChanges: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = !state.isSaving) {
        onBack()
    }

    val focusManager = LocalFocusManager.current
    val numberFormatter = NumberFormat.getIntegerInstance(Locale.US)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !state.isSaving
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onSaveChanges()
                        },
                        enabled = state.isLoaded && state.hasUnsavedChanges && !state.isSaving,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(50.dp)
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = if (state.hasUnsavedChanges) "Save Changes" else "Up to Date",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Calculated Target Preview
            state.previewTargets?.let { targets ->
                ProfileBudgetPreviewCard(
                    targets = targets,
                    selectedGoal = state.selectedGoal,
                    numberFormatter = numberFormatter
                )
            }

            // Body Metrics Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Your Metrics",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        MeasurementSystem.entries.forEachIndexed { index, system ->
                            SegmentedButton(
                                selected = state.measurementSystem == system,
                                onClick = { onMeasurementSystemChanged(system) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = MeasurementSystem.entries.size
                                ),
                                label = { Text(system.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.ageInput,
                        onValueChange = onAgeChanged,
                        label = { Text("Age") },
                        suffix = { Text("years") },
                        isError = state.ageError != null,
                        supportingText = state.ageError?.let { { Text(it) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.measurementSystem == MeasurementSystem.IMPERIAL) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.heightFeetInput,
                                    onValueChange = onHeightFeetChanged,
                                    label = { Text("Height (ft)") },
                                    suffix = { Text("ft") },
                                    isError = state.heightError != null,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Right) }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = state.heightInchesInput,
                                    onValueChange = onHeightInchesChanged,
                                    label = { Text("Inches") },
                                    suffix = { Text("in") },
                                    isError = state.heightError != null,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            state.heightError?.let { error ->
                                Text(
                                    text = error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(start = 16.dp)
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = state.heightCmInput,
                            onValueChange = onHeightCmChanged,
                            label = { Text("Height") },
                            suffix = { Text("cm") },
                            isError = state.heightError != null,
                            supportingText = state.heightError?.let { { Text(it) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val weightUnit = if (state.measurementSystem == MeasurementSystem.IMPERIAL) "lbs" else "kg"
                    OutlinedTextField(
                        value = state.weightInput,
                        onValueChange = onWeightChanged,
                        label = { Text("Current Weight") },
                        suffix = { Text(weightUnit) },
                        isError = state.weightError != null,
                        supportingText = state.weightError?.let { { Text(it) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Activity Level",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ActivityLevel.entries.forEach { level ->
                                FilterChip(
                                    selected = state.selectedActivityLevel == level,
                                    onClick = { onActivityLevelSelected(level) },
                                    label = { Text(level.label) }
                                )
                            }
                        }
                    }
                }
            }

            // Current Goal Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Current Goal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Adjusting your goal updates your daily calorie target immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    WeightGoal.entries.forEach { goal ->
                        ProfileGoalRow(
                            goal = goal,
                            selected = goal == state.selectedGoal,
                            onClick = { onGoalSelected(goal) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ProfileBudgetPreviewCard(
    targets: MacroTargets,
    selectedGoal: WeightGoal,
    numberFormatter: NumberFormat
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Daily Target Budget",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = numberFormatter.format(targets.calories),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "kcal / day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = selectedGoal.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = "Estimated maintenance: ${numberFormatter.format(targets.estimatedMaintenanceCalories)} kcal / day",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileMacroPill(
                    label = "Protein",
                    grams = targets.proteinGrams,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                ProfileMacroPill(
                    label = "Carbs",
                    grams = targets.carbsGrams,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                ProfileMacroPill(
                    label = "Fats",
                    grams = targets.fatGrams,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ProfileMacroPill(
    label: String,
    grams: Int,
    containerColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${grams}g",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileGoalRow(
    goal: WeightGoal,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.background
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    }
    val deltaLabel = when {
        goal.dailyCalorieDelta > 0 -> "+${goal.dailyCalorieDelta} kcal"
        goal.dailyCalorieDelta < 0 -> "${goal.dailyCalorieDelta} kcal"
        else -> "0 kcal"
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = goal.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = deltaLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Preview(name = "Profile Screen", showSystemUi = true)
@Composable
private fun ProfileScreenPreview() {
    val sampleProfile = UserProfile(
        ageYears = 29,
        heightCm = 165.1,
        weightKg = 64.4,
        activityLevel = ActivityLevel.MODERATELY_ACTIVE,
        primaryGoal = WeightGoal.LOSE_HALF_LB.primaryGoal,
        weightGoal = WeightGoal.LOSE_HALF_LB
    )
    LadybugTheme {
        ProfileScreen(
            state = ProfileUiState.fromUserProfile(sampleProfile, useImperial = true).copy(
                previewTargets = MacroTargets(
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
            onBack = {},
            onMeasurementSystemChanged = {},
            onAgeChanged = {},
            onHeightFeetChanged = {},
            onHeightInchesChanged = {},
            onHeightCmChanged = {},
            onWeightChanged = {},
            onActivityLevelSelected = {},
            onGoalSelected = {},
            onSaveChanges = {}
        )
    }
}
