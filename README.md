# Ladybug (Android Scaffold)

**Ladybug** is a local-first Android app built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, and **DataStore**. Designed for women tracking body metric goals and daily nutritional macros with cycle- and hormone-aware adaptive adjustments (such as opt-in caloric maintenance during the luteal phase).

## Project Structure

```text
Ladybug/
├── gradle/libs.versions.toml         # Centralized dependency versions
├── build.gradle.kts                  # Root Gradle build configuration
├── settings.gradle.kts               # Module definitions
└── app/
    ├── build.gradle.kts              # App dependencies (Compose, Hilt, Room, DataStore)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/values/           # Strings & base Material 3 theme
        │   └── java/com/ladybug/app/
        │       ├── LadybugApplication.kt
        │       ├── MainActivity.kt
        │       ├── domain/
        │       │   ├── model/        # CyclePhase, UserProfile, MacroTargets, DailyLog
        │       │   └── usecase/      # CalculateAdaptiveMacrosUseCase, CalculateCycleTrendUseCase
        │       ├── data/
        │       │   ├── local/        # Room DB, DailyLogEntity, DailyLogDao, DataStore
        │       │   └── repository/   # NutritionRepository (local-first)
        │       ├── di/               # Hilt AppModule
        │       └── ui/
        │           ├── theme/        # Ladybug Material 3 palette & theme
        │           ├── dashboard/    # DashboardScreen, ViewModel, UiState
        │           └── LadybugApp.kt # Root Scaffold & bottom navigation
        └── test/java/com/ladybug/app/domain/usecase/
            └── CalculateAdaptiveMacrosUseCaseTest.kt
```

## Key Features Included in This Scaffold

1. **Adaptive Macro Engine (`CalculateAdaptiveMacrosUseCase`)**:
   - Computes baseline BMR (Mifflin-St Jeor) and TDEE.
   - Applies the user's primary goal (`FAT_LOSS`, `MAINTENANCE`, `RECOMPOSITION`, `MUSCLE_GAIN`).
   - Supports opt-in **Luteal Maintenance** and **Manual Recovery Days** to shift temporarily from a deficit to maintenance calories while protecting protein and hormone-essential fat floors.
2. **Cycle-Over-Cycle Trend Logic (`CalculateCycleTrendUseCase`)**:
   - Computes rolling 7-day averages and same-phase comparisons to reduce noise from hormone-driven water retention.
3. **Local-First Privacy Architecture**:
   - Room database (`ladybug.db`) and Jetpack DataStore keep sensitive cycle and body-metric data on-device by default.
4. **Ladybug Brand Theme & Interactive Compose Dashboard**:
   - Warm botanical crimson, leaf sage, honey amber, and linen palette (`LadybugTheme`).
   - Live toggle for Luteal Maintenance mode, cycle phase switcher, calm macro progress bars, and quick-log action.

## Getting Started

1. Unzip `Ladybug-android-scaffold.zip`.
2. Open the `Ladybug` folder in **Android Studio** (Ladybug 2024.2+ recommended).
3. Allow Gradle to sync dependencies (Android Studio will generate the Gradle wrapper automatically if needed, or run `gradle wrapper`).
4. Run unit tests (`./gradlew testDebugUnitTest`) or launch on an Android 8.0+ (API 26+) emulator/device.
