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

data class ParsedBackup(
    val presets: List<ExportedPreset>,
    val assignments: List<ExportedAssignment>
)

object PresetJsonExporter {

    private const val BACKUP_VERSION = 2

    fun exportToJson(
        presets: List<PresetWithAlarms>,
        assignments: List<CalendarAssignment> = emptyList(),
        fromDate: LocalDate = LocalDate.now()
    ): String {
        val fromDateStr = fromDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val presetsById = presets.associateBy { it.preset.id }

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
            for (alarm in presetWithAlarms.alarms) {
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

        return root.toString(2)
    }

    fun parseBackupFromJson(jsonString: String): ParsedBackup {
        val root = JSONObject(jsonString)
        val presetsArray = root.optJSONArray("presets") ?: return ParsedBackup(emptyList(), emptyList())

        val presetsResult = mutableListOf<ExportedPreset>()
        for (i in 0 until presetsArray.length()) {
            val presetObj = presetsArray.getJSONObject(i)
            val exportId = presetObj.optLong("exportId", (i + 1).toLong())
            val name = presetObj.optString("name", "Preset")
            val colorHex = presetObj.optString("colorHex", "#3F51B5")
            val description = presetObj.optString("description", "")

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
                    val label = alarmObj.optString("label", "")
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
                val dateStr = obj.optString("date", "")
                val presetExportId = obj.optLong("presetExportId", -1L)
                val presetName = obj.optString("presetName", "")
                val isValidDate = try {
                    LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
                    true
                } catch (_: Exception) {
                    false
                }
                if (isValidDate && (presetExportId != -1L || presetName.isNotBlank())) {
                    assignmentsResult.add(ExportedAssignment(dateStr, presetExportId, presetName))
                }
            }
        }

        return ParsedBackup(presetsResult, assignmentsResult)
    }
}
