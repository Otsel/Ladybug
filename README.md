# Ladybug

**Ladybug** is a local-first Android app built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, **DataStore**, and **Android Health Connect**. Designed for women tracking body-metric goals and daily nutritional macros with cycle- and hormone-aware adaptive adjustments (such as opt-in caloric maintenance during the luteal phase).

## Features

### 1. Guided First-Time Onboarding
A 6-step onboarding flow (`OnboardingScreen`) tailored for new users:
- **Welcome & About**: Branded introduction with Ladybug icon artwork and overview of cycle-aware tracking.
- **Body Metrics & Activity Level**: Captures age, height, weight, and daily activity level.
- **Goal Selection & Budget Calculation**: Choose from losing 1 lb/week, losing 0.5 lb/week, maintaining, gaining 0.5 lb/week, or gaining 1 lb/week, followed by a calculated daily calorie and macro budget (Mifflin-St Jeor BMR + TDEE).

### 2. Today Dashboard
- **Daily Weigh-In Prompt**: Prompts for a morning weigh-in at the top of the screen if not yet logged today (automatically clears when logged manually or synced from Health Connect).
- **Cycle Phase Switcher & "Learn More" Guide**: Displays the current phase (`Menstrual`, `Follicular`, `Ovulatory`, `Luteal`) with an interactive **Learn More** modal sheet (`CyclePhaseGuideSheet`) explaining mood, energy levels, fitness drive, nutritional needs, and mindset tips for each phase.
- **Adaptive Macro Engine (`CalculateAdaptiveMacrosUseCase`)**: Supports opt-in **Luteal Maintenance** and recovery days to temporarily shift from a calorie deficit to maintenance while protecting protein and hormone-essential fat floors.
- **Quick Log Meal & Meal Catalog**: Log meals with a live macro-to-calorie calculator (grams of fat, carbs, and protein) and browse, edit, or delete entries in Today's Meals.

### 3. Metrics Tab
A customizable, reorderable dashboard of widget cards (`MetricsScreen`):
- **7-Day Average Calories**: Bar chart tracking total daily calories over the past 7 days against your target.
- **Weight Trend**: Displays start weight, current weight, total change callout, a weekly-average line graph, and quick weigh-in logging.
- **7-Day Protein Goal**: Daily pass/miss view showing whether your protein goal was met each day, with an adjustable protein target.

### 4. Cycle Calendar Tab
- **Monthly Connected Phase Timeline**: Navigable monthly calendar (`CycleScreen`) highlighting each day's cycle phase with connected bands of color.
- **Carry-Forward Timeline & Manual Editing**: Selecting a new phase carries forward through subsequent days. Tap any date to view the phase name and transition timestamp, or edit past dates manually.

### 5. Profile Screen
- Accessible from the persistent top-right user icon across all main tabs (`Today`, `Metrics`, `Cycle`, `Settings`).
- View and revise age, height, weight, activity level, cycle length, and weekly weight goal with live recalculated targets.

### 6. Health Connect Sync
- **Supported Data**:
  - **Weight** (`WeightRecord`): Logs daily weigh-ins to local history, updates current profile weight, clears Today's weigh-in prompt, and updates Metrics trends.
  - **Nutrition** (`NutritionRecord`): Imports meals and macros from apps like MyFitnessPal with external-ID deduplication.
  - **Cycle Signals** (`MenstruationPeriodRecord`, `MenstruationFlowRecord`, `OvulationTestRecord`, and `BasalBodyTemperatureRecord`): Automatically updates cycle phases from apps like Natural Cycles—including sustained BBT thermal-shift detection and cycle-day progression—while preserving manual edits.
- **Automatic & On-Demand Sync**: Runs a debounced background sync automatically when returning to the app (`ON_RESUME`) when connected, alongside manual **Sync Now** and permission controls in Settings.

### 7. Settings, Appearance & Data Portability
- **Appearance**: Switch between **Light Mode**, **Dark Mode**, and **Auto (System Default)** using the custom warm botanical `LadybugTheme`.
- **Import / Export & Sharing**: Export and restore full local data (profile, preferences, daily logs, meals, and cycle timeline) as JSON, including sharing or uploading to Google Drive via `FileProvider`.
- **Reset User Data**: Completely wipes local Room tables and DataStore preferences and returns to onboarding.

## Architecture & Tech Stack

- **Language & UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3, Navigation Compose
- **DI**: Hilt (`2.52`) with KSP
- **Local Persistence**: Room (`2.6.1`, schema v5 with explicit migrations) + Jetpack DataStore Preferences (`1.1.1`)
- **Health Integration**: AndroidX Health Connect (`1.1.0`)
- **SDK Targets**: `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` (Android 8.0+), Java 17 bytecode target

## Project Structure

```text
Ladybug/
├── gradle/libs.versions.toml                    # Centralized dependency versions
├── build.gradle.kts                             # Root Gradle build configuration
├── settings.gradle.kts                          # Module & plugin repository config
└── app/
    ├── build.gradle.kts                         # App config & dependencies
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml              # Permissions, FileProvider & HC rationale
        │   ├── res/                             # App icons, strings, themes, file_paths.xml
        │   └── java/com/ellellsee/ladybug/
        │       ├── LadybugApplication.kt
        │       ├── MainActivity.kt
        │       ├── PermissionsRationaleActivity.kt
        │       ├── di/
        │       │   └── AppModule.kt             # Hilt providers (Room, DAOs, DataStore, HC)
        │       ├── domain/
        │       │   ├── model/                   # CyclePhase, CyclePhaseGuide, CycleTimelineModels,
        │       │   │                            # DailyLog, LadybugBackup, MacroTargets,
        │       │   │                            # MealEntry, MetricsModels, ThemeMode, UserProfile
        │       │   └── usecase/                 # BuildCycleMonthCalendarUseCase,
        │       │                                # CalculateAdaptiveMacrosUseCase,
        │       │                                # CalculateCycleTrendUseCase,
        │       │                                # CalculateMetricsOverviewUseCase,
        │       │                                # PredictCyclePhasesUseCase
        │       ├── data/
        │       │   ├── backup/                  # LadybugBackupSerializer (JSON import/export)
        │       │   ├── healthconnect/           # HealthConnectManager, HealthConnectMappers
        │       │   ├── local/                   # LadybugDatabase (v5), DAOs, Entities,
        │       │   │                            # UserPreferencesDataStore
        │       │   └── repository/              # NutritionRepository (local-first SSOT)
        │       └── ui/
        │           ├── LadybugApp.kt            # Root navigation, TopAppBar & auto-sync hook
        │           ├── MainViewModel.kt         # Entry state, theme mode & foreground sync
        │           ├── theme/                   # Color.kt, Theme.kt (light & warm dark)
        │           ├── onboarding/              # 6-step first-time user onboarding
        │           ├── dashboard/               # Today screen, weigh-in, meal log, phase guide
        │           ├── metrics/                 # Customizable 7-day & trend widget cards
        │           ├── cycle/                   # Monthly connected phase calendar & forecast
        │           ├── profile/                 # Editable user metrics & goal screen
        │           └── settings/                # Theme, Health Connect, backup/restore, reset
        └── test/java/com/ellellsee/ladybug/
            ├── data/
            │   ├── backup/LadybugBackupSerializerTest.kt
            │   └── healthconnect/HealthConnectCycleMapperTest.kt
            ├── domain/usecase/
            │   ├── BuildCycleMonthCalendarUseCaseTest.kt
            │   ├── CalculateAdaptiveMacrosUseCaseTest.kt
            │   └── CalculateMetricsOverviewUseCaseTest.kt
            └── ui/
                ├── dashboard/MealEditorStateTest.kt
                ├── onboarding/OnboardingUiStateTest.kt
                └── profile/ProfileUiStateTest.kt
```

## Getting Started

1. Open the `Ladybug` folder in **Android Studio** (AGP `8.13.2` compatible version with Android SDK 36 installed).
2. Allow Gradle to sync dependencies.
3. Run the app on an Android 8.0+ (API 26+) device or emulator (Android 14+ includes Health Connect natively; Android 9–13 supports it via the Health Connect app on Google Play).

## Building & Testing

```bash
# Assemble debug APK
./gradlew assembleDebug

# Run all local unit tests (34 tests across 8 test suites)
./gradlew testDebugUnitTest
```

## License

Ladybug is free and open-source software licensed under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`). See [LICENSE](LICENSE) for the full license text.

