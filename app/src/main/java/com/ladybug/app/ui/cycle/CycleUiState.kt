package com.ladybug.app.ui.cycle

import androidx.compose.ui.graphics.Color
import com.ladybug.app.domain.model.CycleDayResolution
import com.ladybug.app.domain.model.CycleMonthCalendar
import com.ladybug.app.domain.model.CyclePhase
import com.ladybug.app.domain.model.PhaseEditScope
import com.ladybug.app.ui.theme.HoneyAmber
import com.ladybug.app.ui.theme.LadybugCrimson
import com.ladybug.app.ui.theme.LeafSage
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CyclePhaseStyle(
    val accent: Color,
    val bandBackground: Color,
    val onBand: Color
)

fun CyclePhase.visualStyle(): CyclePhaseStyle = when (this) {
    CyclePhase.MENSTRUAL -> CyclePhaseStyle(
        accent = LadybugCrimson,
        bandBackground = Color(0xFFF6D9D9),
        onBand = Color(0xFF6B2323)
    )
    CyclePhase.FOLLICULAR -> CyclePhaseStyle(
        accent = LeafSage,
        bandBackground = Color(0xFFD9EBE0),
        onBand = Color(0xFF264231)
    )
    CyclePhase.OVULATORY -> CyclePhaseStyle(
        accent = HoneyAmber,
        bandBackground = Color(0xFFF6E4CA),
        onBand = Color(0xFF5D3D15)
    )
    CyclePhase.LUTEAL -> CyclePhaseStyle(
        accent = Color(0xFF7D5678),
        bandBackground = Color(0xFFEBDCE9),
        onBand = Color(0xFF492C45)
    )
    CyclePhase.RECOVERY_MANUAL -> CyclePhaseStyle(
        accent = Color(0xFF4B6E7D),
        bandBackground = Color(0xFFDCE8EE),
        onBand = Color(0xFF26414D)
    )
}

data class CycleUiState(
    val displayedMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val today: LocalDate = LocalDate.now(),
    val calendar: CycleMonthCalendar? = null,
    val selectedDayResolution: CycleDayResolution? = null,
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
