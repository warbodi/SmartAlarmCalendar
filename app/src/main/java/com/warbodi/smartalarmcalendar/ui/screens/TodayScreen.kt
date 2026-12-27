package com.warbodi.smartalarmcalendar.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.warbodi.smartalarmcalendar.R
import com.warbodi.smartalarmcalendar.alarm.AlarmScheduler
import com.warbodi.smartalarmcalendar.alarm.XiaomiPermissionHelper
import com.warbodi.smartalarmcalendar.data.model.PresetAlarm
import com.warbodi.smartalarmcalendar.data.model.PresetWithAlarms
import com.warbodi.smartalarmcalendar.ui.LocalFloatingNavBarPadding
import com.warbodi.smartalarmcalendar.ui.components.AlarmItemRow
import com.warbodi.smartalarmcalendar.ui.components.PresetCard
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    assignmentsMap: Map<String, List<Long>>,
    presetsList: List<PresetWithAlarms>,
    dismissedEarlySet: Set<String>,
    onToggleAlarm: (LocalDate, PresetAlarm, Boolean) -> Unit,
    onNavigateToCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    scheduledTestAlarmMillis: Long? = null,
    onCancelTestAlarm: () -> Unit = {}
) {
    val context = LocalContext.current
    val bottomPadding = LocalFloatingNavBarPadding.current

    // Keep "now" updated every 30s and on resume so "Already rung" stays accurate
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30.seconds)
            now = LocalDateTime.now()
        }
    }

    val today = now.toLocalDate()
    val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
    val todayPresetIds = assignmentsMap[todayStr] ?: emptyList()
    val todayPresets = presetsList.filter { it.preset.id in todayPresetIds }
    val todayAlarms = todayPresets.flatMap { it.alarms }.sortedBy { it.hour * 60 + it.minute }

    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var canScheduleExact by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) AlarmScheduler.canScheduleExactAlarms(context) else true
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                now = LocalDateTime.now()
                canDrawOverlays = Settings.canDrawOverlays(context)
                canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    AlarmScheduler.canScheduleExactAlarms(context)
                } else {
                    true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.today_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
                .replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (scheduledTestAlarmMillis != null) {
            val testTimeText = remember(scheduledTestAlarmMillis) {
                Instant.ofEpochMilli(scheduledTestAlarmMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm:ss"))
            }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.test_alarm_scheduled, testTimeText),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onCancelTestAlarm) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (!canDrawOverlays) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (XiaomiPermissionHelper.isXiaomiDevice()) {
                                stringResource(R.string.xiaomi_perm_desc)
                            } else {
                                stringResource(R.string.overlay_perm_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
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
                        Text(stringResource(R.string.configure_lockscreen_perm))
                    }
                }
            }
        }

        if (!canScheduleExact) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.exact_alarm_perm_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        if (todayPresets.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 650.dp)
                    .align(Alignment.CenterHorizontally),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.no_preset_assigned_today),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(R.string.no_preset_today_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onNavigateToCalendar,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(stringResource(R.string.open_calendar_button))
                    }
                }
            }
        } else {
            Text(
                text = stringResource(R.string.today_preset_label, todayPresets.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                todayPresets.forEach { preset ->
                    PresetCard(presetWithAlarms = preset)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.today_alarms_label, todayAlarms.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (todayAlarms.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_active_alarms_today),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                data class DisplayAlarmState(
                    val alarm: PresetAlarm,
                    val isEffectiveEnabled: Boolean,
                    val statusLabel: String?,
                    val isInteractive: Boolean
                )

                val alreadyRungLabel = stringResource(R.string.already_rung)
                val dismissedEarlyLabel = stringResource(R.string.dismissed_early)

                val displayAlarmStates = remember(todayAlarms, todayStr, dismissedEarlySet, now) {
                    todayAlarms.map { alarm ->
                        val key = "${todayStr}_${alarm.id}"
                        val isDismissed = dismissedEarlySet.contains(key)
                        val alarmDateTime = LocalDateTime.of(today, LocalTime.of(alarm.hour, alarm.minute))
                        val isPassed = alarmDateTime.isBefore(now)

                        when {
                            isPassed -> DisplayAlarmState(
                                alarm = alarm,
                                isEffectiveEnabled = false,
                                statusLabel = alreadyRungLabel,
                                isInteractive = false
                            )
                            isDismissed || !alarm.isEnabled -> DisplayAlarmState(
                                alarm = alarm,
                                isEffectiveEnabled = false,
                                statusLabel = dismissedEarlyLabel,
                                isInteractive = true
                            )
                            else -> DisplayAlarmState(
                                alarm = alarm,
                                isEffectiveEnabled = true,
                                statusLabel = null,
                                isInteractive = true
                            )
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = displayAlarmStates,
                        key = { it.alarm.id }
                    ) { state ->
                        AlarmItemRow(
                            alarm = state.alarm.copy(isEnabled = state.isEffectiveEnabled),
                            statusLabel = state.statusLabel,
                            isInteractive = state.isInteractive,
                            onToggle = { isChecked ->
                                onToggleAlarm(today, state.alarm, isChecked)
                            }
                        )
                    }
                }
            }
        }
    }
}
