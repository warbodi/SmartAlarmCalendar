package com.warbodi.smartalarmcalendar.data.repository

import android.content.Context
import com.warbodi.smartalarmcalendar.alarm.AlarmScheduler
import com.warbodi.smartalarmcalendar.data.db.AppDatabase
import com.warbodi.smartalarmcalendar.data.model.CalendarAssignment
import com.warbodi.smartalarmcalendar.data.model.Preset
import com.warbodi.smartalarmcalendar.data.model.PresetAlarm
import com.warbodi.smartalarmcalendar.data.model.PresetWithAlarms
import com.warbodi.smartalarmcalendar.widget.SmartAlarmWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class ImportResult(
    val newPresetsCount: Int,
    val reusedPresetsCount: Int,
    val importedAssignmentsCount: Int
)

class AlarmRepository(private val context: Context) {

    private val database = AppDatabase.getInstance(context)
    private val presetDao = database.presetDao()
    private val calendarDao = database.calendarDao()

    val allPresetsWithAlarms: Flow<List<PresetWithAlarms>> = presetDao.getAllPresetsWithAlarms()
    val allCalendarAssignments: Flow<List<CalendarAssignment>> = calendarDao.getAllAssignments()

    fun getPresetWithAlarmsById(presetId: Long): Flow<PresetWithAlarms?> {
        return presetDao.getPresetWithAlarmsById(presetId)
    }

    suspend fun getAllPresetsWithAlarmsSync(): List<PresetWithAlarms> {
        return presetDao.getAllPresetsWithAlarmsSync()
    }

    suspend fun getAssignmentsFromDateSync(startDateString: String): List<CalendarAssignment> {
        return calendarDao.getAssignmentsFromDateSync(startDateString)
    }

    suspend fun importBackup(backup: ParsedBackup): ImportResult = withContext(Dispatchers.IO) {
        val knownPresets = presetDao.getAllPresetsWithAlarmsSync().toMutableList()
        val exportIdToTargetId = mutableMapOf<Long, Long>()
        val nameToTargetId = mutableMapOf<String, Long>()

        var newPresetsCount = 0
        var reusedPresetsCount = 0

        for (item in backup.presets) {
            val cleanedAlarms = item.alarms.map {
                it.copy(
                    id = 0,
                    presetId = 0,
                    label = cleanLegacyLabel(it.label)
                )
            }
            val normalizedName = item.preset.name.trim().lowercase()
            val normalizedColor = item.preset.colorHex.trim().lowercase()
            val normalizedDesc = item.preset.description.trim()
            val strictAlarmsKey = strictAlarmSignature(cleanedAlarms)
            val looseAlarmsKey = looseAlarmSignature(cleanedAlarms)

            // 1) Exact match (name, color, description, alarms including isEnabled)
            // 2) Same name & same alarms (including isEnabled)
            // 3) Same name & same alarm times/labels (avoids duplicates on re-import)
            val existingMatch = knownPresets.firstOrNull { existing ->
                existing.preset.name.trim().lowercase() == normalizedName &&
                    existing.preset.colorHex.trim().lowercase() == normalizedColor &&
                    existing.preset.description.trim() == normalizedDesc &&
                    strictAlarmSignature(existing.alarms) == strictAlarmsKey
            } ?: knownPresets.firstOrNull { existing ->
                existing.preset.name.trim().lowercase() == normalizedName &&
                    strictAlarmSignature(existing.alarms) == strictAlarmsKey
            } ?: knownPresets.firstOrNull { existing ->
                existing.preset.name.trim().lowercase() == normalizedName &&
                    looseAlarmSignature(existing.alarms) == looseAlarmsKey
            }

            val targetPresetId: Long
            if (existingMatch != null) {
                targetPresetId = existingMatch.preset.id
                reusedPresetsCount++
            } else {
                targetPresetId = presetDao.insertPreset(
                    item.preset.copy(
                        id = 0,
                        name = item.preset.name.trim(),
                        colorHex = item.preset.colorHex.trim(),
                        description = item.preset.description.trim()
                    )
                )
                val alarmsToInsert = cleanedAlarms.map { it.copy(presetId = targetPresetId) }
                val insertedAlarmIds = if (alarmsToInsert.isNotEmpty()) {
                    presetDao.insertAlarms(alarmsToInsert)
                } else {
                    emptyList()
                }
                val persistedAlarms = alarmsToInsert.zip(insertedAlarmIds) { alarm, id ->
                    alarm.copy(id = id)
                }
                knownPresets.add(
                    PresetWithAlarms(
                        preset = item.preset.copy(
                            id = targetPresetId,
                            name = item.preset.name.trim(),
                            colorHex = item.preset.colorHex.trim(),
                            description = item.preset.description.trim()
                        ),
                        alarms = persistedAlarms
                    )
                )
                newPresetsCount++
            }

            exportIdToTargetId[item.exportId] = targetPresetId
            nameToTargetId[normalizedName] = targetPresetId
        }

        val assignmentsToInsert = backup.assignments.mapNotNull { entry ->
            val mappedPresetId = exportIdToTargetId[entry.presetExportId]
                ?: nameToTargetId[entry.presetName.trim().lowercase()]
                ?: return@mapNotNull null
            CalendarAssignment(
                dateString = entry.dateString,
                presetId = mappedPresetId
            )
        }.distinct()

        if (assignmentsToInsert.isNotEmpty()) {
            calendarDao.insertAssignments(assignmentsToInsert)
        }

        val knownPresetsById = knownPresets.associateBy { it.preset.id }
        backup.dismissedAlarms.forEach { dismissed ->
            val mappedPresetId = exportIdToTargetId[dismissed.presetExportId]
                ?: nameToTargetId[dismissed.presetName.trim().lowercase()]
                ?: return@forEach
            val preset = knownPresetsById[mappedPresetId] ?: return@forEach
            val matchingAlarm = preset.alarms.firstOrNull {
                it.hour == dismissed.hour &&
                    it.minute == dismissed.minute &&
                    cleanLegacyLabel(it.label) == cleanLegacyLabel(dismissed.label)
            } ?: return@forEach
            AlarmScheduler.markAlarmDismissedEarly(context, dismissed.dateString, matchingAlarm.id)
        }

        AlarmScheduler.rescheduleAllAlarms(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)

        ImportResult(
            newPresetsCount = newPresetsCount,
            reusedPresetsCount = reusedPresetsCount,
            importedAssignmentsCount = assignmentsToInsert.size
        )
    }

    private fun cleanLegacyLabel(label: String): String {
        return label
            .replace("(Già suonata)", "")
            .replace("Già suonata", "")
            .trim()
    }

    private fun strictAlarmSignature(alarms: List<PresetAlarm>): List<String> {
        return alarms
            .map { "${it.hour}:${it.minute}:${cleanLegacyLabel(it.label).lowercase()}:${it.isEnabled}" }
            .sorted()
    }

    private fun looseAlarmSignature(alarms: List<PresetAlarm>): List<String> {
        return alarms
            .map { "${it.hour}:${it.minute}:${cleanLegacyLabel(it.label).lowercase()}" }
            .sorted()
    }

    suspend fun cleanCorruptedData() {
        val presets = presetDao.getAllPresetsWithAlarmsSync()
        for (presetWithAlarms in presets) {
            for (alarm in presetWithAlarms.alarms) {
                val cleanLabel = alarm.label
                    .replace("(Già suonata)", "")
                    .replace("Già suonata", "")
                    .trim()

                if (cleanLabel != alarm.label) {
                    presetDao.updateAlarm(alarm.copy(label = cleanLabel))
                }
            }
        }
    }

    suspend fun refreshAlarmsAndPreAlarms() {
        cleanCorruptedData()
        AlarmScheduler.rescheduleAllAlarms(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)
    }

    suspend fun savePresetWithAlarms(preset: Preset, alarms: List<PresetAlarm>): Long {
        if (preset.id != 0L) {
            val existingPreset = presetDao.getPresetWithAlarmsByIdSync(preset.id)
            if (existingPreset != null) {
                val allAssignments = calendarDao.getAllAssignmentsSync()
                val assignedDates = allAssignments.filter { it.presetId == preset.id }.map { it.dateString }
                for (dateStr in assignedDates) {
                    existingPreset.alarms.forEach { alarm ->
                        AlarmScheduler.cancelAlarmForDate(context, dateStr, alarm.id)
                    }
                }
            }
            presetDao.updatePreset(preset)
        }

        val presetId = if (preset.id == 0L) presetDao.insertPreset(preset) else preset.id

        // Remove previous alarms and insert updated list
        presetDao.deleteAlarmsByPresetId(presetId)
        val updatedAlarms = alarms.map {
            it.copy(
                presetId = presetId,
                label = it.label.replace("(Già suonata)", "").replace("Già suonata", "").trim()
            )
        }
        presetDao.insertAlarms(updatedAlarms)

        // Reschedule alarms, pre-alarms and widget
        AlarmScheduler.rescheduleAllAlarms(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)

        return presetId
    }

    suspend fun deletePreset(preset: Preset) {
        val existingPreset = presetDao.getPresetWithAlarmsByIdSync(preset.id)
        if (existingPreset != null) {
            val allAssignments = calendarDao.getAllAssignmentsSync()
            val assignedDates = allAssignments.filter { it.presetId == preset.id }.map { it.dateString }
            for (dateStr in assignedDates) {
                existingPreset.alarms.forEach { alarm ->
                    AlarmScheduler.cancelAlarmForDate(context, dateStr, alarm.id)
                }
            }
        }
        presetDao.deletePreset(preset)
        AlarmScheduler.rescheduleAllAlarms(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)
    }

    suspend fun assignPresetToDate(dateString: String, presetId: Long) {
        val assignment = CalendarAssignment(dateString = dateString, presetId = presetId)
        calendarDao.insertAssignment(assignment)

        // Schedule new alarms for this date
        val newPreset = presetDao.getPresetWithAlarmsByIdSync(presetId)
        newPreset?.alarms?.forEach { alarm ->
            if (alarm.isEnabled) {
                AlarmScheduler.scheduleAlarmForDate(context, dateString, alarm, newPreset.preset.colorHex)
            }
        }

        AlarmScheduler.scheduleNextUpcomingPreAlarm(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)
    }

    suspend fun assignPresetToDates(dateStrings: List<String>, presetId: Long) {
        val newPreset = presetDao.getPresetWithAlarmsByIdSync(presetId) ?: return

        for (dateStr in dateStrings) {
            val assignment = CalendarAssignment(dateString = dateStr, presetId = presetId)
            calendarDao.insertAssignment(assignment)

            newPreset.alarms.forEach { alarm ->
                if (alarm.isEnabled) {
                    AlarmScheduler.scheduleAlarmForDate(context, dateStr, alarm, newPreset.preset.colorHex)
                }
            }
        }

        AlarmScheduler.scheduleNextUpcomingPreAlarm(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)
    }

    suspend fun applyPatternAssignments(assignments: List<Pair<String, Long?>>) {
        val presetsById = presetDao.getAllPresetsWithAlarmsSync().associateBy { it.preset.id }

        for ((dateStr, presetId) in assignments) {
            val existing = calendarDao.getAssignmentsForDateSync(dateStr)
            for (old in existing) {
                presetsById[old.presetId]?.alarms?.forEach { alarm ->
                    AlarmScheduler.cancelAlarmForDate(context, dateStr, alarm.id)
                }
            }
            calendarDao.deleteAssignmentsForDate(dateStr)

            if (presetId != null) {
                val newPreset = presetsById[presetId] ?: continue
                calendarDao.insertAssignment(CalendarAssignment(dateString = dateStr, presetId = presetId))
                newPreset.alarms.forEach { alarm ->
                    if (alarm.isEnabled) {
                        AlarmScheduler.scheduleAlarmForDate(context, dateStr, alarm, newPreset.preset.colorHex)
                    }
                }
            }
        }

        AlarmScheduler.scheduleNextUpcomingPreAlarm(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)
    }

    suspend fun removePresetFromDate(dateString: String, presetId: Long) {
        val preset = presetDao.getPresetWithAlarmsByIdSync(presetId)
        preset?.alarms?.forEach { alarm ->
            AlarmScheduler.cancelAlarmForDate(context, dateString, alarm.id)
        }
        calendarDao.deleteAssignment(dateString, presetId)

        AlarmScheduler.scheduleNextUpcomingPreAlarm(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)
    }

    suspend fun removeAllPresetsFromDate(dateString: String) {
        val assignments = calendarDao.getAssignmentsForDateSync(dateString)
        for (assignment in assignments) {
            val preset = presetDao.getPresetWithAlarmsByIdSync(assignment.presetId)
            preset?.alarms?.forEach { alarm ->
                AlarmScheduler.cancelAlarmForDate(context, dateString, alarm.id)
            }
        }
        calendarDao.deleteAssignmentsForDate(dateString)

        AlarmScheduler.scheduleNextUpcomingPreAlarm(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)
    }

    suspend fun toggleAlarmEnabled(dateString: String, alarm: PresetAlarm, isEnabled: Boolean) {
        val presetWithAlarms = presetDao.getPresetWithAlarmsByIdSync(alarm.presetId)
        val colorHex = presetWithAlarms?.preset?.colorHex ?: "#E53935"

        if (isEnabled) {
            AlarmScheduler.unmarkAlarmDismissedEarly(context, dateString, alarm.id)
            AlarmScheduler.scheduleAlarmForDate(context, dateString, alarm, colorHex)
        } else {
            AlarmScheduler.markAlarmDismissedEarly(context, dateString, alarm.id)
            AlarmScheduler.cancelAlarmForDate(context, dateString, alarm.id)
        }

        AlarmScheduler.scheduleNextUpcomingPreAlarm(context)
        SmartAlarmWidgetProvider.updateAllWidgets(context)
    }
}
