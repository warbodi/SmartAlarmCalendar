package com.warbodi.smartalarmcalendar.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warbodi.smartalarmcalendar.R
import com.warbodi.smartalarmcalendar.data.model.PresetWithAlarms
import com.warbodi.smartalarmcalendar.ui.LocalFloatingNavBarPadding
import com.warbodi.smartalarmcalendar.ui.components.PresetCard
import com.warbodi.smartalarmcalendar.ui.components.parseHexColor
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    selectedDate: LocalDate,
    assignmentsMap: Map<String, List<Long>>, // YYYY-MM-DD -> List of PresetIDs
    presetsList: List<PresetWithAlarms>,
    onDateSelected: (LocalDate) -> Unit,
    onAssignPresetToDate: (LocalDate, Long) -> Unit,
    onAssignPresetToDates: (List<LocalDate>, Long) -> Unit,
    onApplyPattern: (List<Pair<LocalDate, Long?>>) -> Unit,
    onRemovePresetFromDate: (LocalDate, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val bottomPadding = LocalFloatingNavBarPadding.current
    val baseMonth = remember { YearMonth.from(selectedDate) }
    val initialPage = 1000
    val coroutineScope = rememberCoroutineScope()

    val monthPagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { 2000 }
    )

    val currentMonth = remember(monthPagerState.currentPage) {
        baseMonth.plusMonths((monthPagerState.currentPage - initialPage).toLong())
    }

    var isMultiSelectMode by remember { mutableStateOf(false) }
    val selectedMultiDates = remember { mutableStateOf(setOf<LocalDate>()) }

    var showPresetSelectorSheet by remember { mutableStateOf(false) }
    var showPatternSheet by remember { mutableStateOf(false) }

    val selectedDateString = remember(selectedDate) { selectedDate.toString() }
    val presetsByDateMap = remember(assignmentsMap, presetsList) {
        val presetIdMap = presetsList.associateBy { it.preset.id }
        assignmentsMap.mapValues { (_, ids) -> ids.mapNotNull { presetIdMap[it] } }
    }
    val assignedPresetsForSelectedDate = presetsByDateMap[selectedDateString] ?: emptyList()

    val weekDays = remember {
        (1..7).map { day ->
            DayOfWeek.of(day)
                .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                .uppercase()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        // Top Header: Month Navigation + Today Button + Multi-Select & Repeat Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            monthPagerState.animateScrollToPage(monthPagerState.currentPage - 1)
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = stringResource(R.string.prev_month))
                }

                Text(
                    text = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.uppercase() }} ${currentMonth.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            monthPagerState.animateScrollToPage(monthPagerState.currentPage + 1)
                        }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = stringResource(R.string.next_month))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            val todayMonth = YearMonth.now()
                            val targetPage = initialPage + ChronoUnit.MONTHS.between(baseMonth, todayMonth).toInt()
                            monthPagerState.animateScrollToPage(targetPage)
                        }
                        onDateSelected(LocalDate.now())
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = stringResource(R.string.today_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = { showPatternSheet = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = stringResource(R.string.repeat_pattern_btn),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                FilterChip(
                    selected = isMultiSelectMode,
                    onClick = {
                        isMultiSelectMode = !isMultiSelectMode
                        if (!isMultiSelectMode) {
                            selectedMultiDates.value = emptySet()
                        }
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.multi_days),
                            fontSize = 11.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isMultiSelectMode) Icons.Default.Check else Icons.Default.Checklist,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Weekday Labels
        Row(modifier = Modifier.fillMaxWidth()) {
            weekDays.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Month Pager Grid
        HorizontalPager(
            state = monthPagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val pageMonth = baseMonth.plusMonths((page - initialPage).toLong())
            val daysInMonth = remember(pageMonth) {
                val firstDay = pageMonth.atDay(1)
                val padding = firstDay.dayOfWeek.value - 1
                val list = mutableListOf<LocalDate?>()
                repeat(padding) { list.add(null) }
                for (day in 1..pageMonth.lengthOfMonth()) {
                    list.add(pageMonth.atDay(day))
                }
                list
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxWidth(),
                userScrollEnabled = false,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(daysInMonth.size) { index ->
                    val date = daysInMonth[index]
                    if (date != null) {
                        val dateStr = date.toString()
                        val presetsForDate = presetsByDateMap[dateStr] ?: emptyList()

                        val isSelectedInSingle = !isMultiSelectMode && date == selectedDate
                        val isSelectedInMulti = isMultiSelectMode && selectedMultiDates.value.contains(date)
                        val isToday = date == LocalDate.now()

                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSelectedInMulti -> MaterialTheme.colorScheme.tertiaryContainer
                                        isSelectedInSingle -> MaterialTheme.colorScheme.primaryContainer
                                        isToday -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = when {
                                        isSelectedInMulti -> 2.dp
                                        isToday && !isSelectedInSingle -> 1.dp
                                        else -> 0.dp
                                    },
                                    color = if (isSelectedInMulti) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    if (isMultiSelectMode) {
                                        val current = selectedMultiDates.value.toMutableSet()
                                        if (current.contains(date)) {
                                            current.remove(date)
                                        } else {
                                            current.add(date)
                                        }
                                        selectedMultiDates.value = current
                                    } else {
                                        onDateSelected(date)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = if (isToday || isSelectedInSingle || isSelectedInMulti) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    color = when {
                                        isSelectedInMulti -> MaterialTheme.colorScheme.onTertiaryContainer
                                        isSelectedInSingle -> MaterialTheme.colorScheme.onPrimaryContainer
                                        isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )

                                if (presetsForDate.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        presetsForDate.take(3).forEach { presetWithAlarms ->
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(parseHexColor(presetWithAlarms.preset.colorHex))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.aspectRatio(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (isMultiSelectMode) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.selected_days, selectedMultiDates.value.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showPresetSelectorSheet = true },
                            enabled = selectedMultiDates.value.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.assign_preset))
                        }

                        OutlinedButton(
                            onClick = { selectedMultiDates.value = emptySet() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.clear))
                        }
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedDate.format(
                                DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
                            ).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(onClick = { showPresetSelectorSheet = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.add_set), fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (assignedPresetsForSelectedDate.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(bottom = bottomPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_preset_assigned_date),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(
                                items = assignedPresetsForSelectedDate,
                                key = { it.preset.id }
                            ) { preset ->
                                PresetCard(
                                    presetWithAlarms = preset,
                                    onDelete = {
                                        onRemovePresetFromDate(selectedDate, preset.preset.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet to Select Preset
    if (showPresetSelectorSheet) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showPresetSelectorSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = if (isMultiSelectMode) {
                        stringResource(R.string.choose_preset_for_days, selectedMultiDates.value.size)
                    } else {
                        stringResource(
                            R.string.choose_preset_for_date,
                            selectedDate.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))
                        )
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (presetsList.isEmpty()) {
                    Text(stringResource(R.string.no_presets_available))
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(
                            items = presetsList,
                            key = { it.preset.id }
                        ) { preset ->
                            PresetCard(
                                presetWithAlarms = preset,
                                onClick = {
                                    if (isMultiSelectMode) {
                                        onAssignPresetToDates(selectedMultiDates.value.toList(), preset.preset.id)
                                        isMultiSelectMode = false
                                        selectedMultiDates.value = emptySet()
                                    } else {
                                        onAssignPresetToDate(selectedDate, preset.preset.id)
                                    }
                                    showPresetSelectorSheet = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet for Repeating / Shift Rotation Pattern
    if (showPatternSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var mode by remember { mutableIntStateOf(0) } // 0 = Weekdays, 1 = Shift Rotation
        var durationDays by remember { mutableIntStateOf(28) }
        var selectedPresetId by remember(presetsList) {
            mutableStateOf(presetsList.firstOrNull()?.preset?.id)
        }
        var selectedDaysOfWeek by remember {
            mutableStateOf(setOf(1, 2, 3, 4, 5)) // Mon-Fri
        }
        val rotationSequence = remember { mutableStateListOf<Long?>() }

        ModalBottomSheet(
            onDismissRequest = { showPatternSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.repeat_pattern_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = stringResource(
                        R.string.pattern_start_date,
                        selectedDate.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (presetsList.isEmpty()) {
                    Text(stringResource(R.string.no_presets_available))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = mode == 0,
                            onClick = { mode = 0 },
                            label = { Text(stringResource(R.string.pattern_mode_weekdays)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = mode == 1,
                            onClick = { mode = 1 },
                            label = { Text(stringResource(R.string.pattern_mode_rotation)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Duration slider
                    Column {
                        Text(
                            text = stringResource(R.string.pattern_duration_days, durationDays),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = durationDays.toFloat(),
                            onValueChange = { durationDays = it.toInt() },
                            valueRange = 7f..60f
                        )
                    }

                    if (mode == 0) {
                        // Weekday repeat mode
                        Text(
                            text = stringResource(R.string.pattern_choose_preset),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetsList.forEach { preset ->
                                val isSel = selectedPresetId == preset.preset.id
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedPresetId = preset.preset.id },
                                    label = { Text(preset.preset.name) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(preset.preset.colorHex))
                                        )
                                    }
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.pattern_choose_days),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            (1..7).forEach { dayVal ->
                                val label = DayOfWeek.of(dayVal)
                                    .getDisplayName(TextStyle.NARROW, Locale.getDefault())
                                    .uppercase()
                                val isSel = selectedDaysOfWeek.contains(dayVal)
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSel) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            selectedDaysOfWeek = if (isSel) {
                                                selectedDaysOfWeek - dayVal
                                            } else {
                                                selectedDaysOfWeek + dayVal
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Shift rotation mode
                        Text(
                            text = stringResource(R.string.pattern_rotation_sequence),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetsList.forEach { preset ->
                                OutlinedButton(
                                    onClick = { rotationSequence.add(preset.preset.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(preset.preset.colorHex))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(preset.preset.name, fontSize = 12.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = { rotationSequence.add(null) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(stringResource(R.string.pattern_rest_day), fontSize = 12.sp)
                            }
                        }

                        if (rotationSequence.isEmpty()) {
                            Text(
                                text = stringResource(R.string.pattern_empty_seq),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rotationSequence.forEachIndexed { idx, presetId ->
                                    val preset = presetsList.firstOrNull { it.preset.id == presetId }
                                    val label = preset?.preset?.name ?: stringResource(R.string.pattern_rest_day)
                                    InputChip(
                                        selected = false,
                                        onClick = { rotationSequence.removeAt(idx) },
                                        label = { Text("${idx + 1}. $label", fontSize = 12.sp) },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    )
                                }
                            }
                            TextButton(onClick = { rotationSequence.clear() }) {
                                Text(stringResource(R.string.pattern_clear_seq))
                            }
                        }
                    }

                    val canApply = if (mode == 0) {
                        selectedPresetId != null && selectedDaysOfWeek.isNotEmpty()
                    } else {
                        rotationSequence.isNotEmpty()
                    }

                    Button(
                        onClick = {
                            if (mode == 0) {
                                val targetId = selectedPresetId ?: return@Button
                                val targetDates = (0 until durationDays)
                                    .map { selectedDate.plusDays(it.toLong()) }
                                    .filter { selectedDaysOfWeek.contains(it.dayOfWeek.value) }
                                onAssignPresetToDates(targetDates, targetId)
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.pattern_applied, targetDates.size),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val seq = rotationSequence.toList()
                                val assignments = (0 until durationDays).map { offset ->
                                    val d = selectedDate.plusDays(offset.toLong())
                                    d to seq[offset % seq.size]
                                }
                                onApplyPattern(assignments)
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.pattern_applied, assignments.size),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            showPatternSheet = false
                        },
                        enabled = canApply,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.pattern_apply_btn))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
