package com.ellellsee.ladybug.ui.dashboard

import com.ellellsee.ladybug.domain.model.MealEntry
import com.ellellsee.ladybug.domain.model.calculateCaloriesFromMacros
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MealEditorStateTest {

    @Test
    fun `calculates calories using 4-4-9 macro rule`() {
        // 30g protein (120) + 45g carbs (180) + 12g fat (108) = 408 kcal
        assertEquals(408, calculateCaloriesFromMacros(proteinGrams = 30, carbsGrams = 45, fatGrams = 12))
    }

    @Test
    fun `meal entry computes calories accurately from macros`() {
        val meal = MealEntry(
            id = 1L,
            date = LocalDate.of(2026, 12, 14),
            name = "Greek Yogurt Bowl",
            proteinGrams = 24,
            carbsGrams = 32,
            fatGrams = 6
        )
        // 24*4 + 32*4 + 6*9 = 96 + 128 + 54 = 278
        assertEquals(278, meal.calories)
    }

    @Test
    fun `meal editor state computes per-macro and total calories live`() {
        val state = MealEditorState(
            nameInput = "Avocado Chicken Wrap",
            proteinInput = "34",
            carbsInput = "40",
            fatInput = "16"
        )

        assertTrue(state.isValid)
        assertFalse(state.isEditing)
        assertEquals(136, state.proteinCalories)
        assertEquals(160, state.carbsCalories)
        assertEquals(144, state.fatCalories)
        assertEquals(440, state.calculatedCalories)
        assertNull(state.validationError)
    }

    @Test
    fun `meal editor rejects empty or all-zero macro inputs when validated`() {
        val state = MealEditorState(
            nameInput = "Water",
            proteinInput = "0",
            carbsInput = "",
            fatInput = "0",
            showValidationError = true
        )

        assertFalse(state.isValid)
        assertEquals(0, state.calculatedCalories)
        assertNotNull(state.validationError)
    }

    @Test
    fun `meal editor marks editing mode when editingMealId is set`() {
        val state = MealEditorState(
            editingMealId = 42L,
            proteinInput = "20"
        )

        assertTrue(state.isEditing)
        assertTrue(state.isValid)
        assertEquals(80, state.calculatedCalories)
    }
}
