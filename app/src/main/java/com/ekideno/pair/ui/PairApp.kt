package com.ekideno.pair.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

private enum class Tab(val index: Int) {
    TODAY(0), WEEK(1)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairApp(viewModel: ScheduleViewModel = viewModel()) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editing by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var editSession by remember { mutableStateOf(0) }

    val pagerState = rememberPagerState(pageCount = { Tab.entries.size })
    var currentTab by remember { mutableStateOf(Tab.TODAY) }

    // Notifications permission
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val mgr = context.getSystemService(android.app.NotificationManager::class.java)
            if (!mgr.areNotificationsEnabled()) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        viewModel.messages.collect { message ->
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
    }

    // Keep the selected tab in sync with the pager (swipe updates tab highlight)
    LaunchedEffect(pagerState.currentPage) {
        currentTab = Tab.entries.firstOrNull { it.index == pagerState.currentPage } ?: Tab.TODAY
    }

    // Export JSON
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            writeUri(context, uri, viewModel.exportJson())
        }
    }

    // Import JSON
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val text = readUri(context, uri)
            if (text != null) {
                viewModel.importJson(text)
            }
        }
    }

    fun openEditor(lessonId: Long, duplicateOf: Long = 0L) {
        editing = Pair(lessonId, duplicateOf)
        editSession++
    }

    val editingPair = editing
    if (editingPair != null) {
        BackHandler { editing = null }
        val editViewModel = viewModel<LessonEditViewModel>(
            key = "edit-$editSession",
            factory = LessonEditViewModel.factory(editingPair.first, editingPair.second)
        )
        LessonEditScreen(
            viewModel = editViewModel,
            onDone = { editing = null },
            onReschedule = {
                com.ekideno.pair.receiver.ScheduleSync.sync(context)
            }
        )
        return
    }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(
            onBack = { showSettings = false },
            onExport = { exportLauncher.launch("schedule.json") },
            onImport = { importLauncher.launch(arrayOf("application/json", "text/*")) }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pair") },
                actions = {
                    if (currentTab == Tab.WEEK) {
                        IconButton(onClick = { openEditor(0L) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Добавить пару")
                        }
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Настройки")
                    }
                }
            )
        },
        bottomBar = {
            AppBottomBar(
                currentTab = currentTab,
                onSelectTab = { tab ->
                    scope.launch { pagerState.animateScrollToPage(tab.index) }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                when (Tab.entries[page]) {
                    Tab.TODAY -> TodayScreen(
                        viewModel = viewModel,
                        onEditLesson = { id -> openEditor(id) }
                    )
                    Tab.WEEK -> WeekScreen(
                        viewModel = viewModel,
                        onEditLesson = { id -> openEditor(id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppBottomBar(
    currentTab: Tab,
    onSelectTab: (Tab) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TabItem(
                selected = currentTab == Tab.TODAY,
                onClick = { onSelectTab(Tab.TODAY) },
                icon = { Icon(Icons.Filled.Today, contentDescription = "Сегодня") },
                modifier = Modifier.weight(1f)
            )
            TabItem(
                selected = currentTab == Tab.WEEK,
                onClick = { onSelectTab(Tab.WEEK) },
                icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Неделя") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TabItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
    }
}

private fun writeUri(context: android.content.Context, uri: Uri, content: String) {
    try {
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        }
    } catch (_: Exception) {
    }
}

private fun readUri(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    } catch (_: Exception) {
        null
    }
}
