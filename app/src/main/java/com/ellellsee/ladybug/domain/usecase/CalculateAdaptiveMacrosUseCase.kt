package com.ellellsee.ladybug.domain.usecase

import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.MacroTargets
import com.ellellsee.ladybug.domain.model.PrimaryGoal
import com.ellellsee.ladybug.domain.model.UserProfile
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure domain use case that computes daily calorie and macro targets,
 * applying optional hormone- and recovery-aware overrides.
 */
class CalculateAdaptiveMacrosUseCase @Inject constructor() {

    operator fun invoke(
        profile: UserProfile,
        activePhase: CyclePhase,
        isManualRecoveryDay: Boolean = false
    ): MacroTargets {
        // Mifflin-St Jeor equation (female baseline)
        val bmr = (10.0 * profile.weightKg) +
            (6.25 * profile.heightCm) -
            (5.0 * profile.ageYears) -
            161.0
        val maintenanceCalories = (bmr * profile.activityLevel.multiplier).roundToInt()

        val calorieDelta = profile.weightGoal?.dailyCalorieDelta
            ?: profile.primaryGoal.defaultCalorieDelta

        val isDeficitGoal = if (profile.weightGoal != null) {
            profile.weightGoal.dailyCalorieDelta < 0
        } else {
            profile.primaryGoal == PrimaryGoal.FAT_LOSS ||
                profile.primaryGoal == PrimaryGoal.RECOMPOSITION
        }

        val shouldUseLutealMaintenance = activePhase == CyclePhase.LUTEAL &&
            profile.phasePreferences.enableLutealMaintenance &&
            isDeficitGoal

        val shouldUseRecoveryMaintenance = isManualRecoveryDay ||
            activePhase == CyclePhase.RECOVERY_MANUAL

        val adaptiveMaintenanceActive = shouldUseLutealMaintenance || shouldUseRecoveryMaintenance

        val targetCalories = when {
            adaptiveMaintenanceActive -> maintenanceCalories
            else -> max(1200, maintenanceCalories + calorieDelta)
        }

        val goalLabel = profile.weightGoal?.displayName ?: profile.primaryGoal.displayName
        val reason = when {
            shouldUseRecoveryMaintenance ->
                "Maintenance mode active for your recovery day."
            shouldUseLutealMaintenance ->
                "Luteal maintenance active to support recovery, energy, and steady mood."
            else ->
                "$goalLabel target (${activePhase.displayName} phase)."
        }

        // 1. Protein floor for lean mass and satiety
        val proteinGrams = (profile.weightKg * profile.phasePreferences.proteinGramsPerKg).roundToInt()
        val proteinCalories = proteinGrams * 4

        // 2. Fat floor for hormonal health (at least minFatGramsPerKg or 27% of target calories)
        val minFatFromBodyWeight = (profile.weightKg * profile.phasePreferences.minFatGramsPerKg).roundToInt()
        val fatFromPercentage = ((targetCalories * 0.27) / 9.0).roundToInt()
        val fatGrams = max(minFatFromBodyWeight, fatFromPercentage)
        val fatCalories = fatGrams * 9

        // 3. Remaining calories allocated to carbohydrates
        val remainingCalories = max(0, targetCalories - proteinCalories - fatCalories)
        val carbsGrams = (remainingCalories / 4.0).roundToInt()

        return MacroTargets(
            calories = targetCalories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            estimatedMaintenanceCalories = maintenanceCalories,
            activePhase = if (isManualRecoveryDay) CyclePhase.RECOVERY_MANUAL else activePhase,
            isAdaptiveMaintenanceActive = adaptiveMaintenanceActive,
            adjustmentReason = reason
        )
    }
}
