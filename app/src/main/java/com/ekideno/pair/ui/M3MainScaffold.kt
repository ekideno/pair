package com.ekideno.pair.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ekideno.pair.R

/**
 * Material 3 flavor of the main scaffold: a standard [NavigationBar] bottom
 * bar with labeled items instead of the legacy rounded pill card. Keeps the
 * same tab/index model as the classic [MainScaffold] so the pager state and
 * shared [ScheduleViewModel] are identical.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun M3MainScaffold(
    viewModel: ScheduleViewModel,
    pagerState: PagerState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (Tab) -> Unit,
    onAddLesson: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLesson: (Long) -> Unit
) {
    val currentTab = Tab.entries.getOrNull(pagerState.currentPage) ?: Tab.TODAY
    val onHaptic = rememberHapticConfirm()
    val onHapticAdd = rememberHaptic(android.view.HapticFeedbackConstants.TOGGLE_ON)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Icon(
                        painter = painterResource(R.drawable.ic_logo),
                        contentDescription = "Pair",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(width = 15.dp, height = 23.dp)
                    )
                },
                actions = {
                    if (currentTab == Tab.WEEK) {
                        IconButton(onClick = {
                            onHapticAdd()
                            onAddLesson()
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = "Добавить пару")
                        }
                    }
                    IconButton(onClick = {
                        onHaptic()
                        onOpenSettings()
                    }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Настройки")
                    }
                }
            )
        },
        bottomBar = {
            M3BottomBar(
                currentTab = currentTab,
                onSelectTab = { tab ->
                    onHaptic()
                    onSelectTab(tab)
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .padding(top = padding.calculateTopPadding())
                .padding(bottom = padding.calculateBottomPadding())
        ) { page ->
            when (Tab.entries[page]) {
                Tab.TODAY -> M3TodayScreen(
                    viewModel = viewModel,
                    onOpenLesson = onOpenLesson
                )
                Tab.WEEK -> M3WeekScreen(
                    viewModel = viewModel,
                    onOpenLesson = onOpenLesson
                )
            }
        }
    }
}

@Composable
private fun M3BottomBar(
    currentTab: Tab,
    onSelectTab: (Tab) -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = currentTab == Tab.TODAY,
            onClick = { onSelectTab(Tab.TODAY) },
            icon = { Icon(Icons.Filled.Today, contentDescription = null) },
            label = { Text("Сегодня") },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primary,
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.onPrimary
            )
        )
        NavigationBarItem(
            selected = currentTab == Tab.WEEK,
            onClick = { onSelectTab(Tab.WEEK) },
            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
            label = { Text("Неделя") },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primary,
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.onPrimary
            )
        )
    }
}