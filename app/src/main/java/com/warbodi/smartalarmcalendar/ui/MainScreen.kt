package com.warbodi.smartalarmcalendar.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.warbodi.smartalarmcalendar.R
import com.warbodi.smartalarmcalendar.ui.screens.CalendarScreen
import com.warbodi.smartalarmcalendar.ui.screens.EditPresetScreen
import com.warbodi.smartalarmcalendar.ui.screens.PresetsScreen
import com.warbodi.smartalarmcalendar.ui.screens.SettingsScreen
import com.warbodi.smartalarmcalendar.ui.screens.TodayScreen
import com.warbodi.smartalarmcalendar.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

/**
 * Dynamic bottom content clearance matching the customizable floating nav bar
 * plus system navigation bar insets.
 */
val LocalFloatingNavBarPadding = compositionLocalOf { 120.dp }

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val marginHorizontal by viewModel.navBarMarginHorizontal.collectAsState()
    val cornerRadius by viewModel.navBarCornerRadius.collectAsState()
    val paddingVertical by viewModel.navBarPaddingVertical.collectAsState()
    val innerThickness by viewModel.navBarInnerThickness.collectAsState()

    val systemNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Floating bar height: 24dp icon + 2*(6 + innerThickness/2) item padding + 2*innerThickness bar padding
    // + 2*paddingVertical outer padding + system nav bar inset + 16dp breathing room
    val floatingBarClearance = systemNavBottom +
        (24 + 12 + innerThickness * 3 + paddingVertical * 2 + 16).dp

    val pagerState = rememberPagerState(pageCount = { 4 })
    val coroutineScope = rememberCoroutineScope()
    var isEditingPreset by remember { mutableStateOf(false) }

    val presetsList by viewModel.presetsWithAlarms.collectAsState()
    val assignmentsMap by viewModel.calendarAssignmentsMap.collectAsState()
    val dismissedEarlySet by viewModel.dismissedEarlySet.collectAsState()
    val scheduledTestAlarmMillis by viewModel.scheduledTestAlarmMillis.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val editingPreset by viewModel.editingPreset.collectAsState()

    val draggableState = rememberDraggableState { }

    // Request notification permission on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    LaunchedEffect(Unit) {
        viewModel.refreshAlarms()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = isEditingPreset || editingPreset != null) {
        viewModel.setEditingPreset(null)
        isEditingPreset = false
    }

    if (isEditingPreset || editingPreset != null) {
        EditPresetScreen(
            editingPreset = editingPreset,
            onSave = { preset, alarms ->
                viewModel.savePreset(preset, alarms)
                isEditingPreset = false
            },
            onBack = {
                viewModel.setEditingPreset(null)
                isEditingPreset = false
            }
        )
    } else {
        CompositionLocalProvider(LocalFloatingNavBarPadding provides floatingBarClearance) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer 1: Content (HorizontalPager) filling entire screen
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 3,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (page) {
                        0 -> CalendarScreen(
                            selectedDate = selectedDate,
                            assignmentsMap = assignmentsMap,
                            presetsList = presetsList,
                            onDateSelected = { date -> viewModel.setSelectedDate(date) },
                            onAssignPresetToDate = { date, presetId -> viewModel.assignPresetToDate(date, presetId) },
                            onAssignPresetToDates = { dates, presetId -> viewModel.assignPresetToDates(dates, presetId) },
                            onApplyPattern = { assignments -> viewModel.applyPatternAssignments(assignments) },
                            onRemovePresetFromDate = { date, presetId -> viewModel.removePresetFromDate(date, presetId) }
                        )
                        1 -> PresetsScreen(
                            presetsList = presetsList,
                            onCreateNewPreset = {
                                viewModel.setEditingPreset(null)
                                isEditingPreset = true
                            },
                            onTestPreset = {
                                if (viewModel.triggerTemporaryTestAlarm(context)) {
                                    coroutineScope.launch { pagerState.animateScrollToPage(2) }
                                }
                            },
                            onEditPreset = { preset ->
                                viewModel.setEditingPreset(preset)
                                isEditingPreset = true
                            },
                            onDeletePreset = { preset ->
                                viewModel.deletePreset(preset.preset)
                            }
                        )
                        2 -> TodayScreen(
                            assignmentsMap = assignmentsMap,
                            presetsList = presetsList,
                            dismissedEarlySet = dismissedEarlySet,
                            scheduledTestAlarmMillis = scheduledTestAlarmMillis,
                            onCancelTestAlarm = { viewModel.cancelTemporaryTestAlarm(context) },
                            onToggleAlarm = { date, alarm, isEnabled ->
                                viewModel.toggleAlarmState(date, alarm, isEnabled)
                            },
                            onNavigateToCalendar = {
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            }
                        )
                        3 -> SettingsScreen(
                            onThemeModeChanged = { mode -> viewModel.setAppThemeMode(mode) },
                            onExportPresets = { uri -> viewModel.exportPresets(context, uri) },
                            onImportPresets = { uri -> viewModel.importPresets(context, uri) },
                            onNavBarDimensionsChanged = { margin, corner, padding, thickness ->
                                viewModel.updateNavBarDimensions(margin, corner, padding, thickness)
                            }
                        )
                    }
                }

                // Layer 2: Translucent Glassmorphism Floating Navigation Bar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = marginHorizontal.dp, vertical = paddingVertical.dp)
                        .draggable(
                            state = draggableState,
                            orientation = Orientation.Horizontal,
                            onDragStopped = { velocity ->
                                if (velocity < -200f && pagerState.currentPage < 3) {
                                    coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                } else if (velocity > 200f && pagerState.currentPage > 0) {
                                    coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(cornerRadius.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                        tonalElevation = 8.dp,
                        shadowElevation = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = innerThickness.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tabs = listOf(
                                Triple(0, Icons.Default.CalendarMonth, stringResource(R.string.tab_calendar)),
                                Triple(1, Icons.Default.Alarm, stringResource(R.string.tab_presets)),
                                Triple(2, Icons.Default.Today, stringResource(R.string.tab_today)),
                                Triple(3, Icons.Default.Settings, stringResource(R.string.tab_settings))
                            )

                            tabs.forEach { (index, icon, label) ->
                                val isSelected = pagerState.currentPage == index
                                val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = backgroundColor,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 3.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = (6 + (innerThickness / 2)).dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = contentColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
