package com.habitflow.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.local.entity.BookStatus
import com.habitflow.app.data.local.entity.ETCBookEntity
import com.habitflow.app.data.local.entity.ETCReadingLogEntity
import com.habitflow.app.data.local.entity.HadithRecordEntity
import com.habitflow.app.data.local.entity.QuranRecordEntity
import com.habitflow.app.data.local.entity.SLYBookEntity
import com.habitflow.app.data.local.entity.SLYReadingLogEntity
import com.habitflow.app.data.local.entity.TESRecordEntity
import com.habitflow.app.ui.components.EmptyStateCard
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.components.SectionHeader
import com.habitflow.app.ui.components.StatusPillBadge
import com.habitflow.app.ui.components.SubScreenTopBar
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricMedium
import com.habitflow.app.ui.theme.MonoMetricSmall
import com.habitflow.app.ui.viewmodel.HabitFlowUiState
import com.habitflow.app.util.AnalyticsCalculator
import com.habitflow.app.util.DateUtils

// =========================================================================
// 6.1 TEXTBOOK STUDY (TES)
// =========================================================================
@Composable
fun StudyTESScreen(
    uiState: HabitFlowUiState,
    onBack: () -> Unit,
    onAddTESRecord: (String, String, String, Int, Int, String) -> Unit,
    onDeleteTESRecord: (TESRecordEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = HabitFlowThemeTokens.colors
    var showAddDialog by remember { mutableStateOf(false) }

    val dailyGoal = uiState.preferences.dailyStudyGoalMinutes.coerceAtLeast(1)
    val weeklyGoal = uiState.preferences.weeklyStudyGoalMinutes.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("tes_screen")
    ) {
        SubScreenTopBar(
            title = "Textbook Study (TES)",
            subtitle = "Manual academic study hour tracking",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("tes_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add study record", tint = tokens.vibrantAccent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudyStatMiniCard("Today", DateUtils.formatDuration(uiState.tesAnalytics.todayMinutes), Modifier.weight(1f))
                    StudyStatMiniCard("Weekly", DateUtils.formatDuration(uiState.tesAnalytics.weeklyMinutes), Modifier.weight(1f))
                    StudyStatMiniCard("Monthly", DateUtils.formatDuration(uiState.tesAnalytics.monthlyMinutes), Modifier.weight(1f))
                }
            }

            item {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Targets", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    GoalProgressRow(
                        label = "Daily Target",
                        current = DateUtils.formatDuration(uiState.tesAnalytics.todayMinutes),
                        target = DateUtils.formatDuration(dailyGoal),
                        progress = (uiState.tesAnalytics.todayMinutes.toFloat() / dailyGoal).coerceIn(0f, 1f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GoalProgressRow(
                        label = "Weekly Target",
                        current = DateUtils.formatDuration(uiState.tesAnalytics.weeklyMinutes),
                        target = DateUtils.formatDuration(weeklyGoal),
                        progress = (uiState.tesAnalytics.weeklyMinutes.toFloat() / weeklyGoal).coerceIn(0f, 1f)
                    )
                }
            }

            if (uiState.tesAnalytics.subjectMinutes.isNotEmpty()) {
                item {
                    SectionHeader(title = "Subject Breakdown")
                    Spacer(modifier = Modifier.height(8.dp))
                    ForestCard(modifier = Modifier.fillMaxWidth()) {
                        val maxSubj = uiState.tesAnalytics.subjectMinutes.maxOf { it.second }.coerceAtLeast(1)
                        uiState.tesAnalytics.subjectMinutes.forEach { (subject, mins) ->
                            Column(modifier = Modifier.padding(vertical = 5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(subject, style = MaterialTheme.typography.titleSmall)
                                    Text(DateUtils.formatDuration(mins), style = MonoMetricSmall, color = tokens.vibrantAccent)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { mins.toFloat() / maxSubj.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = tokens.vibrantAccent,
                                    trackColor = tokens.cardBorder,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Study History",
                    actionLabel = "Add Record",
                    onActionClick = { showAddDialog = true }
                )
            }

            if (uiState.tesRecords.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.School,
                        title = "No TES sessions yet",
                        description = "Add your textbook study hours manually. Multiple sessions per day are supported.",
                        actionLabel = "Add Study Record",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(uiState.tesRecords, key = { it.id }) { rec ->
                    ForestCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.subjectName, style = MaterialTheme.typography.titleSmall)
                                if (rec.chapterTopic.isNotBlank()) {
                                    Text(rec.chapterTopic, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                }
                                Text(
                                    DateUtils.formatShortDate(rec.date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.mutedText
                                )
                                if (rec.notes.isNotBlank()) {
                                    Text(rec.notes, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                }
                            }
                            StatusPillBadge(label = DateUtils.formatDuration(rec.totalMinutes), color = tokens.vibrantAccent)
                            IconButton(onClick = { onDeleteTESRecord(rec) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete record", tint = tokens.mutedText)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTESRecordDialog(
            initialDate = DateUtils.todayIso(),
            onDismiss = { showAddDialog = false },
            onSave = { s, c, d, h, m, n ->
                onAddTESRecord(s, c, d, h, m, n)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AddTESRecordDialog(
    initialDate: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Int, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var subject by remember { mutableStateOf("") }
    var chapter by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(initialDate) }
    var hours by remember { mutableStateOf("1") }
    var minutes by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    val hInt = hours.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val mInt = minutes.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val totalMin = hInt * 60 + mInt

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = { Text("Add TES Study Record") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tes_subject_input")
                )
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter / Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it.filter(Char::isDigit).take(2) },
                        label = { Text("Hours") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("tes_hours_input")
                    )
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { minutes = it.filter(Char::isDigit).take(2) },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("tes_minutes_input")
                    )
                }
                Text(
                    text = "Total duration: ${DateUtils.formatDuration(totalMin)}",
                    style = MonoMetricSmall,
                    color = tokens.vibrantAccent
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(subject, chapter, DateUtils.toIso(DateUtils.parseIso(date)), hInt, mInt, notes)
                },
                enabled = subject.isNotBlank() && totalMin > 0,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent),
                modifier = Modifier.testTag("tes_save_button")
            ) {
                Text("Save", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// =========================================================================
// 6.2 ORGANIZATIONAL BOOK STUDY (OBS — SLY & ETC SEPARATE)
// =========================================================================
@Composable
fun StudyOBSScreen(
    uiState: HabitFlowUiState,
    onBack: () -> Unit,
    onAddSLYBook: (String, Int?) -> Unit,
    onDeleteSLYBook: (SLYBookEntity) -> Unit,
    onAddSLYLog: (Long, String, Int, String, String) -> Unit,
    onDeleteSLYLog: (SLYReadingLogEntity) -> Unit,
    onCompleteSLYBook: (Long) -> Unit,
    onReopenSLYBook: (Long) -> Unit,
    onAddETCBook: (String, Int?) -> Unit,
    onDeleteETCBook: (ETCBookEntity) -> Unit,
    onAddETCLog: (Long, String, Int, String, String) -> Unit,
    onDeleteETCLog: (ETCReadingLogEntity) -> Unit,
    onCompleteETCBook: (Long) -> Unit,
    onReopenETCBook: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = HabitFlowThemeTokens.colors
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = SLY, 1 = ETC

    var selectedSLYBookId by remember(uiState.slyBooks) {
        mutableStateOf(
            uiState.slyBooks.firstOrNull { it.status == BookStatus.IN_PROGRESS }?.id
                ?: uiState.slyBooks.firstOrNull()?.id
        )
    }
    var selectedETCBookId by remember(uiState.etcBooks) {
        mutableStateOf(
            uiState.etcBooks.firstOrNull { it.status == BookStatus.IN_PROGRESS }?.id
                ?: uiState.etcBooks.firstOrNull()?.id
        )
    }

    var showAddBookDialog by remember { mutableStateOf(false) }
    var showAddReadingLogDialog by remember { mutableStateOf(false) }
    var confirmCompleteSLYBook by remember { mutableStateOf<SLYBookEntity?>(null) }
    var confirmCompleteETCBook by remember { mutableStateOf<ETCBookEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("obs_screen")
    ) {
        SubScreenTopBar(
            title = "Book Study (OBS)",
            subtitle = "From Syllabus (SLY) & Other (ETC)",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // OBS Overall Summary (Pages only — never mixed with hours)
            item {
                ForestCard(modifier = Modifier.fillMaxWidth()) {
                    Text("OBS Summary", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ObsMiniStat("Total Books", "${uiState.obsAnalytics.totalBooks}")
                        ObsMiniStat("In Progress", "${uiState.obsAnalytics.inProgressBooks}")
                        ObsMiniStat("Completed", "${uiState.obsAnalytics.completedBooks}")
                        ObsMiniStat("Pages Read", "${uiState.obsAnalytics.totalPagesRead}")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "SLY: ${uiState.obsAnalytics.slySummary.totalPagesRead} pg (${uiState.obsAnalytics.slySummary.completedBooks}/${uiState.obsAnalytics.slySummary.totalBooks})",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.softAccent
                        )
                        Text(
                            "ETC: ${uiState.obsAnalytics.etcSummary.totalPagesRead} pg (${uiState.obsAnalytics.etcSummary.completedBooks}/${uiState.obsAnalytics.etcSummary.totalBooks})",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText
                        )
                    }
                }
            }

            // Segmented Switch: SLY vs ETC
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("obs_tab_sly")
                    ) {
                        Text("From Syllabus (SLY)")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("obs_tab_etc")
                    ) {
                        Text("Other (ETC)")
                    }
                }
            }

            if (selectedTab == 0) {
                // --- SLY SECTION ---
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showAddBookDialog = true },
                            modifier = Modifier.weight(1f).testTag("sly_add_book_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add SLY Book", color = MaterialTheme.colorScheme.onPrimary)
                        }
                        OutlinedButton(
                            onClick = { showAddReadingLogDialog = true },
                            enabled = uiState.slyBooks.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("sly_add_log_button")
                        ) {
                            Text("Log Pages")
                        }
                    }
                }

                if (uiState.slyBooks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Book,
                            title = "No Syllabus books added",
                            description = "Add your syllabus books here to track pages read, remaining pages, and book completion.",
                            actionLabel = "Add SLY Book",
                            onAction = { showAddBookDialog = true }
                        )
                    }
                } else {
                    items(uiState.slyBooks, key = { "sly_${it.id}" }) { book ->
                        val isSelected = selectedSLYBookId == book.id
                        BookProgressCard(
                            bookName = book.bookName,
                            pagesRead = book.pagesRead,
                            totalPages = book.totalPages,
                            status = book.status,
                            lastReadingDate = book.lastReadingDate,
                            isSelected = isSelected,
                            onSelect = { selectedSLYBookId = book.id },
                            onReopen = { onReopenSLYBook(book.id) },
                            onDelete = { onDeleteSLYBook(book) }
                        )
                    }

                    // Recent SLY Logs
                    if (uiState.slyLogs.isNotEmpty()) {
                        item { SectionHeader(title = "SLY Reading Logs") }
                        items(uiState.slyLogs.take(10), key = { "slylog_${it.id}" }) { log ->
                            val bName = uiState.slyBooks.firstOrNull { it.id == log.bookId }?.bookName ?: "Book"
                            ReadingLogRowCard(
                                bookName = bName,
                                date = log.date,
                                pagesRead = log.pagesRead,
                                chapter = log.chapterTopic,
                                notes = log.notes,
                                onDelete = { onDeleteSLYLog(log) }
                            )
                        }
                    }

                    // Prominent BOOK COMPLETED button at bottom of SLY section
                    item {
                        val selectedBook = uiState.slyBooks.firstOrNull { it.id == selectedSLYBookId }
                        val canComplete = selectedBook != null && selectedBook.status != BookStatus.COMPLETED
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { if (selectedBook != null) confirmCompleteSLYBook = selectedBook },
                            enabled = canComplete,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("sly_book_completed_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedBook != null) "BOOK COMPLETED — ${selectedBook.bookName}" else "BOOK COMPLETED (Select SLY Book)",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                // --- ETC SECTION (Completely separate collection & button) ---
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showAddBookDialog = true },
                            modifier = Modifier.weight(1f).testTag("etc_add_book_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add ETC Book", color = MaterialTheme.colorScheme.onPrimary)
                        }
                        OutlinedButton(
                            onClick = { showAddReadingLogDialog = true },
                            enabled = uiState.etcBooks.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("etc_add_log_button")
                        ) {
                            Text("Log Pages")
                        }
                    }
                }

                if (uiState.etcBooks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Book,
                            title = "No Other books added",
                            description = "Track non-syllabus organizational or reference books separately from SLY.",
                            actionLabel = "Add ETC Book",
                            onAction = { showAddBookDialog = true }
                        )
                    }
                } else {
                    items(uiState.etcBooks, key = { "etc_${it.id}" }) { book ->
                        val isSelected = selectedETCBookId == book.id
                        BookProgressCard(
                            bookName = book.bookName,
                            pagesRead = book.pagesRead,
                            totalPages = book.totalPages,
                            status = book.status,
                            lastReadingDate = book.lastReadingDate,
                            isSelected = isSelected,
                            onSelect = { selectedETCBookId = book.id },
                            onReopen = { onReopenETCBook(book.id) },
                            onDelete = { onDeleteETCBook(book) }
                        )
                    }

                    if (uiState.etcLogs.isNotEmpty()) {
                        item { SectionHeader(title = "ETC Reading Logs") }
                        items(uiState.etcLogs.take(10), key = { "etclog_${it.id}" }) { log ->
                            val bName = uiState.etcBooks.firstOrNull { it.id == log.bookId }?.bookName ?: "Book"
                            ReadingLogRowCard(
                                bookName = bName,
                                date = log.date,
                                pagesRead = log.pagesRead,
                                chapter = log.chapterTopic,
                                notes = log.notes,
                                onDelete = { onDeleteETCLog(log) }
                            )
                        }
                    }

                    // Separate prominent BOOK COMPLETED button at bottom of ETC section
                    item {
                        val selectedBook = uiState.etcBooks.firstOrNull { it.id == selectedETCBookId }
                        val canComplete = selectedBook != null && selectedBook.status != BookStatus.COMPLETED
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { if (selectedBook != null) confirmCompleteETCBook = selectedBook },
                            enabled = canComplete,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("etc_book_completed_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedBook != null) "BOOK COMPLETED — ${selectedBook.bookName}" else "BOOK COMPLETED (Select ETC Book)",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddBookDialog) {
        AddBookDialog(
            categoryLabel = if (selectedTab == 0) "From Syllabus (SLY)" else "Other (ETC)",
            onDismiss = { showAddBookDialog = false },
            onSave = { name, totalPages ->
                if (selectedTab == 0) onAddSLYBook(name, totalPages) else onAddETCBook(name, totalPages)
                showAddBookDialog = false
            }
        )
    }

    if (showAddReadingLogDialog) {
        val books = if (selectedTab == 0) {
            uiState.slyBooks.map { it.id to it.bookName }
        } else {
            uiState.etcBooks.map { it.id to it.bookName }
        }
        val initialSelected = if (selectedTab == 0) selectedSLYBookId else selectedETCBookId
        AddReadingLogDialog(
            books = books,
            initialBookId = initialSelected ?: books.firstOrNull()?.first,
            onDismiss = { showAddReadingLogDialog = false },
            onSave = { bookId, date, pages, chapter, notes ->
                if (selectedTab == 0) onAddSLYLog(bookId, date, pages, chapter, notes)
                else onAddETCLog(bookId, date, pages, chapter, notes)
                showAddReadingLogDialog = false
            }
        )
    }

    if (confirmCompleteSLYBook != null) {
        val book = confirmCompleteSLYBook!!
        AlertDialog(
            onDismissRequest = { confirmCompleteSLYBook = null },
            containerColor = tokens.cardSurface,
            title = { Text("Complete SLY Book?") },
            text = { Text("Mark only \"${book.bookName}\" (From Syllabus) as completed?") },
            confirmButton = {
                Button(
                    onClick = {
                        onCompleteSLYBook(book.id)
                        confirmCompleteSLYBook = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                ) { Text("Confirm", color = MaterialTheme.colorScheme.onPrimary) }
            },
            dismissButton = { TextButton(onClick = { confirmCompleteSLYBook = null }) { Text("Cancel") } }
        )
    }

    if (confirmCompleteETCBook != null) {
        val book = confirmCompleteETCBook!!
        AlertDialog(
            onDismissRequest = { confirmCompleteETCBook = null },
            containerColor = tokens.cardSurface,
            title = { Text("Complete ETC Book?") },
            text = { Text("Mark only \"${book.bookName}\" (Other) as completed?") },
            confirmButton = {
                Button(
                    onClick = {
                        onCompleteETCBook(book.id)
                        confirmCompleteETCBook = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                ) { Text("Confirm", color = MaterialTheme.colorScheme.onPrimary) }
            },
            dismissButton = { TextButton(onClick = { confirmCompleteETCBook = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun BookProgressCard(
    bookName: String,
    pagesRead: Int,
    totalPages: Int?,
    status: String,
    lastReadingDate: String?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    val progressPct = AnalyticsCalculator.calculateBookProgressPercent(pagesRead, totalPages)
    val remaining = AnalyticsCalculator.calculateRemainingPages(pagesRead, totalPages)
    val isCompleted = status == BookStatus.COMPLETED

    ForestCard(
        onClick = onSelect,
        borderColor = when {
            isSelected -> tokens.vibrantAccent
            isCompleted -> tokens.softAccent.copy(alpha = 0.5f)
            else -> tokens.cardBorder
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = bookName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPillBadge(
                        label = if (isCompleted) "Completed" else if (isSelected) "Selected" else "Reading",
                        color = if (isCompleted) tokens.vibrantAccent else tokens.softAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val pageLine = buildString {
                    append("$pagesRead pages read")
                    if (totalPages != null) append(" of $totalPages")
                    if (remaining != null && !isCompleted) append(" • $remaining left")
                }
                Text(pageLine, style = MonoMetricSmall, color = MaterialTheme.colorScheme.onSurface)
                if (lastReadingDate != null) {
                    Text(
                        "Last read: ${DateUtils.formatShortDate(lastReadingDate)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                }
            }
            if (isCompleted) {
                TextButton(onClick = onReopen) { Text("Reopen") }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete book", tint = tokens.mutedText)
            }
        }
        if (progressPct != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearProgressIndicator(
                    progress = { progressPct / 100f },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape),
                    color = tokens.vibrantAccent,
                    trackColor = tokens.cardBorder,
                    strokeCap = StrokeCap.Round
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("$progressPct%", style = MonoMetricSmall, color = tokens.vibrantAccent)
            }
        }
    }
}

@Composable
private fun ReadingLogRowCard(
    bookName: String,
    date: String,
    pagesRead: Int,
    chapter: String,
    notes: String,
    onDelete: () -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    ForestCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(bookName, style = MaterialTheme.typography.titleSmall)
                if (chapter.isNotBlank()) {
                    Text(chapter, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
                Text(DateUtils.formatShortDate(date), style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                if (notes.isNotBlank()) {
                    Text(notes, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
            }
            StatusPillBadge(label = "+$pagesRead pg", color = tokens.vibrantAccent)
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete reading log", tint = tokens.mutedText)
            }
        }
    }
}

@Composable
private fun AddBookDialog(
    categoryLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, Int?) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var bookName by remember { mutableStateOf("") }
    var totalPages by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = { Text("Add Book — $categoryLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bookName,
                    onValueChange = { bookName = it },
                    label = { Text("Book Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalPages,
                    onValueChange = { totalPages = it.filter(Char::isDigit).take(5) },
                    label = { Text("Total Pages (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(bookName, totalPages.toIntOrNull()) },
                enabled = bookName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
            ) { Text("Add Book", color = MaterialTheme.colorScheme.onPrimary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddReadingLogDialog(
    books: List<Pair<Long, String>>,
    initialBookId: Long?,
    onDismiss: () -> Unit,
    onSave: (Long, String, Int, String, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var chosenBookId by remember { mutableStateOf(initialBookId ?: books.firstOrNull()?.first ?: 0L) }
    var date by remember { mutableStateOf(DateUtils.todayIso()) }
    var pagesText by remember { mutableStateOf("") }
    var chapter by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = { Text("Add Reading Record") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Book", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                books.forEach { (id, name) ->
                    FilterChip(
                        selected = chosenBookId == id,
                        onClick = { chosenBookId = id },
                        label = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pagesText,
                    onValueChange = { pagesText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Pages Read *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter / Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val pages = pagesText.toIntOrNull() ?: 0
            Button(
                onClick = {
                    onSave(chosenBookId, DateUtils.toIso(DateUtils.parseIso(date)), pages, chapter, notes)
                },
                enabled = chosenBookId > 0L && pages > 0,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
            ) { Text("Save", color = MaterialTheme.colorScheme.onPrimary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// =========================================================================
// 6.3 SELF IMPROVEMENT (SEI — QURAN & HADIS SEPARATE)
// =========================================================================
@Composable
fun StudySEIScreen(
    uiState: HabitFlowUiState,
    onBack: () -> Unit,
    onAddQuran: (String, String, Int?, Int?, Int?, String) -> Unit,
    onDeleteQuran: (QuranRecordEntity) -> Unit,
    onAddHadith: (String, String, String, Int, String) -> Unit,
    onDeleteHadith: (HadithRecordEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val tokens = HabitFlowThemeTokens.colors
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Quran, 1 = Hadis
    var showAddQuranDialog by remember { mutableStateOf(false) }
    var showAddHadithDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("sei_screen")
    ) {
        SubScreenTopBar(
            title = "Self Improvement (SEI)",
            subtitle = "Quran & Hadis tracked separately",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        if (selectedTab == 0) showAddQuranDialog = true else showAddHadithDialog = true
                    },
                    modifier = Modifier.testTag("sei_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add SEI record", tint = tokens.vibrantAccent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("sei_tab_quran")
                    ) { Text("Quran (Ayat)") }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("sei_tab_hadis")
                    ) { Text("Hadis") }
                }
            }

            if (selectedTab == 0) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StudyStatMiniCard("Today", "${uiState.quranAnalytics.todayCount}", Modifier.weight(1f))
                        StudyStatMiniCard("Week", "${uiState.quranAnalytics.weeklyCount}", Modifier.weight(1f))
                        StudyStatMiniCard("Month", "${uiState.quranAnalytics.monthlyCount}", Modifier.weight(1f))
                        StudyStatMiniCard("Lifetime", "${uiState.quranAnalytics.lifetimeCount}", Modifier.weight(1f))
                    }
                }
                item {
                    SectionHeader(
                        title = "Quran History",
                        actionLabel = "Add Quran",
                        onActionClick = { showAddQuranDialog = true }
                    )
                }
                if (uiState.quranRecords.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.AutoStories,
                            title = "No Quran records yet",
                            description = "Record Surah name and starting/ending Ayat or enter total Ayat manually.",
                            actionLabel = "Log Quran",
                            onAction = { showAddQuranDialog = true }
                        )
                    }
                } else {
                    items(uiState.quranRecords, key = { "q_${it.id}" }) { rec ->
                        ForestCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.surahName, style = MaterialTheme.typography.titleSmall)
                                    val range = if (rec.startingAyat != null && rec.endingAyat != null) {
                                        "Ayat ${rec.startingAyat}–${rec.endingAyat} • "
                                    } else ""
                                    Text(
                                        "$range${DateUtils.formatShortDate(rec.date)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.mutedText
                                    )
                                    if (rec.notes.isNotBlank()) {
                                        Text(rec.notes, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                    }
                                }
                                StatusPillBadge(label = "${rec.totalAyat} Ayat", color = tokens.vibrantAccent)
                                IconButton(onClick = { onDeleteQuran(rec) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete Quran record", tint = tokens.mutedText)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        StudyStatMiniCard("Today", "${uiState.hadithAnalytics.todayCount}", Modifier.weight(1f))
                        StudyStatMiniCard("Week", "${uiState.hadithAnalytics.weeklyCount}", Modifier.weight(1f))
                        StudyStatMiniCard("Month", "${uiState.hadithAnalytics.monthlyCount}", Modifier.weight(1f))
                        StudyStatMiniCard("Lifetime", "${uiState.hadithAnalytics.lifetimeCount}", Modifier.weight(1f))
                    }
                }
                item {
                    SectionHeader(
                        title = "Hadis History",
                        actionLabel = "Add Hadis",
                        onActionClick = { showAddHadithDialog = true }
                    )
                }
                if (uiState.hadithRecords.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.MenuBook,
                            title = "No Hadis records yet",
                            description = "Track your Hadith studies by book, chapter, and count separately from Quran.",
                            actionLabel = "Log Hadis",
                            onAction = { showAddHadithDialog = true }
                        )
                    }
                } else {
                    items(uiState.hadithRecords, key = { "h_${it.id}" }) { rec ->
                        ForestCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.bookName, style = MaterialTheme.typography.titleSmall)
                                    if (rec.chapterTopic.isNotBlank()) {
                                        Text(rec.chapterTopic, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                    }
                                    Text(DateUtils.formatShortDate(rec.date), style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                                    if (rec.notes.isNotBlank()) {
                                        Text(rec.notes, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                    }
                                }
                                StatusPillBadge(label = "${rec.hadithCount} Hadith", color = tokens.softAccent)
                                IconButton(onClick = { onDeleteHadith(rec) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete Hadith record", tint = tokens.mutedText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddQuranDialog) {
        AddQuranDialog(
            onDismiss = { showAddQuranDialog = false },
            onSave = { date, surah, start, end, manual, notes ->
                onAddQuran(date, surah, start, end, manual, notes)
                showAddQuranDialog = false
            }
        )
    }

    if (showAddHadithDialog) {
        AddHadithDialog(
            onDismiss = { showAddHadithDialog = false },
            onSave = { date, book, chapter, count, notes ->
                onAddHadith(date, book, chapter, count, notes)
                showAddHadithDialog = false
            }
        )
    }
}

@Composable
private fun AddQuranDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int?, Int?, Int?, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var date by remember { mutableStateOf(DateUtils.todayIso()) }
    var surahName by remember { mutableStateOf("") }
    var startAyat by remember { mutableStateOf("") }
    var endAyat by remember { mutableStateOf("") }
    var manualTotal by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val startInt = startAyat.toIntOrNull()
    val endInt = endAyat.toIntOrNull()
    val manualInt = manualTotal.toIntOrNull()
    val calculatedTotal = AnalyticsCalculator.calculateQuranAyatCount(startInt, endInt, manualInt)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = { Text("Record Quran Study") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = surahName,
                    onValueChange = { surahName = it },
                    label = { Text("Surah Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startAyat,
                        onValueChange = { startAyat = it.filter(Char::isDigit).take(4) },
                        label = { Text("Start Ayat") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endAyat,
                        onValueChange = { endAyat = it.filter(Char::isDigit).take(4) },
                        label = { Text("End Ayat") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = manualTotal,
                    onValueChange = { manualTotal = it.filter(Char::isDigit).take(5) },
                    label = { Text("Manual Total Ayat (if range omitted)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Total Ayat to record: $calculatedTotal",
                    style = MonoMetricSmall,
                    color = tokens.vibrantAccent
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(DateUtils.toIso(DateUtils.parseIso(date)), surahName, startInt, endInt, manualInt, notes)
                },
                enabled = surahName.isNotBlank() && calculatedTotal > 0,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
            ) { Text("Save", color = MaterialTheme.colorScheme.onPrimary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddHadithDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, String) -> Unit
) {
    val tokens = HabitFlowThemeTokens.colors
    var date by remember { mutableStateOf(DateUtils.todayIso()) }
    var bookName by remember { mutableStateOf("") }
    var chapter by remember { mutableStateOf("") }
    var countText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val countInt = countText.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.cardSurface,
        title = { Text("Record Hadis Study") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bookName,
                    onValueChange = { bookName = it },
                    label = { Text("Hadith Book Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter / Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Number of Hadith Studied *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(DateUtils.toIso(DateUtils.parseIso(date)), bookName, chapter, countInt, notes)
                },
                enabled = bookName.isNotBlank() && countInt > 0,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
            ) { Text("Save", color = MaterialTheme.colorScheme.onPrimary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun StudyStatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    val tokens = HabitFlowThemeTokens.colors
    ForestCard(contentPadding = PaddingValues(12.dp), modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MonoMetricMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun ObsMiniStat(label: String, value: String) {
    val tokens = HabitFlowThemeTokens.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MonoMetricMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
    }
}

@Composable
private fun GoalProgressRow(label: String, current: String, target: String, progress: Float) {
    val tokens = HabitFlowThemeTokens.colors
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            Text("$current / $target", style = MonoMetricSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = tokens.vibrantAccent,
            trackColor = tokens.cardBorder,
            strokeCap = StrokeCap.Round
        )
    }
}
