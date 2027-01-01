package com.warbodi.smartalarmcalendar.data.repository

import com.warbodi.smartalarmcalendar.data.model.CalendarAssignment
import com.warbodi.smartalarmcalendar.data.model.Preset
import com.warbodi.smartalarmcalendar.data.model.PresetAlarm
import com.warbodi.smartalarmcalendar.data.model.PresetWithAlarms
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ExportedPreset(
    val exportId: Long,
    val preset: Preset,
    val alarms: List<PresetAlarm>
)

data class ExportedAssignment(
    val dateString: String,
    val presetExportId: Long,
    val presetName: String
)

data class ExportedDismissedAlarm(
    val dateString: String,
    val presetExportId: Long,
    val presetName: String,
    val hour: Int,
    val minute: Int,
    val label: String
)

data class ParsedBackup(
    val presets: List<ExportedPreset>,
    val assignments: List<ExportedAssignment>,
    val dismissedAlarms: List<ExportedDismissedAlarm> = emptyList()
)

object PresetJsonExporter {

    private const val BACKUP_VERSION = 2

    fun exportToJson(
        presets: List<PresetWithAlarms>,
        assignments: List<CalendarAssignment> = emptyList(),
        dismissedEarlyKeys: Set<String> = emptySet(),
        fromDate: LocalDate = LocalDate.now()
    ): String {
        val fromDateStr = fromDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val presetsById = presets.associateBy { it.preset.id }
        val alarmsById = presets.flatMap { p ->
            p.alarms.map { it.id to (p to it) }
        }.toMap()

        val root = JSONObject()
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", Instant.now().toString())
        root.put("assignmentsFrom", fromDateStr)

        val presetsArray = JSONArray()
        for (presetWithAlarms in presets) {
            val presetObj = JSONObject()
            presetObj.put("exportId", presetWithAlarms.preset.id)
            presetObj.put("name", presetWithAlarms.preset.name)
            presetObj.put("colorHex", presetWithAlarms.preset.colorHex)
            presetObj.put("description", presetWithAlarms.preset.description)

            val alarmsArray = JSONArray()
            for (alarm in presetWithAlarms.alarms.sortedWith(compareBy({ it.hour }, { it.minute }, { it.label }))) {
                val alarmObj = JSONObject()
                alarmObj.put("hour", alarm.hour)
                alarmObj.put("minute", alarm.minute)
                alarmObj.put("label", alarm.label)
                alarmObj.put("isEnabled", alarm.isEnabled)
                alarmsArray.put(alarmObj)
            }
            presetObj.put("alarms", alarmsArray)
            presetsArray.put(presetObj)
        }
        root.put("presets", presetsArray)

        val assignmentsArray = JSONArray()
        assignments
            .filter { it.dateString >= fromDateStr && presetsById.containsKey(it.presetId) }
            .sortedWith(compareBy({ it.dateString }, { it.presetId }))
            .forEach { assignment ->
                val obj = JSONObject()
                obj.put("date", assignment.dateString)
                obj.put("presetExportId", assignment.presetId)
                obj.put("presetName", presetsById[assignment.presetId]?.preset?.name ?: "")
                assignmentsArray.put(obj)
            }
        root.put("assignments", assignmentsArray)

        val dismissedArray = JSONArray()
        dismissedEarlyKeys.forEach { key ->
            val dateStr = key.substringBefore("_", "")
            val alarmId = key.substringAfter("_", "").toLongOrNull() ?: return@forEach
            if (dateStr < fromDateStr) return@forEach
            val (presetWithAlarms, alarm) = alarmsById[alarmId] ?: return@forEach
            val obj = JSONObject()
            obj.put("date", dateStr)
            obj.put("presetExportId", presetWithAlarms.preset.id)
            obj.put("presetName", presetWithAlarms.preset.name)
            obj.put("hour", alarm.hour)
            obj.put("minute", alarm.minute)
            obj.put("label", alarm.label)
            dismissedArray.put(obj)
        }
        root.put("dismissedAlarms", dismissedArray)

        return root.toString(2)
    }

    fun parseBackupFromJson(rawJson: String): ParsedBackup {
        val cleanJson = rawJson.removePrefix("\uFEFF").trim()
        val root = JSONObject(cleanJson)
        val presetsArray = root.optJSONArray("presets") ?: return ParsedBackup(emptyList(), emptyList())

        val presetsResult = mutableListOf<ExportedPreset>()
        for (i in 0 until presetsArray.length()) {
            val presetObj = presetsArray.getJSONObject(i)
            val exportId = if (presetObj.has("exportId") && !presetObj.isNull("exportId")) {
                presetObj.optLong("exportId", (i + 1).toLong())
            } else {
                presetObj.optLong("id", (i + 1).toLong())
            }
            val name = presetObj.optString("name", "Preset").trim().ifBlank { "Preset" }
            val colorHex = presetObj.optString("colorHex", "#3F51B5").trim().ifBlank { "#3F51B5" }
            val description = presetObj.optString("description", "").trim()

            val preset = Preset(
                name = name,
                colorHex = colorHex,
                description = description
            )

            val alarmsList = mutableListOf<PresetAlarm>()
            val alarmsArray = presetObj.optJSONArray("alarms")
            if (alarmsArray != null) {
                for (j in 0 until alarmsArray.length()) {
                    val alarmObj = alarmsArray.getJSONObject(j)
                    val hour = alarmObj.optInt("hour", 7)
                    val minute = alarmObj.optInt("minute", 0)
                    val label = alarmObj.optString("label", "").trim()
                    val isEnabled = alarmObj.optBoolean("isEnabled", true)

                    alarmsList.add(
                        PresetAlarm(
                            hour = hour.coerceIn(0, 23),
                            minute = minute.coerceIn(0, 59),
                            label = label,
                            isEnabled = isEnabled
                        )
                    )
                }
            }

            presetsResult.add(ExportedPreset(exportId, preset, alarmsList))
        }

        val assignmentsResult = mutableListOf<ExportedAssignment>()
        val assignmentsArray = root.optJSONArray("assignments")
        if (assignmentsArray != null) {
            for (i in 0 until assignmentsArray.length()) {
                val obj = assignmentsArray.getJSONObject(i)
                val dateStr = obj.optString("date", "").ifBlank { obj.optString("dateString", "") }.trim()
                val presetExportId = when {
                    obj.has("presetExportId") && !obj.isNull("presetExportId") -> obj.optLong("presetExportId", -1L)
                    obj.has("presetId") && !obj.isNull("presetId") -> obj.optLong("presetId", -1L)
                    else -> -1L
                }
                val presetName = obj.optString("presetName", "").trim()
                val isValidDate = isValidIsoDate(dateStr)
                if (isValidDate && (presetExportId != -1L || presetName.isNotBlank())) {
                    assignmentsResult.add(ExportedAssignment(dateStr, presetExportId, presetName))
                }
            }
        }

        val dismissedResult = mutableListOf<ExportedDismissedAlarm>()
        val dismissedArray = root.optJSONArray("dismissedAlarms")
        if (dismissedArray != null) {
            for (i in 0 until dismissedArray.length()) {
                val obj = dismissedArray.getJSONObject(i)
                val dateStr = obj.optString("date", "").trim()
                val presetExportId = obj.optLong("presetExportId", -1L)
                val presetName = obj.optString("presetName", "").trim()
                val hour = obj.optInt("hour", -1)
                val minute = obj.optInt("minute", -1)
                val label = obj.optString("label", "").trim()
                if (isValidIsoDate(dateStr) && hour in 0..23 && minute in 0..59) {
                    dismissedResult.add(
                        ExportedDismissedAlarm(dateStr, presetExportId, presetName, hour, minute, label)
                    )
                }
            }
        }

        return ParsedBackup(presetsResult, assignmentsResult, dismissedResult)
    }

    private fun isValidIsoDate(dateStr: String): Boolean {
        if (dateStr.isBlank()) return false
        return try {
            LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
            true
        } catch (_: Exception) {
            false
        }
    }
}
