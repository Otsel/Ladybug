package com.ellellsee.ladybug.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.MetricWidgetType
import com.ellellsee.ladybug.domain.model.MetricsPreferences
import com.ellellsee.ladybug.domain.model.PhaseAdjustmentPreferences
import com.ellellsee.ladybug.domain.model.PrimaryGoal
import com.ellellsee.ladybug.domain.model.ThemeMode
import com.ellellsee.ladybug.domain.model.TrackingMode
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightChartRange
import com.ellellsee.ladybug.domain.model.WeightGoal
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "ladybug_user_prefs")

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val AGE = intPreferencesKey("age_years")
        val HEIGHT_CM = doublePreferencesKey("height_cm")
        val WEIGHT_KG = doublePreferencesKey("weight_kg")
        val START_WEIGHT_KG = doublePreferencesKey("start_weight_kg")
        val ACTIVITY_LEVEL = stringPreferencesKey("activity_level")
        val PRIMARY_GOAL = stringPreferencesKey("primary_goal")
        val WEIGHT_GOAL = stringPreferencesKey("weight_goal")
        val TRACKING_MODE = stringPreferencesKey("tracking_mode")
        val ENABLE_LUTEAL_MAINTENANCE = booleanPreferencesKey("enable_luteal_maintenance")
        val PROTEIN_GRAMS_PER_KG = doublePreferencesKey("protein_grams_per_kg")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_IMPERIAL_WEIGHT = booleanPreferencesKey("use_imperial_weight")
        val WEIGHT_CHART_RANGE = stringPreferencesKey("weight_chart_range")
        val METRICS_WIDGET_ORDER = stringPreferencesKey("metrics_widget_order")
        val HIDDEN_METRICS_WIDGETS = stringPreferencesKey("hidden_metrics_widgets")
        val LAST_HEALTH_CONNECT_SYNC_MILLIS = longPreferencesKey("last_hc_sync_millis")
    }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
    }

    val lastHealthConnectSyncMillis: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_HEALTH_CONNECT_SYNC_MILLIS]
    }

    val userProfile: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        UserProfile(
            ageYears = prefs[Keys.AGE] ?: 30,
            heightCm = prefs[Keys.HEIGHT_CM] ?: 165.0,
            weightKg = prefs[Keys.WEIGHT_KG] ?: 65.0,
            startWeightKg = prefs[Keys.START_WEIGHT_KG],
            activityLevel = prefs[Keys.ACTIVITY_LEVEL]
                ?.let { runCatching { ActivityLevel.valueOf(it) }.getOrNull() }
                ?: ActivityLevel.MODERATELY_ACTIVE,
            primaryGoal = prefs[Keys.PRIMARY_GOAL]
                ?.let { runCatching { PrimaryGoal.valueOf(it) }.getOrNull() }
                ?: PrimaryGoal.FAT_LOSS,
            weightGoal = prefs[Keys.WEIGHT_GOAL]
                ?.let { runCatching { WeightGoal.valueOf(it) }.getOrNull() },
            trackingMode = prefs[Keys.TRACKING_MODE]
                ?.let { runCatching { TrackingMode.valueOf(it) }.getOrNull() }
                ?: TrackingMode.STANDARD_CYCLE,
            phasePreferences = PhaseAdjustmentPreferences(
                enableLutealMaintenance = prefs[Keys.ENABLE_LUTEAL_MAINTENANCE] ?: true,
                proteinGramsPerKg = prefs[Keys.PROTEIN_GRAMS_PER_KG] ?: 1.6
            )
        )
    }

    val metricsPreferences: Flow<MetricsPreferences> = context.dataStore.data.map { prefs ->
        val parsedOrder = prefs[Keys.METRICS_WIDGET_ORDER]
            ?.split(",")
            ?.mapNotNull { token -> runCatching { MetricWidgetType.valueOf(token) }.getOrNull() }
            .orEmpty()
        val fullOrder = (parsedOrder + MetricWidgetType.entries).distinct()

        val hidden = prefs[Keys.HIDDEN_METRICS_WIDGETS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.mapNotNull { token -> runCatching { MetricWidgetType.valueOf(token) }.getOrNull() }
            ?.toSet()
            ?: emptySet()

        val range = prefs[Keys.WEIGHT_CHART_RANGE]
            ?.let { runCatching { WeightChartRange.valueOf(it) }.getOrNull() }
            ?: WeightChartRange.EIGHT_WEEKS

        MetricsPreferences(
            useImperialWeight = prefs[Keys.USE_IMPERIAL_WEIGHT] ?: true,
            weightChartRange = range,
            widgetOrder = fullOrder,
            hiddenWidgets = hidden
        )
    }

    suspend fun setLutealMaintenanceEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ENABLE_LUTEAL_MAINTENANCE] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setLastHealthConnectSyncMillis(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_HEALTH_CONNECT_SYNC_MILLIS] = millis
        }
    }

    suspend fun updateCurrentWeight(weightKg: Double) {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.START_WEIGHT_KG] == null) {
                prefs[Keys.START_WEIGHT_KG] = prefs[Keys.WEIGHT_KG] ?: weightKg
            }
            prefs[Keys.WEIGHT_KG] = weightKg
        }
    }

    suspend fun updateStartWeight(startWeightKg: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.START_WEIGHT_KG] = startWeightKg
        }
    }

    suspend fun updateProteinGramsPerKg(gramsPerKg: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROTEIN_GRAMS_PER_KG] = gramsPerKg.coerceIn(1.0, 2.6)
        }
    }

    suspend fun updateMetricsPreferences(preferences: MetricsPreferences) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USE_IMPERIAL_WEIGHT] = preferences.useImperialWeight
            prefs[Keys.WEIGHT_CHART_RANGE] = preferences.weightChartRange.name
            prefs[Keys.METRICS_WIDGET_ORDER] = preferences.widgetOrder.joinToString(",") { it.name }
            prefs[Keys.HIDDEN_METRICS_WIDGETS] = preferences.hiddenWidgets.joinToString(",") { it.name }
        }
    }

    suspend fun updateProfile(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AGE] = profile.ageYears
            prefs[Keys.HEIGHT_CM] = profile.heightCm
            prefs[Keys.WEIGHT_KG] = profile.weightKg
            if (profile.startWeightKg != null) {
                prefs[Keys.START_WEIGHT_KG] = profile.startWeightKg
            }
            prefs[Keys.ACTIVITY_LEVEL] = profile.activityLevel.name
            prefs[Keys.PRIMARY_GOAL] = profile.primaryGoal.name
            if (profile.weightGoal != null) {
                prefs[Keys.WEIGHT_GOAL] = profile.weightGoal.name
            } else {
                prefs.remove(Keys.WEIGHT_GOAL)
            }
            prefs[Keys.TRACKING_MODE] = profile.trackingMode.name
            prefs[Keys.ENABLE_LUTEAL_MAINTENANCE] = profile.phasePreferences.enableLutealMaintenance
            prefs[Keys.PROTEIN_GRAMS_PER_KG] = profile.phasePreferences.proteinGramsPerKg
        }
    }

    suspend fun completeOnboarding(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AGE] = profile.ageYears
            prefs[Keys.HEIGHT_CM] = profile.heightCm
            prefs[Keys.WEIGHT_KG] = profile.weightKg
            prefs[Keys.START_WEIGHT_KG] = profile.startWeightKg ?: profile.weightKg
            prefs[Keys.ACTIVITY_LEVEL] = profile.activityLevel.name
            prefs[Keys.PRIMARY_GOAL] = profile.primaryGoal.name
            if (profile.weightGoal != null) {
                prefs[Keys.WEIGHT_GOAL] = profile.weightGoal.name
            } else {
                prefs.remove(Keys.WEIGHT_GOAL)
            }
            prefs[Keys.TRACKING_MODE] = profile.trackingMode.name
            prefs[Keys.ENABLE_LUTEAL_MAINTENANCE] = profile.phasePreferences.enableLutealMaintenance
            prefs[Keys.PROTEIN_GRAMS_PER_KG] = profile.phasePreferences.proteinGramsPerKg
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun restoreFromBackup(
        profile: UserProfile,
        metricsPreferences: MetricsPreferences,
        onboardingCompleted: Boolean,
        themeMode: ThemeMode
    ) {
        context.dataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.AGE] = profile.ageYears
            prefs[Keys.HEIGHT_CM] = profile.heightCm
            prefs[Keys.WEIGHT_KG] = profile.weightKg
            if (profile.startWeightKg != null) {
                prefs[Keys.START_WEIGHT_KG] = profile.startWeightKg
            }
            prefs[Keys.ACTIVITY_LEVEL] = profile.activityLevel.name
            prefs[Keys.PRIMARY_GOAL] = profile.primaryGoal.name
            if (profile.weightGoal != null) {
                prefs[Keys.WEIGHT_GOAL] = profile.weightGoal.name
            }
            prefs[Keys.TRACKING_MODE] = profile.trackingMode.name
            prefs[Keys.ENABLE_LUTEAL_MAINTENANCE] = profile.phasePreferences.enableLutealMaintenance
            prefs[Keys.PROTEIN_GRAMS_PER_KG] = profile.phasePreferences.proteinGramsPerKg
            prefs[Keys.ONBOARDING_COMPLETED] = onboardingCompleted
            prefs[Keys.THEME_MODE] = themeMode.name
            prefs[Keys.USE_IMPERIAL_WEIGHT] = metricsPreferences.useImperialWeight
            prefs[Keys.WEIGHT_CHART_RANGE] = metricsPreferences.weightChartRange.name
            prefs[Keys.METRICS_WIDGET_ORDER] = metricsPreferences.widgetOrder.joinToString(",") { it.name }
            prefs[Keys.HIDDEN_METRICS_WIDGETS] = metricsPreferences.hiddenWidgets.joinToString(",") { it.name }
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
