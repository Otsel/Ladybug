package com.ellellsee.ladybug.domain.usecase

import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.PhaseAdjustmentPreferences
import com.ellellsee.ladybug.domain.model.PrimaryGoal
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateAdaptiveMacrosUseCaseTest {

    private val useCase = CalculateAdaptiveMacrosUseCase()

    private val sampleProfile = UserProfile(
        ageYears = 30,
        heightCm = 165.0,
        weightKg = 65.0,
        activityLevel = ActivityLevel.MODERATELY_ACTIVE,
        primaryGoal = PrimaryGoal.FAT_LOSS,
        phasePreferences = PhaseAdjustmentPreferences(enableLutealMaintenance = true)
    )

    @Test
    fun `follicular phase applies fat loss deficit`() {
        val result = useCase(sampleProfile, CyclePhase.FOLLICULAR)

        assertFalse(result.isAdaptiveMaintenanceActive)
        assertEquals(
            result.estimatedMaintenanceCalories + PrimaryGoal.FAT_LOSS.defaultCalorieDelta,
            result.calories
        )
    }

    @Test
    fun `luteal phase switches to maintenance when enabled`() {
        val result = useCase(sampleProfile, CyclePhase.LUTEAL)

        assertTrue(result.isAdaptiveMaintenanceActive)
        assertEquals(result.estimatedMaintenanceCalories, result.calories)
    }

    @Test
    fun `luteal phase stays in deficit when opt-in is disabled`() {
        val profile = sampleProfile.copy(
            phasePreferences = PhaseAdjustmentPreferences(enableLutealMaintenance = false)
        )
        val result = useCase(profile, CyclePhase.LUTEAL)

        assertFalse(result.isAdaptiveMaintenanceActive)
        assertEquals(
            result.estimatedMaintenanceCalories + PrimaryGoal.FAT_LOSS.defaultCalorieDelta,
            result.calories
        )
    }

    @Test
    fun `manual recovery day overrides deficit in any phase`() {
        val result = useCase(
            profile = sampleProfile,
            activePhase = CyclePhase.FOLLICULAR,
            isManualRecoveryDay = true
        )

        assertTrue(result.isAdaptiveMaintenanceActive)
        assertEquals(CyclePhase.RECOVERY_MANUAL, result.activePhase)
        assertEquals(result.estimatedMaintenanceCalories, result.calories)
    }

    @Test
    fun `protects minimum fat floor for hormone health`() {
        val result = useCase(sampleProfile, CyclePhase.FOLLICULAR)
        val minExpectedFat = (sampleProfile.weightKg * sampleProfile.phasePreferences.minFatGramsPerKg).toInt()
        assertTrue(result.fatGrams >= minExpectedFat)
    }

    @Test
    fun `applies exact calorie deltas for each onboarding weight goal`() {
        val expectedDeltas = mapOf(
            WeightGoal.LOSE_1_LB to -500,
            WeightGoal.LOSE_HALF_LB to -250,
            WeightGoal.MAINTAIN to 0,
            WeightGoal.GAIN_HALF_LB to 250,
            WeightGoal.GAIN_1_LB to 500
        )

        expectedDeltas.forEach { (goal, delta) ->
            val profile = sampleProfile.copy(
                primaryGoal = goal.primaryGoal,
                weightGoal = goal
            )
            val result = useCase(profile, CyclePhase.FOLLICULAR)
            assertEquals(
                "Expected delta $delta for $goal",
                result.estimatedMaintenanceCalories + delta,
                result.calories
            )
        }
    }

    @Test
    fun `luteal maintenance applies to deficit weight goals but not surplus goals`() {
        val loseProfile = sampleProfile.copy(
            primaryGoal = WeightGoal.LOSE_1_LB.primaryGoal,
            weightGoal = WeightGoal.LOSE_1_LB
        )
        val loseResult = useCase(loseProfile, CyclePhase.LUTEAL)
        assertTrue(loseResult.isAdaptiveMaintenanceActive)
        assertEquals(loseResult.estimatedMaintenanceCalories, loseResult.calories)

        val gainProfile = sampleProfile.copy(
            primaryGoal = WeightGoal.GAIN_HALF_LB.primaryGoal,
            weightGoal = WeightGoal.GAIN_HALF_LB
        )
        val gainResult = useCase(gainProfile, CyclePhase.LUTEAL)
        assertFalse(gainResult.isAdaptiveMaintenanceActive)
        assertEquals(gainResult.estimatedMaintenanceCalories + 250, gainResult.calories)
    }
}
