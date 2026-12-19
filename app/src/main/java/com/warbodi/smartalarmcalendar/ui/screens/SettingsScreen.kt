package com.warbodi.smartalarmcalendar.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import com.warbodi.smartalarmcalendar.R
import com.warbodi.smartalarmcalendar.ui.components.ColorPickerRow

@Composable
fun SettingsScreen(
    onThemeModeChanged: (String) -> Unit = {},
    onExportPresets: (Uri) -> Unit = {},
    onImportPresets: (Uri) -> Unit = {},
    onNavBarDimensionsChanged: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
        val tag = if (!currentLocales.isEmpty) currentLocales.get(0)?.language ?: "system" else "system"
        mutableStateOf(prefs.getString("app_language_tag", tag) ?: "system")
    }

    var appTheme by remember { mutableStateOf(prefs.getString("app_theme_mode", "system") ?: "system") }
    var marginHorizontal by remember { mutableStateOf(prefs.getInt("nav_bar_margin_horizontal", 20)) }
    var cornerRadius by remember { mutableStateOf(prefs.getInt("nav_bar_corner_radius", 32)) }
    var paddingVertical by remember { mutableStateOf(prefs.getInt("nav_bar_padding_vertical", 10)) }
    var innerThickness by remember { mutableStateOf(prefs.getInt("nav_bar_inner_thickness", 2)) }
    val defaultMsg = stringResource(R.string.default_alarm_msg)
    var alarmMessage by remember { mutableStateOf(prefs.getString("alarm_custom_message", defaultMsg) ?: defaultMsg) }
    var ringtoneUri by remember { mutableStateOf(prefs.getString("alarm_ringtone_uri", "") ?: "") }
    var ringtoneName by remember { mutableStateOf(getAudioTitle(context, ringtoneUri)) }
    var enablePreAlarm by remember { mutableStateOf(prefs.getBoolean("enable_pre_alarm", true)) }
    var enableVibration by remember { mutableStateOf(prefs.getBoolean("enable_vibration", true)) }
    var snoozeMinutes by remember { mutableStateOf(prefs.getInt("snooze_minutes", 10)) }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val uriString = uri?.toString() ?: ""
            ringtoneUri = uriString
            ringtoneName = getAudioTitle(context, uriString)
            prefs.edit().putString("alarm_ringtone_uri", uriString).apply()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_app_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // 1. Lingua dell'App (Language Selection)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.language_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))

                listOf(
                    "system" to stringResource(R.string.lang_system),
                    "it" to stringResource(R.string.lang_italian),
                    "en" to stringResource(R.string.lang_english)
                ).forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (appLanguage == value),
                            onClick = {
                                appLanguage = value
                                prefs.edit().putString("app_language_tag", value).apply()
                                val localeList = when (value) {
                                    "it" -> LocaleListCompat.forLanguageTags("it")
                                    "en" -> LocaleListCompat.forLanguageTags("en")
                                    else -> LocaleListCompat.getEmptyLocaleList()
                                }
                                AppCompatDelegate.setApplicationLocales(localeList)
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label)
                    }
                }
            }
        }

        // 2. Backup e Ripristino Preset (Export / Import JSON)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ImportExport, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.export_import_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = stringResource(R.string.export_import_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.import_btn), fontSize = 18.sp)
                    }

                    OutlinedButton(
                        onClick = { exportLauncher.launch("smart_alarm_presets_backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.export_btn), fontSize = 18.sp)
                    }
                }
            }
        }

        // 3. Dimensioni Barra di Navigazione (Slider Interattivi Illimitati)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ViewStream, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.nav_custom_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Slider Margine Orizzontale (0..120 dp)
                Column {
                    Text(
                        text = stringResource(R.string.nav_margin_horizontal, marginHorizontal),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = marginHorizontal.toFloat(),
                        onValueChange = {
                            marginHorizontal = it.toInt()
                            onNavBarDimensionsChanged(marginHorizontal, cornerRadius, paddingVertical, innerThickness)
                        },
                        valueRange = 0f..120f
                    )
                }

                // Slider Arrotondamento Angoli (0..80 dp)
                Column {
                    Text(
                        text = stringResource(R.string.nav_corner_radius, cornerRadius),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = cornerRadius.toFloat(),
                        onValueChange = {
                            cornerRadius = it.toInt()
                            onNavBarDimensionsChanged(marginHorizontal, cornerRadius, paddingVertical, innerThickness)
                        },
                        valueRange = 0f..80f
                    )
                }

                // Slider Margine Verticale (0..60 dp)
                Column {
                    Text(
                        text = stringResource(R.string.nav_padding_vertical, paddingVertical),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = paddingVertical.toFloat(),
                        onValueChange = {
                            paddingVertical = it.toInt()
                            onNavBarDimensionsChanged(marginHorizontal, cornerRadius, paddingVertical, innerThickness)
                        },
                        valueRange = 0f..60f
                    )
                }

                // Slider Spessore Interno / Altezza (0..60 dp)
                Column {
                    Text(
                        text = stringResource(R.string.nav_inner_thickness, innerThickness),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = innerThickness.toFloat(),
                        onValueChange = {
                            innerThickness = it.toInt()
                            onNavBarDimensionsChanged(marginHorizontal, cornerRadius, paddingVertical, innerThickness)
                        },
                        valueRange = 0f..60f
                    )
                }
            }
        }

        // 2. Tema dell'App (Chiaro / Scuro / Sistema)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.theme_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))

                listOf(
                    "system" to stringResource(R.string.theme_system),
                    "blue" to stringResource(R.string.theme_blue),
                    "green" to stringResource(R.string.theme_green),
                    "red" to stringResource(R.string.theme_red),
                    "orange" to stringResource(R.string.theme_orange),
                    "light" to stringResource(R.string.theme_light),
                    "dark" to stringResource(R.string.theme_dark)
                ).forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (appTheme == value),
                            onClick = {
                                appTheme = value
                                onThemeModeChanged(value)
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label)
                    }
                }
            }
        }

        // 4. Messaggio Personalizzato
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.custom_msg_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = alarmMessage,
                    onValueChange = {
                        alarmMessage = it
                        prefs.edit().putString("alarm_custom_message", it).apply()
                    },
                    label = { Text(stringResource(R.string.custom_msg_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        // 5. Suoneria Sveglia
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.ringtone_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = stringResource(R.string.selected_ringtone, ringtoneName), style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Ringtone")
                            if (ringtoneUri.isNotBlank()) {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(ringtoneUri))
                            }
                        }
                        ringtonePickerLauncher.launch(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.choose_ringtone_btn))
                }
            }
        }

        // 6. Funzionalità Aggiuntive (Vibrazione, Pre-Sveglia, Snooze)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Vibrazione
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = stringResource(R.string.vibration_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = enableVibration,
                        onCheckedChange = {
                            enableVibration = it
                            prefs.edit().putBoolean("enable_vibration", it).apply()
                        }
                    )
                }

                // Notifica Pre-Sveglia
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = stringResource(R.string.pre_alarm_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(text = stringResource(R.string.pre_alarm_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = enablePreAlarm,
                        onCheckedChange = {
                            enablePreAlarm = it
                            prefs.edit().putBoolean("enable_pre_alarm", it).apply()
                        }
                    )
                }

                // Snooze / Ritardo
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Snooze, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = stringResource(R.string.snooze_duration_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(5, 10, 15).forEach { min ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        snoozeMinutes = min
                                        prefs.edit().putInt("snooze_minutes", min).apply()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = (snoozeMinutes == min),
                                    onClick = {
                                        snoozeMinutes = min
                                        prefs.edit().putInt("snooze_minutes", min).apply()
                                    }
                                )
                                Text(text = stringResource(R.string.snooze_min, min), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        // 7. Gestione Permessi
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.permissions_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (com.warbodi.smartalarmcalendar.alarm.XiaomiPermissionHelper.isXiaomiDevice()) {
                            com.warbodi.smartalarmcalendar.alarm.XiaomiPermissionHelper.openXiaomiPermissionSettings(context)
                        } else {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.overlay_perm_btn))
                }

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.exact_alarm_perm_btn))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(140.dp))
    }
}

private fun getAudioTitle(context: Context, uriString: String): String {
    if (uriString.isBlank()) return context.getString(R.string.default_ringtone)
    return try {
        val ringtone = RingtoneManager.getRingtone(context, Uri.parse(uriString))
        ringtone?.getTitle(context) ?: context.getString(R.string.default_ringtone)
    } catch (e: Exception) {
        context.getString(R.string.default_ringtone)
    }
}
