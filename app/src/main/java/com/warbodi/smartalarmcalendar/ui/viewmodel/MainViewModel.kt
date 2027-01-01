package com.warbodi.smartalarmcalendar.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.warbodi.smartalarmcalendar.data.model.Preset
import com.warbodi.smartalarmcalendar.data.model.PresetAlarm
import com.warbodi.smartalarmcalendar.data.model.PresetWithAlarms
import com.warbodi.smartalarmcalendar.data.repository.AlarmRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AlarmRepository(application)
    private val prefs = application.getSharedPreferences("smart_alarm_prefs", Context.MODE_PRIVATE)

    val presetsWithAlarms: StateFlow<List<PresetWithAlarms>> = repository.allPresetsWithAlarms
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val calendarAssignmentsMap: StateFlow<Map<String, List<Long>>> = repository.allCalendarAssignments
        .map { list -> list.groupBy({ it.dateString }, { it.presetId }) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val dismissedEarlySet: StateFlow<Set<String>> = com.warbodi.smartalarmcalendar.alarm.AlarmScheduler.dismissedEarlySet
    val scheduledTestAlarmMillis: StateFlow<Long?> = com.warbodi.smartalarmcalendar.alarm.AlarmScheduler.scheduledTestAlarmMillis

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _appThemeMode = MutableStateFlow(prefs.getString("app_theme_mode", "system") ?: "system")
    val appThemeMode: StateFlow<String> = _appThemeMode.asStateFlow()

    private val _navBarMarginHorizontal = MutableStateFlow(prefs.getInt("nav_bar_margin_horizontal", 20))
    val navBarMarginHorizontal: StateFlow<Int> = _navBarMarginHorizontal.asStateFlow()

    private val _navBarCornerRadius = MutableStateFlow(prefs.getInt("nav_bar_corner_radius", 32))
    val navBarCornerRadius: StateFlow<Int> = _navBarCornerRadius.asStateFlow()

    private val _navBarPaddingVertical = MutableStateFlow(prefs.getInt("nav_bar_padding_vertical", 10))
    val navBarPaddingVertical: StateFlow<Int> = _navBarPaddingVertical.asStateFlow()

    private val _navBarInnerThickness = MutableStateFlow(prefs.getInt("nav_bar_inner_thickness", 2))
    val navBarInnerThickness: StateFlow<Int> = _navBarInnerThickness.asStateFlow()

    private val _editingPreset = MutableStateFlow<PresetWithAlarms?>(null)
    val editingPreset: StateFlow<PresetWithAlarms?> = _editingPreset.asStateFlow()

    init {
        com.warbodi.smartalarmcalendar.alarm.AlarmScheduler.loadDismissedEarlySet(application)
        // Populate sample presets ONLY ONCE on very first launch
        val hasRunFirstLaunch = prefs.getBoolean("has_run_first_launch", false)
        if (!hasRunFirstLaunch) {
            prefs.edit().putBoolean("has_run_first_launch", true).apply()
            viewModelScope.launch {
                createSamplePresets()
            }
        } else {
            viewModelScope.launch {
                repository.refreshAlarmsAndPreAlarms()
            }
        }
    }

    fun refreshAlarms() {
        viewModelScope.launch {
            repository.refreshAlarmsAndPreAlarms()
        }
    }

    fun setAppThemeMode(mode: String) {
        prefs.edit().putString("app_theme_mode", mode).apply()
        _appThemeMode.value = mode
    }

    fun updateNavBarDimensions(marginHorizontal: Int, cornerRadius: Int, paddingVertical: Int, innerThickness: Int) {
        prefs.edit()
            .putInt("nav_bar_margin_horizontal", marginHorizontal)
            .putInt("nav_bar_corner_radius", cornerRadius)
            .putInt("nav_bar_padding_vertical", paddingVertical)
            .putInt("nav_bar_inner_thickness", innerThickness)
            .apply()
        _navBarMarginHorizontal.value = marginHorizontal
        _navBarCornerRadius.value = cornerRadius
        _navBarPaddingVertical.value = paddingVertical
        _navBarInnerThickness.value = innerThickness
    }

    fun setSelectedDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun setEditingPreset(presetWithAlarms: PresetWithAlarms?) {
        _editingPreset.value = presetWithAlarms
    }

    fun assignPresetToDate(date: LocalDate, presetId: Long) {
        viewModelScope.launch {
            val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            repository.assignPresetToDate(dateStr, presetId)
        }
    }

    fun assignPresetToDates(dates: List<LocalDate>, presetId: Long) {
        viewModelScope.launch {
            val dateStrings = dates.map { it.format(DateTimeFormatter.ISO_LOCAL_DATE) }
            repository.assignPresetToDates(dateStrings, presetId)
        }
    }

    fun applyPatternAssignments(assignments: List<Pair<LocalDate, Long?>>) {
        viewModelScope.launch {
            val mapped = assignments.map { (date, presetId) ->
                date.format(DateTimeFormatter.ISO_LOCAL_DATE) to presetId
            }
            repository.applyPatternAssignments(mapped)
        }
    }

    fun removePresetFromDate(date: LocalDate, presetId: Long) {
        viewModelScope.launch {
            val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            repository.removePresetFromDate(dateStr, presetId)
        }
    }

    fun removeAllPresetsFromDate(date: LocalDate) {
        viewModelScope.launch {
            val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            repository.removeAllPresetsFromDate(dateStr)
        }
    }

    fun savePreset(preset: Preset, alarms: List<PresetAlarm>) {
        viewModelScope.launch {
            repository.savePresetWithAlarms(preset, alarms)
            _editingPreset.value = null
        }
    }

    fun deletePreset(preset: Preset) {
        viewModelScope.launch {
            repository.deletePreset(preset)
        }
    }

    fun toggleAlarmState(date: LocalDate, alarm: PresetAlarm, isEnabled: Boolean) {
        viewModelScope.launch {
            val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            repository.toggleAlarmEnabled(dateStr, alarm, isEnabled)
        }
    }

    fun triggerTemporaryTestAlarm(context: Context): Boolean {
        val scheduledTime = com.warbodi.smartalarmcalendar.alarm.AlarmScheduler.scheduleTestAlarm(context)
        return if (scheduledTime != null) {
            val formatted = scheduledTime.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
            android.widget.Toast.makeText(
                context,
                context.getString(com.warbodi.smartalarmcalendar.R.string.test_alarm_scheduled, formatted),
                android.widget.Toast.LENGTH_LONG
            ).show()
            true
        } else {
            android.widget.Toast.makeText(
                context,
                context.getString(com.warbodi.smartalarmcalendar.R.string.test_alarm_permission_needed),
                android.widget.Toast.LENGTH_LONG
            ).show()
            false
        }
    }

    fun cancelTemporaryTestAlarm(context: Context) {
        com.warbodi.smartalarmcalendar.alarm.AlarmScheduler.cancelTestAlarm(context)
        android.widget.Toast.makeText(
            context,
            context.getString(com.warbodi.smartalarmcalendar.R.string.test_alarm_cancelled),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    fun exportPresets(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val today = LocalDate.now()
                val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val presets = repository.getAllPresetsWithAlarmsSync()
                val assignments = repository.getAssignmentsFromDateSync(todayStr)
                com.warbodi.smartalarmcalendar.alarm.AlarmScheduler.loadDismissedEarlySet(context)
                val dismissedEarlyKeys = com.warbodi.smartalarmcalendar.alarm.AlarmScheduler.dismissedEarlySet.value
                val jsonText = com.warbodi.smartalarmcalendar.data.repository.PresetJsonExporter.exportToJson(
                    presets = presets,
                    assignments = assignments,
                    dismissedEarlyKeys = dismissedEarlyKeys,
                    fromDate = today
                )
                val outputStream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Unable to open output stream")
                outputStream.use { os ->
                    os.write(jsonText.toByteArray(Charsets.UTF_8))
                    os.flush()
                }
                android.widget.Toast.makeText(
                    context,
                    context.getString(
                        com.warbodi.smartalarmcalendar.R.string.export_backup_success,
                        presets.size,
                        assignments.size
                    ),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                e.printStackTrace()
                android.widget.Toast.makeText(
                    context,
                    context.getString(com.warbodi.smartalarmcalendar.R.string.export_failed),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun importPresets(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)?.use { isStream ->
                    isStream.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""

                if (jsonText.isNotBlank()) {
                    val backup = com.warbodi.smartalarmcalendar.data.repository.PresetJsonExporter.parseBackupFromJson(jsonText)
                    val result = repository.importBackup(backup)
                    val message = when {
                        result.reusedPresetsCount > 0 && result.importedAssignmentsCount > 0 ->
                            context.getString(
                                com.warbodi.smartalarmcalendar.R.string.import_backup_dedup_success,
                                result.newPresetsCount,
                                result.reusedPresetsCount,
                                result.importedAssignmentsCount
                            )
                        result.importedAssignmentsCount > 0 ->
                            context.getString(
                                com.warbodi.smartalarmcalendar.R.string.import_backup_success,
                                result.newPresetsCount,
                                result.importedAssignmentsCount
                            )
                        result.reusedPresetsCount > 0 ->
                            context.getString(
                                com.warbodi.smartalarmcalendar.R.string.import_presets_dedup_success,
                                result.newPresetsCount,
                                result.reusedPresetsCount
                            )
                        else ->
                            context.getString(
                                com.warbodi.smartalarmcalendar.R.string.import_success,
                                result.newPresetsCount
                            )
                    }
                    android.widget.Toast.makeText(
                        context,
                        message,
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                android.widget.Toast.makeText(
                    context,
                    context.getString(com.warbodi.smartalarmcalendar.R.string.import_failed),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private suspend fun createSamplePresets() {
        val preset1 = Preset(
            name = "Turno Mattina",
            colorHex = "#E53935", // Red
            description = "Sveglie per il turno di mattina"
        )
        val alarms1 = listOf(
            PresetAlarm(hour = 6, minute = 0),
            PresetAlarm(hour = 6, minute = 15),
            PresetAlarm(hour = 6, minute = 30)
        )
        repository.savePresetWithAlarms(preset1, alarms1)

        val preset2 = Preset(
            name = "Turno Pomeriggio",
            colorHex = "#1E88E5", // Blue
            description = "Sveglie per il turno pomeridiano"
        )
        val alarms2 = listOf(
            PresetAlarm(hour = 12, minute = 30)
        )
        repository.savePresetWithAlarms(preset2, alarms2)

        val preset3 = Preset(
            name = "Giorno Libero",
            colorHex = "#43A047", // Green
            description = "Sveglia rilassata"
        )
        val alarms3 = listOf(
            PresetAlarm(hour = 9, minute = 30)
        )
        repository.savePresetWithAlarms(preset3, alarms3)
    }
}
