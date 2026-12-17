package com.ellellsee.ladybug.ui.profile

import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.PhaseAdjustmentPreferences
import com.ellellsee.ladybug.domain.model.PrimaryGoal
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileUiStateTest {

    private val baseProfile = UserProfile(
        ageYears = 30,
        heightCm = 165.1,
        weightKg = 64.4,
        startWeightKg = 66.0,
        activityLevel = ActivityLevel.MODERATELY_ACTIVE,
        primaryGoal = PrimaryGoal.FAT_LOSS,
        weightGoal = WeightGoal.LOSE_HALF_LB,
        phasePreferences = PhaseAdjustmentPreferences(
            enableLutealMaintenance = true,
            proteinGramsPerKg = 1.8
        )
    )

    @Test
    fun `initial state from UserProfile reports no unsaved changes`() {
        val state = ProfileUiState.fromUserProfile(baseProfile, useImperial = true)

        assertTrue(state.isLoaded)
        assertTrue(state.isValid)
        assertFalse(state.hasUnsavedChanges)
        assertEquals("30", state.ageInput)
        assertEquals("5", state.heightFeetInput)
        assertEquals("5", state.heightInchesInput)
        assertEquals(WeightGoal.LOSE_HALF_LB, state.selectedGoal)
    }

    @Test
    fun `revising goal and metrics preserves start weight and phase preferences`() {
        val initial = ProfileUiState.fromUserProfile(baseProfile, useImperial = false)
        val edited = initial.copy(
            ageInput = "31",
            weightInput = "63.0",
            selectedActivityLevel = ActivityLevel.VERY_ACTIVE,
            selectedGoal = WeightGoal.GAIN_HALF_LB
        )

        assertTrue(edited.hasUnsavedChanges)
        val updated = edited.toUpdatedUserProfile()
        assertNotNull(updated)
        assertEquals(31, updated!!.ageYears)
        assertEquals(63.0, updated.weightKg, 0.01)
        assertEquals(66.0, updated.startWeightKg!!, 0.01)
        assertEquals(ActivityLevel.VERY_ACTIVE, updated.activityLevel)
        assertEquals(WeightGoal.GAIN_HALF_LB, updated.weightGoal)
        assertEquals(PrimaryGoal.MUSCLE_GAIN, updated.primaryGoal)
        assertEquals(1.8, updated.phasePreferences.proteinGramsPerKg, 0.001)
    }

    @Test
    fun `invalid edits fail validation and emit helpful errors`() {
        val initial = ProfileUiState.fromUserProfile(baseProfile, useImperial = true)
        val invalid = initial.copy(
            ageInput = "9",
            heightFeetInput = "",
            weightInput = "900",
            showValidationErrors = true
        )

        assertFalse(invalid.isValid)
        assertNull(invalid.toUpdatedUserProfile())
        assertNotNull(invalid.ageError)
        assertNotNull(invalid.heightError)
        assertNotNull(invalid.weightError)
    }
}
