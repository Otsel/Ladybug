package com.ellellsee.ladybug.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ellellsee.ladybug.R
import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.MacroTargets
import com.ellellsee.ladybug.domain.model.WeightGoal
import com.ellellsee.ladybug.ui.theme.LadybugTheme
import java.text.NumberFormat
import java.util.Locale

@Composable
fun OnboardingRoute(
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    OnboardingScreen(
        state = state,
        onGetStarted = viewModel::onGetStarted,
        onContinueFromAbout = viewModel::onContinueFromAbout,
        onMeasurementSystemChanged = viewModel::onMeasurementSystemChanged,
        onAgeChanged = viewModel::onAgeChanged,
        onHeightFeetChanged = viewModel::onHeightFeetChanged,
        onHeightInchesChanged = viewModel::onHeightInchesChanged,
        onHeightCmChanged = viewModel::onHeightCmChanged,
        onWeightChanged = viewModel::onWeightChanged,
        onContinueFromMetrics = viewModel::onContinueFromMetrics,
        onActivityLevelSelected = viewModel::onActivityLevelSelected,
        onContinueFromActivity = viewModel::onContinueFromActivity,
        onGoalSelected = viewModel::onGoalSelected,
        onCalculateBudget = viewModel::onCalculateBudget,
        onBack = viewModel::onBack,
        onFinishOnboarding = viewModel::onFinishOnboarding,
        modifier = modifier
    )
}

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onGetStarted: () -> Unit,
    onContinueFromAbout: () -> Unit,
    onMeasurementSystemChanged: (MeasurementSystem) -> Unit,
    onAgeChanged: (String) -> Unit,
    onHeightFeetChanged: (String) -> Unit,
    onHeightInchesChanged: (String) -> Unit,
    onHeightCmChanged: (String) -> Unit,
    onWeightChanged: (String) -> Unit,
    onContinueFromMetrics: () -> Unit,
    onActivityLevelSelected: (ActivityLevel) -> Unit,
    onContinueFromActivity: () -> Unit,
    onGoalSelected: (WeightGoal) -> Unit,
    onCalculateBudget: () -> Unit,
    onBack: () -> Unit,
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = state.currentStep != OnboardingStep.WELCOME && !state.isSaving) {
        onBack()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (state.currentStep != OnboardingStep.WELCOME) {
                OnboardingTopBar(
                    step = state.currentStep,
                    onBack = onBack,
                    backEnabled = !state.isSaving
                )
            }

            AnimatedContent(
                targetState = state.currentStep,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val slideIn = slideInHorizontally(
                        animationSpec = tween(260),
                        initialOffsetX = { width -> if (forward) width / 3 else -width / 3 }
                    ) + fadeIn(animationSpec = tween(220))
                    val slideOut = slideOutHorizontally(
                        animationSpec = tween(220),
                        targetOffsetX = { width -> if (forward) -width / 4 else width / 4 }
                    ) + fadeOut(animationSpec = tween(180))
                    slideIn togetherWith slideOut
                },
                label = "onboarding_step_transition",
                modifier = Modifier.weight(1f)
            ) { step ->
                when (step) {
                    OnboardingStep.WELCOME -> WelcomeStep(
                        onGetStarted = onGetStarted
                    )
                    OnboardingStep.ABOUT -> AboutLadybugStep(
                        onContinue = onContinueFromAbout
                    )
                    OnboardingStep.METRICS -> BodyMetricsStep(
                        state = state,
                        onMeasurementSystemChanged = onMeasurementSystemChanged,
                        onAgeChanged = onAgeChanged,
                        onHeightFeetChanged = onHeightFeetChanged,
                        onHeightInchesChanged = onHeightInchesChanged,
                        onHeightCmChanged = onHeightCmChanged,
                        onWeightChanged = onWeightChanged,
                        onContinue = onContinueFromMetrics
                    )
                    OnboardingStep.ACTIVITY -> ActivityLevelStep(
                        selectedLevel = state.selectedActivityLevel,
                        onLevelSelected = onActivityLevelSelected,
                        onContinue = onContinueFromActivity
                    )
                    OnboardingStep.GOALS -> GoalSelectionStep(
                        selectedGoal = state.selectedGoal,
                        onGoalSelected = onGoalSelected,
                        onCalculateBudget = onCalculateBudget
                    )
                    OnboardingStep.SUMMARY -> CalorieBudgetSummaryStep(
                        selectedGoal = state.selectedGoal,
                        targets = state.calculatedTargets,
                        isSaving = state.isSaving,
                        onFinish = onFinishOnboarding
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingTopBar(
    step: OnboardingStep,
    onBack: () -> Unit,
    backEnabled: Boolean
) {
    val progress = when (step) {
        OnboardingStep.WELCOME -> 0f
        OnboardingStep.ABOUT -> 0.20f
        OnboardingStep.METRICS -> 0.40f
        OnboardingStep.ACTIVITY -> 0.60f
        OnboardingStep.GOALS -> 0.80f
        OnboardingStep.SUMMARY -> 1.0f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            enabled = backEnabled
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .weight(1f)
                .padding(end = 24.dp)
                .height(6.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer,
            drawStopIndicator = {}
        )
    }
}

@Composable
private fun LadybugBrandArt(
    medallionSize: Dp,
    modifier: Modifier = Modifier
) {
    val iconCream = colorResource(id = R.color.ic_launcher_background)
    Box(
        modifier = modifier
            .size(medallionSize + 24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(medallionSize)
                .clip(CircleShape)
                .background(iconCream)
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.mipmap.ic_launcher_foreground),
                contentDescription = "Ladybug emblem",
                contentScale = ContentScale.Crop,
                modifier = Modifier.requiredSize(medallionSize * 1.42f)
            )
        }
    }
}

@Composable
private fun WelcomeStep(
    onGetStarted: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(1f))

        LadybugBrandArt(medallionSize = 184.dp)

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Welcome to Ladybug",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Cycle-aware nutrition and calm daily guidance, thoughtfully built around your rhythm.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.weight(1.2f))

        PrimaryOnboardingButton(
            text = "Get Started",
            onClick = onGetStarted
        )
    }
}

@Composable
private fun AboutLadybugStep(
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nutrition that works with your body",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "Your energy and hunger naturally shift across the month. Ladybug pairs personalized macro targets with hormone-aware flexibility.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            FeatureHighlightCard(
                icon = Icons.Outlined.CalendarMonth,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Cycle-Aware Daily Targets",
                description = "Switch to Luteal Maintenance or recovery days when your body needs extra fuel—while protecting protein and healthy fats."
            )

            FeatureHighlightCard(
                icon = Icons.AutoMirrored.Outlined.ShowChart,
                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.secondary,
                title = "Calm, Signal-First Trends",
                description = "Track steady progress with rolling averages and same-phase comparisons instead of noisy daily fluctuations."
            )

            FeatureHighlightCard(
                icon = Icons.Outlined.Lock,
                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.tertiary,
                title = "Local-First Privacy",
                description = "Your body metrics, cycle phases, and nutrition logs stay stored privately on your device by default."
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        PrimaryOnboardingButton(
            text = "Continue",
            onClick = onContinue
        )
    }
}

@Composable
private fun FeatureHighlightCard(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    description: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BodyMetricsStep(
    state: OnboardingUiState,
    onMeasurementSystemChanged: (MeasurementSystem) -> Unit,
    onAgeChanged: (String) -> Unit,
    onHeightFeetChanged: (String) -> Unit,
    onHeightInchesChanged: (String) -> Unit,
    onHeightCmChanged: (String) -> Unit,
    onWeightChanged: (String) -> Unit,
    onContinue: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Tell us about you",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "We use your age, height, and weight to estimate your baseline daily energy needs.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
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

            // Age field
            OutlinedTextField(
                value = state.ageInput,
                onValueChange = onAgeChanged,
                label = { Text("Age") },
                placeholder = { Text("e.g. 29") },
                suffix = { Text("years") },
                isError = state.ageError != null,
                supportingText = state.ageError?.let { error -> { Text(error) } },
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

            // Height field(s)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Height",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (state.measurementSystem == MeasurementSystem.IMPERIAL) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.heightFeetInput,
                            onValueChange = onHeightFeetChanged,
                            label = { Text("Feet") },
                            placeholder = { Text("5") },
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
                            placeholder = { Text("5") },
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
                } else {
                    OutlinedTextField(
                        value = state.heightCmInput,
                        onValueChange = onHeightCmChanged,
                        label = { Text("Height") },
                        placeholder = { Text("e.g. 165") },
                        suffix = { Text("cm") },
                        isError = state.heightError != null,
                        supportingText = state.heightError?.let { error -> { Text(error) } },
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
            }

            // Weight field
            val weightUnit = if (state.measurementSystem == MeasurementSystem.IMPERIAL) "lbs" else "kg"
            val weightPlaceholder = if (state.measurementSystem == MeasurementSystem.IMPERIAL) "e.g. 142" else "e.g. 64.5"
            OutlinedTextField(
                value = state.weightInput,
                onValueChange = onWeightChanged,
                label = { Text("Current Weight") },
                placeholder = { Text(weightPlaceholder) },
                suffix = { Text(weightUnit) },
                isError = state.weightError != null,
                supportingText = state.weightError?.let { error -> { Text(error) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onContinue()
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        PrimaryOnboardingButton(
            text = "Continue",
            onClick = {
                focusManager.clearFocus()
                onContinue()
            }
        )
    }
}

@Composable
private fun ActivityLevelStep(
    selectedLevel: ActivityLevel,
    onLevelSelected: (ActivityLevel) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "How active are you?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "Your typical weekly movement helps us estimate your daily energy expenditure accurately.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            ActivityLevel.entries.forEach { level ->
                val selected = level == selectedLevel
                Card(
                    onClick = { onLevelSelected(level) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selected) {
                                Icons.Outlined.CheckCircle
                            } else {
                                Icons.Outlined.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = level.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = level.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        PrimaryOnboardingButton(
            text = "Continue",
            onClick = onContinue
        )
    }
}

@Composable
private fun GoalSelectionStep(
    selectedGoal: WeightGoal,
    onGoalSelected: (WeightGoal) -> Unit,
    onCalculateBudget: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "What's your goal?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "Pick a pace that feels sustainable. You can adjust your goal or pause deficits anytime.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            WeightGoal.entries.forEach { goal ->
                GoalOptionCard(
                    goal = goal,
                    selected = goal == selectedGoal,
                    onClick = { onGoalSelected(goal) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        PrimaryOnboardingButton(
            text = "Calculate My Budget",
            onClick = onCalculateBudget
        )
    }
}

@Composable
private fun GoalOptionCard(
    goal: WeightGoal,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    val deltaLabel = when {
        goal.dailyCalorieDelta > 0 -> "+${goal.dailyCalorieDelta} kcal"
        goal.dailyCalorieDelta < 0 -> "${goal.dailyCalorieDelta} kcal"
        else -> "0 kcal"
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.displayName,
                    style = MaterialTheme.typography.titleMedium,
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
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.background
                }
            ) {
                Text(
                    text = deltaLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CalorieBudgetSummaryStep(
    selectedGoal: WeightGoal,
    targets: MacroTargets?,
    isSaving: Boolean,
    onFinish: () -> Unit
) {
    val numberFormatter = NumberFormat.getIntegerInstance(Locale.US)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LadybugBrandArt(medallionSize = 60.dp)

            Text(
                text = "Your daily calorie budget",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Based on your body metrics and goal to ${selectedGoal.displayName.lowercase(Locale.US)}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (targets != null) {
                val rawUnclampedTarget = targets.estimatedMaintenanceCalories + selectedGoal.dailyCalorieDelta
                val floorApplied = rawUnclampedTarget < targets.calories
                val deltaText = when {
                    selectedGoal.dailyCalorieDelta > 0 -> "+${selectedGoal.dailyCalorieDelta} kcal / day"
                    selectedGoal.dailyCalorieDelta < 0 -> "${selectedGoal.dailyCalorieDelta} kcal / day"
                    else -> "0 kcal / day"
                }

                // Hero Calorie Budget Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = selectedGoal.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = numberFormatter.format(targets.calories),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = "calories per day",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.primaryContainer)
                        Spacer(modifier = Modifier.height(12.dp))

                        BudgetDetailRow(
                            label = "Estimated maintenance",
                            value = "${numberFormatter.format(targets.estimatedMaintenanceCalories)} kcal / day"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        BudgetDetailRow(
                            label = "Goal adjustment",
                            value = deltaText
                        )

                        if (floorApplied) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Includes a 1,200 kcal daily minimum floor to support essential nutrition.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Macro Breakdown Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Suggested Daily Macros",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MacroPill(
                                label = "Protein",
                                grams = targets.proteinGrams,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            MacroPill(
                                label = "Carbs",
                                grams = targets.carbsGrams,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            MacroPill(
                                label = "Fats",
                                grams = targets.fatGrams,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Cycle-aware note
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (selectedGoal.dailyCalorieDelta < 0) {
                            "Luteal Maintenance Mode is turned on by default—so during your luteal phase, Ladybug gently shifts your budget back to ${numberFormatter.format(targets.estimatedMaintenanceCalories)} kcal to support recovery."
                        } else {
                            "You can switch cycle phases or toggle Luteal Maintenance anytime from your dashboard."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        PrimaryOnboardingButton(
            text = "Start Using Ladybug",
            onClick = onFinish,
            isLoading = isSaving,
            enabled = targets != null && !isSaving
        )
    }
}

@Composable
private fun BudgetDetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MacroPill(
    label: String,
    grams: Int,
    containerColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${grams}g",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PrimaryOnboardingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Preview(name = "Welcome Screen", showSystemUi = true)
@Composable
private fun OnboardingWelcomePreview() {
    LadybugTheme {
        OnboardingScreen(
            state = OnboardingUiState(currentStep = OnboardingStep.WELCOME),
            onGetStarted = {},
            onContinueFromAbout = {},
            onMeasurementSystemChanged = {},
            onAgeChanged = {},
            onHeightFeetChanged = {},
            onHeightInchesChanged = {},
            onHeightCmChanged = {},
            onWeightChanged = {},
            onContinueFromMetrics = {},
            onActivityLevelSelected = {},
            onContinueFromActivity = {},
            onGoalSelected = {},
            onCalculateBudget = {},
            onBack = {},
            onFinishOnboarding = {}
        )
    }
}

@Preview(name = "About Ladybug", showSystemUi = true)
@Composable
private fun OnboardingAboutPreview() {
    LadybugTheme {
        OnboardingScreen(
            state = OnboardingUiState(currentStep = OnboardingStep.ABOUT),
            onGetStarted = {},
            onContinueFromAbout = {},
            onMeasurementSystemChanged = {},
            onAgeChanged = {},
            onHeightFeetChanged = {},
            onHeightInchesChanged = {},
            onHeightCmChanged = {},
            onWeightChanged = {},
            onContinueFromMetrics = {},
            onActivityLevelSelected = {},
            onContinueFromActivity = {},
            onGoalSelected = {},
            onCalculateBudget = {},
            onBack = {},
            onFinishOnboarding = {}
        )
    }
}

@Preview(name = "Body Metrics", showSystemUi = true)
@Composable
private fun OnboardingMetricsPreview() {
    LadybugTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.METRICS,
                ageInput = "29",
                heightFeetInput = "5",
                heightInchesInput = "5",
                weightInput = "142"
            ),
            onGetStarted = {},
            onContinueFromAbout = {},
            onMeasurementSystemChanged = {},
            onAgeChanged = {},
            onHeightFeetChanged = {},
            onHeightInchesChanged = {},
            onHeightCmChanged = {},
            onWeightChanged = {},
            onContinueFromMetrics = {},
            onActivityLevelSelected = {},
            onContinueFromActivity = {},
            onGoalSelected = {},
            onCalculateBudget = {},
            onBack = {},
            onFinishOnboarding = {}
        )
    }
}

@Preview(name = "Activity Level", showSystemUi = true)
@Composable
private fun OnboardingActivityPreview() {
    LadybugTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.ACTIVITY,
                selectedActivityLevel = ActivityLevel.MODERATELY_ACTIVE
            ),
            onGetStarted = {},
            onContinueFromAbout = {},
            onMeasurementSystemChanged = {},
            onAgeChanged = {},
            onHeightFeetChanged = {},
            onHeightInchesChanged = {},
            onHeightCmChanged = {},
            onWeightChanged = {},
            onContinueFromMetrics = {},
            onActivityLevelSelected = {},
            onContinueFromActivity = {},
            onGoalSelected = {},
            onCalculateBudget = {},
            onBack = {},
            onFinishOnboarding = {}
        )
    }
}

@Preview(name = "Goal Selection", showSystemUi = true)
@Composable
private fun OnboardingGoalsPreview() {
    LadybugTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.GOALS,
                selectedGoal = WeightGoal.LOSE_HALF_LB
            ),
            onGetStarted = {},
            onContinueFromAbout = {},
            onMeasurementSystemChanged = {},
            onAgeChanged = {},
            onHeightFeetChanged = {},
            onHeightInchesChanged = {},
            onHeightCmChanged = {},
            onWeightChanged = {},
            onContinueFromMetrics = {},
            onActivityLevelSelected = {},
            onContinueFromActivity = {},
            onGoalSelected = {},
            onCalculateBudget = {},
            onBack = {},
            onFinishOnboarding = {}
        )
    }
}

@Preview(name = "Calorie Budget Summary", showSystemUi = true)
@Composable
private fun OnboardingSummaryPreview() {
    LadybugTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                currentStep = OnboardingStep.SUMMARY,
                selectedGoal = WeightGoal.LOSE_HALF_LB,
                calculatedTargets = MacroTargets(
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
            onGetStarted = {},
            onContinueFromAbout = {},
            onMeasurementSystemChanged = {},
            onAgeChanged = {},
            onHeightFeetChanged = {},
            onHeightInchesChanged = {},
            onHeightCmChanged = {},
            onWeightChanged = {},
            onContinueFromMetrics = {},
            onActivityLevelSelected = {},
            onContinueFromActivity = {},
            onGoalSelected = {},
            onCalculateBudget = {},
            onBack = {},
            onFinishOnboarding = {}
        )
    }
}
