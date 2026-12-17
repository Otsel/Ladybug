package com.ellellsee.ladybug.ui.cycle

import androidx.compose.ui.graphics.Color
import com.ellellsee.ladybug.domain.model.CycleDayResolution
import com.ellellsee.ladybug.domain.model.CycleMonthCalendar
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePredictionForecast
import com.ellellsee.ladybug.domain.model.PhaseEditScope
import com.ellellsee.ladybug.ui.theme.HoneyAmber
import com.ellellsee.ladybug.ui.theme.HoneyAmberDark
import com.ellellsee.ladybug.ui.theme.LadybugCrimson
import com.ellellsee.ladybug.ui.theme.LadybugCrimsonDark
import com.ellellsee.ladybug.ui.theme.LeafSage
import com.ellellsee.ladybug.ui.theme.LeafSageDark
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CyclePhaseStyle(
    val accent: Color,
    val onAccent: Color,
    val bandBackground: Color,
    val onBand: Color
)

fun CyclePhase.visualStyle(darkTheme: Boolean = false): CyclePhaseStyle = if (darkTheme) {
    when (this) {
        CyclePhase.MENSTRUAL -> CyclePhaseStyle(
            accent = LadybugCrimsonDark,
            onAccent = Color(0xFF3E1010),
            bandBackground = Color(0xFF4C2323),
            onBand = Color(0xFFFCDDDD)
        )
        CyclePhase.FOLLICULAR -> CyclePhaseStyle(
            accent = LeafSageDark,
            onAccent = Color(0xFF162E1F),
            bandBackground = Color(0xFF243B2C),
            onBand = Color(0xFFD6ECDD)
        )
        CyclePhase.OVULATORY -> CyclePhaseStyle(
            accent = HoneyAmberDark,
            onAccent = Color(0xFF33200B),
            bandBackground = Color(0xFF42301C),
            onBand = Color(0xFFF8E5CC)
        )
        CyclePhase.LUTEAL -> CyclePhaseStyle(
            accent = Color(0xFFC99DC4),
            onAccent = Color(0xFF361B33),
            bandBackground = Color(0xFF3E293C),
            onBand = Color(0xFFF1DFEE)
        )
        CyclePhase.RECOVERY_MANUAL -> CyclePhaseStyle(
            accent = Color(0xFF8BB4C6),
            onAccent = Color(0xFF162C36),
            bandBackground = Color(0xFF233740),
            onBand = Color(0xFFD8EAF2)
        )
    }
} else {
    when (this) {
        CyclePhase.MENSTRUAL -> CyclePhaseStyle(
            accent = LadybugCrimson,
            onAccent = Color.White,
            bandBackground = Color(0xFFF6D9D9),
            onBand = Color(0xFF6B2323)
        )
        CyclePhase.FOLLICULAR -> CyclePhaseStyle(
            accent = LeafSage,
            onAccent = Color.White,
            bandBackground = Color(0xFFD9EBE0),
            onBand = Color(0xFF264231)
        )
        CyclePhase.OVULATORY -> CyclePhaseStyle(
            accent = HoneyAmber,
            onAccent = Color.White,
            bandBackground = Color(0xFFF6E4CA),
            onBand = Color(0xFF5D3D15)
        )
        CyclePhase.LUTEAL -> CyclePhaseStyle(
            accent = Color(0xFF7D5678),
            onAccent = Color.White,
            bandBackground = Color(0xFFEBDCE9),
            onBand = Color(0xFF492C45)
        )
        CyclePhase.RECOVERY_MANUAL -> CyclePhaseStyle(
            accent = Color(0xFF4B6E7D),
            onAccent = Color.White,
            bandBackground = Color(0xFFDCE8EE),
            onBand = Color(0xFF26414D)
        )
    }
}

data class CycleUiState(
    val displayedMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val today: LocalDate = LocalDate.now(),
    val calendar: CycleMonthCalendar? = null,
    val selectedDayResolution: CycleDayResolution? = null,
    val forecast: CyclePredictionForecast = CyclePredictionForecast(),
    val showPredictionsOnCalendar: Boolean = true,
    val isEditingSelectedDay: Boolean = false,
    val selectedEditScope: PhaseEditScope = PhaseEditScope.FROM_THIS_DAY,
    val canClearSelectedDayChange: Boolean = false
) {
    val isSelectedDateFuture: Boolean
        get() = selectedDate.isAfter(today)

    val isViewingCurrentMonth: Boolean
        get() = displayedMonth == YearMonth.from(today) && selectedDate == today
}

private val timestampFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a", Locale.US)

fun formatPhaseTimestamp(
    millis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): String = Instant.ofEpochMilli(millis)
    .atZone(zoneId)
    .format(timestampFormatter)
