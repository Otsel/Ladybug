package com.ellellsee.ladybug.ui.onboarding

import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.PrimaryGoal
import com.ellellsee.ladybug.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingUiStateTest {

    @Test
    fun `valid imperial metrics convert accurately to UserProfile`() {
        val state = OnboardingUiState(
            measurementSystem = MeasurementSystem.IMPERIAL,
            ageInput = "30",
            heightFeetInput = "5",
            heightInchesInput = "5",
            weightInput = "140",
            selectedActivityLevel = ActivityLevel.LIGHTLY_ACTIVE,
            selectedGoal = WeightGoal.LOSE_HALF_LB
        )

        assertTrue(state.isMetricsValid)
        val profile = state.toUserProfile()
        assertNotNull(profile)
        assertEquals(30, profile!!.ageYears)
        assertEquals(165.1, profile.heightCm, 0.05)
        assertEquals(63.50, profile.weightKg, 0.05)
        assertEquals(ActivityLevel.LIGHTLY_ACTIVE, profile.activityLevel)
        assertEquals(WeightGoal.LOSE_HALF_LB, profile.weightGoal)
        assertEquals(PrimaryGoal.FAT_LOSS, profile.primaryGoal)
    }

    @Test
    fun `valid metric inputs map directly to UserProfile`() {
        val state = OnboardingUiState(
            measurementSystem = MeasurementSystem.METRIC,
            ageInput = "28",
            heightCmInput = "170",
            weightInput = "62.5",
            selectedActivityLevel = ActivityLevel.VERY_ACTIVE,
            selectedGoal = WeightGoal.GAIN_1_LB
        )

        assertTrue(state.isMetricsValid)
        val profile = state.toUserProfile()
        assertNotNull(profile)
        assertEquals(28, profile!!.ageYears)
        assertEquals(170.0, profile.heightCm, 0.01)
        assertEquals(62.5, profile.weightKg, 0.01)
        assertEquals(ActivityLevel.VERY_ACTIVE, profile.activityLevel)
        assertEquals(WeightGoal.GAIN_1_LB, profile.weightGoal)
        assertEquals(PrimaryGoal.MUSCLE_GAIN, profile.primaryGoal)
    }

    @Test
    fun `invalid inputs fail validation and produce error messages when shown`() {
        val state = OnboardingUiState(
            measurementSystem = MeasurementSystem.IMPERIAL,
            ageInput = "10",
            heightFeetInput = "5",
            heightInchesInput = "14",
            weightInput = "",
            showMetricsValidationErrors = true
        )

        assertFalse(state.isMetricsValid)
        assertNull(state.toUserProfile())
        assertNotNull(state.ageError)
        assertNotNull(state.heightError)
        assertNotNull(state.weightError)
    }
}
