package com.ellellsee.ladybug.data.backup

import com.ellellsee.ladybug.domain.model.ActivityLevel
import com.ellellsee.ladybug.domain.model.CycleEventSource
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.CyclePhaseEvent
import com.ellellsee.ladybug.domain.model.DailyLog
import com.ellellsee.ladybug.domain.model.LadybugBackup
import com.ellellsee.ladybug.domain.model.MealEntry
import com.ellellsee.ladybug.domain.model.MetricWidgetType
import com.ellellsee.ladybug.domain.model.MetricsPreferences
import com.ellellsee.ladybug.domain.model.PhaseAdjustmentPreferences
import com.ellellsee.ladybug.domain.model.PrimaryGoal
import com.ellellsee.ladybug.domain.model.ThemeMode
import com.ellellsee.ladybug.domain.model.TrackingMode
import com.ellellsee.ladybug.domain.model.UserProfile
import com.ellellsee.ladybug.domain.model.WeightChartRange
import com.ellellsee.ladybug.domain.model.WeightGoal
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure-Kotlin JSON serializer and validator for Ladybug backup files.
 * Keeps backup encoding/decoding dependency-free and unit-testable on the JVM.
 */
@Singleton
class LadybugBackupSerializer @Inject constructor() {

    fun encode(backup: LadybugBackup): String {
        val root = linkedMapOf<String, Any?>(
            "app" to LadybugBackup.APP_IDENTIFIER,
            "schemaVersion" to backup.schemaVersion,
            "exportedAtMillis" to backup.exportedAtMillis,
            "onboardingCompleted" to backup.onboardingCompleted,
            "themeMode" to backup.themeMode.name,
            "userProfile" to encodeUserProfile(backup.userProfile),
            "metricsPreferences" to encodeMetricsPreferences(backup.metricsPreferences),
            "dailyLogs" to backup.dailyLogs.map(::encodeDailyLog),
            "mealEntries" to backup.mealEntries.map(::encodeMealEntry),
            "cyclePhaseEvents" to backup.cyclePhaseEvents.map(::encodeCyclePhaseEvent)
        )
        return JsonCodec.stringify(root)
    }

    fun decode(json: String): Result<LadybugBackup> = runCatching {
        val parsed = JsonCodec.parse(json) as? Map<*, *>
            ?: error("Backup file must contain a JSON object.")

        val appName = parsed["app"] as? String
        require(appName == LadybugBackup.APP_IDENTIFIER) {
            "This file is not a valid Ladybug backup."
        }

        val schemaVersion = parsed.requireInt("schemaVersion")
        require(schemaVersion in 1..LadybugBackup.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: $schemaVersion"
        }

        val exportedAtMillis = parsed.optionalLong("exportedAtMillis") ?: System.currentTimeMillis()
        val onboardingCompleted = parsed.optionalBoolean("onboardingCompleted") ?: true
        val themeMode = (parsed["themeMode"] as? String)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM

        val profileMap = parsed["userProfile"] as? Map<*, *>
            ?: error("Backup is missing userProfile data.")
        val userProfile = decodeUserProfile(profileMap)

        val prefsMap = parsed["metricsPreferences"] as? Map<*, *>
        val metricsPreferences = prefsMap?.let(::decodeMetricsPreferences) ?: MetricsPreferences()

        val dailyLogs = (parsed["dailyLogs"] as? List<*>).orEmpty().map { item ->
            decodeDailyLog(item as? Map<*, *> ?: error("Invalid daily log entry."))
        }

        val mealEntries = (parsed["mealEntries"] as? List<*>).orEmpty().map { item ->
            decodeMealEntry(item as? Map<*, *> ?: error("Invalid meal entry."))
        }

        val cycleEvents = (parsed["cyclePhaseEvents"] as? List<*>).orEmpty().map { item ->
            decodeCyclePhaseEvent(item as? Map<*, *> ?: error("Invalid cycle phase event."))
        }

        LadybugBackup(
            schemaVersion = schemaVersion,
            exportedAtMillis = exportedAtMillis,
            onboardingCompleted = onboardingCompleted,
            themeMode = themeMode,
            userProfile = userProfile,
            metricsPreferences = metricsPreferences,
            dailyLogs = dailyLogs,
            mealEntries = mealEntries,
            cyclePhaseEvents = cycleEvents
        )
    }

    private fun encodeUserProfile(profile: UserProfile): Map<String, Any?> = linkedMapOf(
        "ageYears" to profile.ageYears,
        "heightCm" to profile.heightCm,
        "weightKg" to profile.weightKg,
        "startWeightKg" to profile.startWeightKg,
        "activityLevel" to profile.activityLevel.name,
        "primaryGoal" to profile.primaryGoal.name,
        "weightGoal" to profile.weightGoal?.name,
        "trackingMode" to profile.trackingMode.name,
        "enableLutealMaintenance" to profile.phasePreferences.enableLutealMaintenance,
        "proteinGramsPerKg" to profile.phasePreferences.proteinGramsPerKg,
        "minFatGramsPerKg" to profile.phasePreferences.minFatGramsPerKg,
        "prioritizeComplexCarbsInLuteal" to profile.phasePreferences.prioritizeComplexCarbsInLuteal
    )

    private fun decodeUserProfile(map: Map<*, *>): UserProfile = UserProfile(
        ageYears = map.optionalInt("ageYears") ?: 30,
        heightCm = map.optionalDouble("heightCm") ?: 165.0,
        weightKg = map.optionalDouble("weightKg") ?: 65.0,
        startWeightKg = map.optionalDouble("startWeightKg"),
        activityLevel = (map["activityLevel"] as? String)
            ?.let { runCatching { ActivityLevel.valueOf(it) }.getOrNull() }
            ?: ActivityLevel.MODERATELY_ACTIVE,
        primaryGoal = (map["primaryGoal"] as? String)
            ?.let { runCatching { PrimaryGoal.valueOf(it) }.getOrNull() }
            ?: PrimaryGoal.FAT_LOSS,
        weightGoal = (map["weightGoal"] as? String)
            ?.let { runCatching { WeightGoal.valueOf(it) }.getOrNull() },
        trackingMode = (map["trackingMode"] as? String)
            ?.let { runCatching { TrackingMode.valueOf(it) }.getOrNull() }
            ?: TrackingMode.STANDARD_CYCLE,
        phasePreferences = PhaseAdjustmentPreferences(
            enableLutealMaintenance = map.optionalBoolean("enableLutealMaintenance") ?: true,
            proteinGramsPerKg = map.optionalDouble("proteinGramsPerKg") ?: 1.6,
            minFatGramsPerKg = map.optionalDouble("minFatGramsPerKg") ?: 0.8,
            prioritizeComplexCarbsInLuteal = map.optionalBoolean("prioritizeComplexCarbsInLuteal") ?: true
        )
    )

    private fun encodeMetricsPreferences(prefs: MetricsPreferences): Map<String, Any?> = linkedMapOf(
        "useImperialWeight" to prefs.useImperialWeight,
        "weightChartRange" to prefs.weightChartRange.name,
        "widgetOrder" to prefs.widgetOrder.map { it.name },
        "hiddenWidgets" to prefs.hiddenWidgets.map { it.name }
    )

    private fun decodeMetricsPreferences(map: Map<*, *>): MetricsPreferences {
        val parsedOrder = (map["widgetOrder"] as? List<*>)
            ?.mapNotNull { token -> (token as? String)?.let { runCatching { MetricWidgetType.valueOf(it) }.getOrNull() } }
            .orEmpty()
        val fullOrder = (parsedOrder + MetricWidgetType.entries).distinct()

        val hidden = (map["hiddenWidgets"] as? List<*>)
            ?.mapNotNull { token -> (token as? String)?.let { runCatching { MetricWidgetType.valueOf(it) }.getOrNull() } }
            ?.toSet()
            ?: emptySet()

        val range = (map["weightChartRange"] as? String)
            ?.let { runCatching { WeightChartRange.valueOf(it) }.getOrNull() }
            ?: WeightChartRange.EIGHT_WEEKS

        return MetricsPreferences(
            useImperialWeight = map.optionalBoolean("useImperialWeight") ?: true,
            weightChartRange = range,
            widgetOrder = fullOrder,
            hiddenWidgets = hidden
        )
    }

    private fun encodeDailyLog(log: DailyLog): Map<String, Any?> = linkedMapOf(
        "epochDay" to log.date.toEpochDay(),
        "caloriesConsumed" to log.caloriesConsumed,
        "proteinGrams" to log.proteinGrams,
        "carbsGrams" to log.carbsGrams,
        "fatGrams" to log.fatGrams,
        "scaleWeightKg" to log.scaleWeightKg,
        "energyLevel" to log.energyLevel,
        "activePhase" to log.activePhase.name,
        "isManualRecoveryDay" to log.isManualRecoveryDay,
        "notes" to log.notes
    )

    private fun decodeDailyLog(map: Map<*, *>): DailyLog = DailyLog(
        date = LocalDate.ofEpochDay(map.requireLong("epochDay")),
        caloriesConsumed = map.optionalInt("caloriesConsumed") ?: 0,
        proteinGrams = map.optionalInt("proteinGrams") ?: 0,
        carbsGrams = map.optionalInt("carbsGrams") ?: 0,
        fatGrams = map.optionalInt("fatGrams") ?: 0,
        scaleWeightKg = map.optionalDouble("scaleWeightKg"),
        energyLevel = map.optionalInt("energyLevel"),
        activePhase = (map["activePhase"] as? String)
            ?.let { runCatching { CyclePhase.valueOf(it) }.getOrNull() }
            ?: CyclePhase.FOLLICULAR,
        isManualRecoveryDay = map.optionalBoolean("isManualRecoveryDay") ?: false,
        notes = (map["notes"] as? String).orEmpty()
    )

    private fun encodeMealEntry(meal: MealEntry): Map<String, Any?> = linkedMapOf(
        "id" to meal.id,
        "epochDay" to meal.date.toEpochDay(),
        "name" to meal.name,
        "proteinGrams" to meal.proteinGrams,
        "carbsGrams" to meal.carbsGrams,
        "fatGrams" to meal.fatGrams,
        "createdAtMillis" to meal.createdAtMillis,
        "externalId" to meal.externalId
    )

    private fun decodeMealEntry(map: Map<*, *>): MealEntry = MealEntry(
        id = map.optionalLong("id") ?: 0L,
        date = LocalDate.ofEpochDay(map.requireLong("epochDay")),
        name = (map["name"] as? String)?.ifBlank { "Quick Meal" } ?: "Quick Meal",
        proteinGrams = map.optionalInt("proteinGrams") ?: 0,
        carbsGrams = map.optionalInt("carbsGrams") ?: 0,
        fatGrams = map.optionalInt("fatGrams") ?: 0,
        createdAtMillis = map.optionalLong("createdAtMillis") ?: System.currentTimeMillis(),
        externalId = map["externalId"] as? String
    )

    private fun encodeCyclePhaseEvent(event: CyclePhaseEvent): Map<String, Any?> = linkedMapOf(
        "epochDay" to event.date.toEpochDay(),
        "phase" to event.phase.name,
        "changedAtMillis" to event.changedAtMillis,
        "source" to event.source.name
    )

    private fun decodeCyclePhaseEvent(map: Map<*, *>): CyclePhaseEvent = CyclePhaseEvent(
        date = LocalDate.ofEpochDay(map.requireLong("epochDay")),
        phase = (map["phase"] as? String)
            ?.let { runCatching { CyclePhase.valueOf(it) }.getOrNull() }
            ?: CyclePhase.FOLLICULAR,
        changedAtMillis = map.optionalLong("changedAtMillis") ?: System.currentTimeMillis(),
        source = (map["source"] as? String)
            ?.let { runCatching { CycleEventSource.valueOf(it) }.getOrNull() }
            ?: CycleEventSource.MANUAL
    )

    private fun Map<*, *>.requireInt(key: String): Int =
        optionalInt(key) ?: error("Missing required integer field '$key'.")

    private fun Map<*, *>.requireLong(key: String): Long =
        optionalLong(key) ?: error("Missing required long field '$key'.")

    private fun Map<*, *>.optionalInt(key: String): Int? =
        (this[key] as? Number)?.toInt()

    private fun Map<*, *>.optionalLong(key: String): Long? =
        (this[key] as? Number)?.toLong()

    private fun Map<*, *>.optionalDouble(key: String): Double? =
        (this[key] as? Number)?.toDouble()

    private fun Map<*, *>.optionalBoolean(key: String): Boolean? =
        this[key] as? Boolean
}

private object JsonCodec {

    fun stringify(value: Any?): String {
        val sb = StringBuilder()
        writeValue(sb, value, indentLevel = 0)
        return sb.toString()
    }

    private fun writeValue(sb: StringBuilder, value: Any?, indentLevel: Int) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Int, is Long -> sb.append(value.toString())
            is Double -> {
                require(value.isFinite()) { "Cannot encode non-finite number: $value" }
                sb.append(value.toString())
            }
            is Float -> {
                require(value.isFinite()) { "Cannot encode non-finite number: $value" }
                sb.append(value.toString())
            }
            is String -> writeEscapedString(sb, value)
            is Map<*, *> -> {
                if (value.isEmpty()) {
                    sb.append("{}")
                    return
                }
                sb.append("{\n")
                val entries = value.entries.toList()
                entries.forEachIndexed { index, (k, v) ->
                    appendIndent(sb, indentLevel + 1)
                    writeEscapedString(sb, k.toString())
                    sb.append(": ")
                    writeValue(sb, v, indentLevel + 1)
                    if (index < entries.lastIndex) sb.append(",")
                    sb.append("\n")
                }
                appendIndent(sb, indentLevel)
                sb.append("}")
            }
            is List<*> -> {
                if (value.isEmpty()) {
                    sb.append("[]")
                    return
                }
                sb.append("[\n")
                value.forEachIndexed { index, item ->
                    appendIndent(sb, indentLevel + 1)
                    writeValue(sb, item, indentLevel + 1)
                    if (index < value.lastIndex) sb.append(",")
                    sb.append("\n")
                }
                appendIndent(sb, indentLevel)
                sb.append("]")
            }
            else -> error("Unsupported JSON value type: ${value::class.simpleName}")
        }
    }

    private fun appendIndent(sb: StringBuilder, level: Int) {
        repeat(level * 2) { sb.append(' ') }
    }

    private fun writeEscapedString(sb: StringBuilder, str: String) {
        sb.append('"')
        for (c in str) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c.code < 0x20) {
                    sb.append("\\u%04x".format(c.code))
                } else {
                    sb.append(c)
                }
            }
        }
        sb.append('"')
    }

    fun parse(json: String): Any? {
        val parser = Parser(json)
        val value = parser.parseValue()
        parser.skipWhitespace()
        require(parser.isAtEnd()) { "Unexpected trailing characters in JSON." }
        return value
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }

        fun parseValue(): Any? {
            skipWhitespace()
            require(!isAtEnd()) { "Unexpected end of JSON input." }
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected character '${src[pos]}' at position $pos.")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // consume '{'
            skipWhitespace()
            val result = linkedMapOf<String, Any?>()
            if (!isAtEnd() && src[pos] == '}') {
                pos++
                return result
            }
            while (true) {
                skipWhitespace()
                require(!isAtEnd() && src[pos] == '"') { "Expected string key at position $pos." }
                val key = parseString()
                skipWhitespace()
                require(!isAtEnd() && src[pos] == ':') { "Expected ':' at position $pos." }
                pos++
                val value = parseValue()
                result[key] = value
                skipWhitespace()
                require(!isAtEnd()) { "Unterminated JSON object." }
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return result
                    }
                    else -> error("Expected ',' or '}' at position $pos.")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // consume '['
            skipWhitespace()
            val result = mutableListOf<Any?>()
            if (!isAtEnd() && src[pos] == ']') {
                pos++
                return result
            }
            while (true) {
                result.add(parseValue())
                skipWhitespace()
                require(!isAtEnd()) { "Unterminated JSON array." }
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return result
                    }
                    else -> error("Expected ',' or ']' at position $pos.")
                }
            }
        }

        private fun parseString(): String {
            pos++ // consume opening '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(pos < src.length) { "Unterminated escape sequence." }
                        when (val escaped = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                require(pos + 4 <= src.length) { "Invalid unicode escape." }
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> error("Invalid escape '\\$escaped'.")
                        }
                    }
                    else -> sb.append(c)
                }
            }
            error("Unterminated string literal.")
        }

        private fun parseLiteral(expected: String, value: Any?): Any? {
            require(src.startsWith(expected, pos)) { "Expected '$expected' at position $pos." }
            pos += expected.length
            return value
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloating = false
            if (pos < src.length && src[pos] == '.') {
                isFloating = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloating = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloating) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }
    }
}
