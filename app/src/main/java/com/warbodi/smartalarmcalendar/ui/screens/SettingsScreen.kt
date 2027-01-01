package com.warbodi.smartalarmcalendar.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.warbodi.smartalarmcalendar.R
import com.warbodi.smartalarmcalendar.alarm.AlarmScheduler
import com.warbodi.smartalarmcalendar.alarm.XiaomiPermissionHelper
import com.warbodi.smartalarmcalendar.ui.LocalFloatingNavBarPadding

@Composable
fun SettingsScreen(
    onThemeModeChanged: (String) -> Unit = {},
    onExportPresets: (Uri) -> Unit = {},
    onImportPresets: (Uri) -> Unit = {},
    onNavBarDimensionsChanged: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val prefs = remember { context.getSharedPreferences("smart_alarm_prefs", Context.MODE_PRIVATE) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportPresets(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportPresets(uri)
        }
    }

    var appLanguage by remember {
        val currentLocales = AppCompatDelegate.getApplicationLocales()
        val tag = if (!currentLocales.isEmpty) currentLocales[0]?.language ?: "system" else "system"
        mutableStateOf(prefs.getString("app_language_tag", tag) ?: "system")
    }

    var appTheme by remember { mutableStateOf(prefs.getString("app_theme_mode", "system") ?: "system") }
    var marginHorizontal by remember { mutableIntStateOf(prefs.getInt("nav_bar_margin_horizontal", 20)) }
    var cornerRadius by remember { mutableIntStateOf(prefs.getInt("nav_bar_corner_radius", 32)) }
    var paddingVertical by remember { mutableIntStateOf(prefs.getInt("nav_bar_padding_vertical", 10)) }
    var innerThickness by remember { mutableIntStateOf(prefs.getInt("nav_bar_inner_thickness", 2)) }
    val defaultMsg = stringResource(R.string.default_alarm_msg)
    var alarmMessage by remember { mutableStateOf(prefs.getString("alarm_custom_message", defaultMsg) ?: defaultMsg) }
    val bottomPadding = LocalFloatingNavBarPadding.current
    var ringtoneUri by remember { mutableStateOf(prefs.getString("alarm_ringtone_uri", "") ?: "") }
    var ringtoneName by remember { mutableStateOf(getAudioTitle(context, ringtoneUri)) }
    var enablePreAlarm by remember { mutableStateOf(prefs.getBoolean("enable_pre_alarm", true)) }
    var preAlarmLeadMinutes by remember {
        mutableIntStateOf(
            prefs.getInt(
                AlarmScheduler.PRE_ALARM_LEAD_MINUTES_KEY,
                AlarmScheduler.DEFAULT_PRE_ALARM_LEAD_MINUTES
            )
        )
    }
    var enableVibration by remember { mutableStateOf(prefs.getBoolean("enable_vibration", true)) }
    var snoozeMinutes by remember { mutableIntStateOf(prefs.getInt("snooze_minutes", 10)) }

    var previewRingtone by remember { mutableStateOf<Ringtone?>(null) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                previewRingtone?.stop()
            } catch (_: Exception) {
            }
            previewRingtone = null
            isPreviewPlaying = false
        }
    }

    var canDrawOverlays by remember { mutableStateOf(isPreview || Settings.canDrawOverlays(context)) }
    var canScheduleExact by remember {
        mutableStateOf(
            if (isPreview) true else canScheduleExactAlarmsSafely(context)
        )
    }
    var isIgnoringBattery by remember {
        mutableStateOf(
            if (isPreview) true else isIgnoringBatteryOptimizationsSafely(context)
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    if (!isPreview) {
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    canDrawOverlays = Settings.canDrawOverlays(context)
                    canScheduleExact = canScheduleExactAlarmsSafely(context)
                    isIgnoringBattery = isIgnoringBatteryOptimizationsSafely(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    val ringtonePickerTitle = stringResource(R.string.select_ringtone_title)
    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val uriString = uri?.toString() ?: ""
            ringtoneUri = uriString
            ringtoneName = getAudioTitle(context, uriString)
            prefs.edit { putString("alarm_ringtone_uri", uriString) }
        }
    }

    // Section expansion states (only Alarm expanded by default to keep the screen clean)
    var alarmExpanded by rememberSaveable { mutableStateOf(true) }
    var themeExpanded by rememberSaveable { mutableStateOf(false) }
    var navBarExpanded by rememberSaveable { mutableStateOf(false) }
    var languageExpanded by rememberSaveable { mutableStateOf(false) }
    var backupExpanded by rememberSaveable { mutableStateOf(false) }
    var permissionsExpanded by rememberSaveable { mutableStateOf(false) }

    val themeOptions = listOf(
        ThemeOption("system", stringResource(R.string.theme_system), icon = Icons.Default.AutoAwesome),
        ThemeOption("pure_black", stringResource(R.string.theme_pure_black), icon = Icons.Default.Contrast),
        ThemeOption("blue", stringResource(R.string.theme_blue), swatch = Color(0xFF1976D2)),
        ThemeOption("green", stringResource(R.string.theme_green), swatch = Color(0xFF388E3C)),
        ThemeOption("red", stringResource(R.string.theme_red), swatch = Color(0xFFD32F2F)),
        ThemeOption("orange", stringResource(R.string.theme_orange), swatch = Color(0xFFF57C00)),
        ThemeOption("light", stringResource(R.string.theme_light), icon = Icons.Default.LightMode),
        ThemeOption("dark", stringResource(R.string.theme_dark), icon = Icons.Default.DarkMode)
    )
    val currentThemeLabel = themeOptions.firstOrNull { it.value == appTheme }?.label
        ?: stringResource(R.string.theme_system)

    val languageOptions = listOf(
        "system" to stringResource(R.string.lang_system),
        "it" to stringResource(R.string.lang_italian),
        "en" to stringResource(R.string.lang_english)
    )
    val currentLanguageLabel = languageOptions.firstOrNull { it.first == appLanguage }?.second
        ?: stringResource(R.string.lang_system)

    val missingPermissionsCount =
        (if (!canDrawOverlays) 1 else 0) +
            (if (!canScheduleExact) 1 else 0) +
            (if (!isIgnoringBattery) 1 else 0)
    val permissionsSummary = if (missingPermissionsCount == 0) {
        stringResource(R.string.settings_permissions_configured)
    } else {
        stringResource(R.string.settings_permissions_missing, missingPermissionsCount)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_app_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        // Category: SVEGLIA
        SettingsCategoryHeader(text = stringResource(R.string.settings_category_alarm))

        ExpandableSettingsSection(
            title = stringResource(R.string.settings_alarm_section_title),
            subtitle = "$ringtoneName • ${stringResource(R.string.snooze_min, snoozeMinutes)}",
            icon = Icons.Default.Alarm,
            expanded = alarmExpanded,
            onToggle = { alarmExpanded = !alarmExpanded }
        ) {
            // Suoneria Sveglia
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ringtone_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.selected_ringtone, ringtoneName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                previewRingtone?.stop()
                            } catch (_: Exception) {
                            }
                            previewRingtone = null
                            isPreviewPlaying = false
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, ringtonePickerTitle)
                                if (ringtoneUri.isNotBlank()) {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, ringtoneUri.toUri())
                                }
                            }
                            ringtonePickerLauncher.launch(intent)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.choose_ringtone_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (isPreviewPlaying) {
                                try {
                                    previewRingtone?.stop()
                                } catch (_: Exception) {
                                }
                                previewRingtone = null
                                isPreviewPlaying = false
                            } else {
                                try {
                                    val uri = if (ringtoneUri.isNotBlank()) {
                                        ringtoneUri.toUri()
                                    } else {
                                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                                    }
                                    val r = RingtoneManager.getRingtone(context, uri)
                                    r?.audioAttributes = AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_ALARM)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                        .build()
                                    r?.play()
                                    previewRingtone = r
                                    isPreviewPlaying = true
                                } catch (_: Exception) {
                                    isPreviewPlaying = false
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (isPreviewPlaying) R.string.stop_preview else R.string.preview_ringtone
                            )
                        )
                    }
                }
            }

            SettingsDivider()

            // Messaggio Personalizzato
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Message,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.custom_msg_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = alarmMessage,
                    onValueChange = {
                        alarmMessage = it
                        prefs.edit { putString("alarm_custom_message", it) }
                    },
                    label = { Text(stringResource(R.string.custom_msg_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            SettingsDivider()

            // Vibrazione
            SettingsSwitchRow(
                icon = Icons.Default.Vibration,
                title = stringResource(R.string.vibration_title),
                checked = enableVibration,
                onCheckedChange = {
                    enableVibration = it
                    prefs.edit { putBoolean("enable_vibration", it) }
                }
            )

            SettingsDivider()

            // Notifica Pre-Sveglia
            SettingsSwitchRow(
                icon = Icons.Default.NotificationsActive,
                title = stringResource(R.string.pre_alarm_title),
                subtitle = stringResource(R.string.pre_alarm_subtitle, preAlarmLeadMinutes),
                checked = enablePreAlarm,
                onCheckedChange = {
                    enablePreAlarm = it
                    prefs.edit { putBoolean("enable_pre_alarm", it) }
                }
            )

            AnimatedVisibility(visible = enablePreAlarm) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Text(
                        text = stringResource(R.string.pre_alarm_lead_time_title),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 60).forEach { min ->
                            val isSelected = preAlarmLeadMinutes == min
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.RadioButton) {
                                        preAlarmLeadMinutes = min
                                        prefs.edit { putInt(AlarmScheduler.PRE_ALARM_LEAD_MINUTES_KEY, min) }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = null
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.snooze_min, min),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsDivider()

            // Durata Snooze
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Snooze,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.snooze_duration_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15).forEach { min ->
                        val isSelected = snoozeMinutes == min
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.RadioButton) {
                                    snoozeMinutes = min
                                    prefs.edit { putInt("snooze_minutes", min) }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.snooze_min, min),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category: PERSONALIZZAZIONE
        SettingsCategoryHeader(text = stringResource(R.string.settings_category_customization))

        ExpandableSettingsSection(
            title = stringResource(R.string.theme_title),
            subtitle = currentThemeLabel,
            icon = Icons.Default.Palette,
            expanded = themeExpanded,
            onToggle = { themeExpanded = !themeExpanded }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                themeOptions.forEach { option ->
                    val isSelected = appTheme == option.value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.RadioButton) {
                                appTheme = option.value
                                onThemeModeChanged(option.value)
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        if (option.swatch != null) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(option.swatch)
                            )
                        } else if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        ExpandableSettingsSection(
            title = stringResource(R.string.nav_custom_title),
            subtitle = stringResource(
                R.string.settings_nav_summary,
                marginHorizontal,
                cornerRadius,
                paddingVertical,
                innerThickness
            ),
            icon = Icons.Default.ViewStream,
            expanded = navBarExpanded,
            onToggle = { navBarExpanded = !navBarExpanded }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSliderRow(
                    label = stringResource(R.string.nav_margin_horizontal_label),
                    value = marginHorizontal,
                    valueRange = 0f..120f,
                    onValueChange = {
                        marginHorizontal = it
                        onNavBarDimensionsChanged(marginHorizontal, cornerRadius, paddingVertical, innerThickness)
                    }
                )
                SettingsSliderRow(
                    label = stringResource(R.string.nav_corner_radius_label),
                    value = cornerRadius,
                    valueRange = 0f..80f,
                    onValueChange = {
                        cornerRadius = it
                        onNavBarDimensionsChanged(marginHorizontal, cornerRadius, paddingVertical, innerThickness)
                    }
                )
                SettingsSliderRow(
                    label = stringResource(R.string.nav_padding_vertical_label),
                    value = paddingVertical,
                    valueRange = 0f..60f,
                    onValueChange = {
                        paddingVertical = it
                        onNavBarDimensionsChanged(marginHorizontal, cornerRadius, paddingVertical, innerThickness)
                    }
                )
                SettingsSliderRow(
                    label = stringResource(R.string.nav_inner_thickness_label),
                    value = innerThickness,
                    valueRange = 0f..60f,
                    onValueChange = {
                        innerThickness = it
                        onNavBarDimensionsChanged(marginHorizontal, cornerRadius, paddingVertical, innerThickness)
                    }
                )
            }
        }

        // Category: SISTEMA E DATI
        SettingsCategoryHeader(text = stringResource(R.string.settings_category_system))

        ExpandableSettingsSection(
            title = stringResource(R.string.language_title),
            subtitle = currentLanguageLabel,
            icon = Icons.Default.Language,
            expanded = languageExpanded,
            onToggle = { languageExpanded = !languageExpanded }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                languageOptions.forEach { (value, label) ->
                    val isSelected = appLanguage == value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.RadioButton) {
                                appLanguage = value
                                prefs.edit { putString("app_language_tag", value) }
                                val localeList = when (value) {
                                    "it" -> LocaleListCompat.forLanguageTags("it")
                                    "en" -> LocaleListCompat.forLanguageTags("en")
                                    else -> LocaleListCompat.getEmptyLocaleList()
                                }
                                AppCompatDelegate.setApplicationLocales(localeList)
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        ExpandableSettingsSection(
            title = stringResource(R.string.export_import_title),
            subtitle = stringResource(R.string.export_import_subtitle),
            icon = Icons.Default.ImportExport,
            expanded = backupExpanded,
            onToggle = { backupExpanded = !backupExpanded }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.import_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { exportLauncher.launch("smart_alarm_presets_backup.json") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.export_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        ExpandableSettingsSection(
            title = stringResource(R.string.permissions_title),
            subtitle = permissionsSummary,
            subtitleColor = if (missingPermissionsCount > 0) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            icon = Icons.Default.Security,
            iconTint = if (missingPermissionsCount > 0) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            expanded = permissionsExpanded,
            onToggle = { permissionsExpanded = !permissionsExpanded }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        if (XiaomiPermissionHelper.isXiaomiDevice()) {
                            XiaomiPermissionHelper.openXiaomiPermissionSettings(context)
                        } else {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                "package:${context.packageName}".toUri()
                            )
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.overlay_perm_btn))
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                "package:${context.packageName}".toUri()
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.exact_alarm_perm_btn))
                    }
                }

                OutlinedButton(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    },
                    enabled = !isIgnoringBattery,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (isIgnoringBattery) R.string.battery_perm_granted else R.string.battery_perm_btn
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(bottomPadding))
    }
}

private data class ThemeOption(
    val value: String,
    val label: String,
    val icon: ImageVector? = null,
    val swatch: Color? = null
)

@Composable
private fun SettingsCategoryHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 6.dp, top = 8.dp, bottom = 0.dp)
    )
}

@Composable
private fun ExpandableSettingsSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "sectionChevronRotation"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        modifier = Modifier.padding(vertical = 12.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    value: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Text(
                    text = stringResource(R.string.dp_value, value),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = valueRange
        )
    }
}

private fun canScheduleExactAlarmsSafely(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        AlarmScheduler.canScheduleExactAlarms(context)
    } else {
        true
    }
}

private fun isIgnoringBatteryOptimizationsSafely(context: Context): Boolean {
    return try {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    } catch (_: Exception) {
        true
    }
}

private fun getAudioTitle(context: Context, uriString: String): String {
    if (uriString.isBlank()) return context.getString(R.string.default_ringtone)
    return try {
        val ringtone = RingtoneManager.getRingtone(context, uriString.toUri())
        ringtone?.getTitle(context) ?: context.getString(R.string.default_ringtone)
    } catch (_: Exception) {
        context.getString(R.string.default_ringtone)
    }
}
