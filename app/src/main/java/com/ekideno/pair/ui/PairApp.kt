package com.ekideno.pair.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ekideno.pair.R
import com.ekideno.pair.data.prefs.AppearancePrefs
import com.ekideno.pair.data.prefs.AppearanceSettings
import com.ekideno.pair.data.prefs.UiVariant
import com.ekideno.pair.ui.theme.amoledCardBorder
import com.ekideno.pair.ui.theme.amoledOutline
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal enum class Tab(val index: Int) {
    TODAY(0), WEEK(1)
}

private sealed interface AppScreen {
    data object Main : AppScreen
    data class Detail(val lessonId: Long) : AppScreen
    data class Edit(val lessonId: Long, val duplicateOf: Long = 0L, val session: Int = 0) : AppScreen
    data object Settings : AppScreen
}

/** One full turn of the top-bar logo, in degrees. */
private const val LOGO_FULL_TURN_DEGREES = 360f

/** How far past upright the spin carries the logo before the spring settles it back. */
private const val LOGO_OVERSHOOT_DEGREES = 14f

/** Peak scale while the logo spins; it springs back to exactly 1. */
private const val LOGO_PEAK_SCALE = 1.12f

/** Duration of the eased spin-up/spin-down phase (the spring settle follows it). */
private const val LOGO_SPIN_DURATION_MS = 750

/** Rotation angle where the barely-there buildup tick fires. */
private const val LOGO_BUILDUP_DEGREES = 12f

/** Rotation angles where the faint mid-spin ticks fire (evenly spread detents). */
private const val LOGO_MID_TICK_1_DEGREES = 90f
private const val LOGO_MID_TICK_2_DEGREES = 270f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairApp(
    viewModel: ScheduleViewModel = viewModel(),
    appearance: AppearancePrefs,
    appearanceSettings: AppearanceSettings
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }
    var editSession by remember { mutableIntStateOf(0) }

    val pagerState = rememberPagerState(pageCount = { Tab.entries.size })

    fun openEditor(lessonId: Long, duplicateOf: Long = 0L) {
        editSession++
        screen = AppScreen.Edit(lessonId, duplicateOf, editSession)
    }

    // System back (and predictive-back gesture) leaves Editor/Settings and
    // returns to the main screen; the overlay AnimatedContent handles the exit.
    BackHandler(enabled = screen != AppScreen.Main) {
        screen = AppScreen.Main
    }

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

    val selectTab: (Tab) -> Unit = { tab ->
        if (pagerState.currentPage != tab.index) {
            scope.launch {
                pagerState.animateScrollToPage(
                    page = tab.index,
                    animationSpec = tween(
                        durationMillis = 300,
                        easing = EaseInOutCubic
                    )
                )
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (appearance.uiVariant == UiVariant.MATERIAL3) {
            M3MainScaffold(
                viewModel = viewModel,
                pagerState = pagerState,
                snackbarHostState = snackbarHostState,
                onSelectTab = selectTab,
                onAddLesson = { openEditor(0L) },
                onOpenSettings = { screen = AppScreen.Settings },
                onOpenLesson = { id -> screen = AppScreen.Detail(id) }
            )
        } else {
            MainScaffold(
                viewModel = viewModel,
                pagerState = pagerState,
                snackbarHostState = snackbarHostState,
                onSelectTab = selectTab,
                onAddLesson = { openEditor(0L) },
                onOpenSettings = { screen = AppScreen.Settings },
                onEditLesson = { id -> openEditor(id) },
                onOpenLesson = { id -> screen = AppScreen.Detail(id) }
            )
        }

        AnimatedContent(
            targetState = screen,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                (fadeIn(tween(200)) togetherWith fadeOut(tween(200)))
            },
            label = "detailScreen"
        ) { target ->
            when (target) {
                AppScreen.Main -> Box(Modifier.fillMaxSize())

                is AppScreen.Detail -> {
                    LessonScreen(
                        lessonId = target.lessonId,
                        onBack = { screen = AppScreen.Main },
                        onEdit = { id -> openEditor(id) }
                    )
                }

                is AppScreen.Edit -> {
                    val editViewModel = viewModel<LessonEditViewModel>(
                        key = "edit-${target.session}",
                        factory = LessonEditViewModel.factory(target.lessonId, target.duplicateOf)
                    )
                    LessonEditScreen(
                        viewModel = editViewModel,
                        onDone = { screen = AppScreen.Main },
                        onReschedule = {
                            com.ekideno.pair.receiver.ScheduleSync.sync(context)
                        }
                    )
                }

                AppScreen.Settings -> SettingsScreen(
                    onBack = { screen = AppScreen.Main },
                    onExport = { exportLauncher.launch("schedule.json") },
                    onImport = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    appearance = appearance,
                    appearanceSettings = appearanceSettings
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(
    viewModel: ScheduleViewModel,
    pagerState: androidx.compose.foundation.pager.PagerState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (Tab) -> Unit,
    onAddLesson: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditLesson: (Long) -> Unit,
    onOpenLesson: (Long) -> Unit
) {
    val currentTab = Tab.entries.getOrNull(pagerState.currentPage) ?: Tab.TODAY
    val onHaptic = rememberHapticConfirm()
    val onHapticAdd = rememberHaptic(android.view.HapticFeedbackConstants.TOGGLE_ON)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { AnimatedTopBarLogo() },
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
            AppBottomBar(
                currentTab = currentTab,
                onSelectTab = { tab ->
                    onHaptic()
                    onSelectTab(tab)
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (Tab.entries[page]) {
                    Tab.TODAY -> TodayScreen(
                        viewModel = viewModel,
                        onOpenLesson = onOpenLesson
                    )
                    Tab.WEEK -> WeekScreen(
                        viewModel = viewModel,
                        onOpenLesson = onOpenLesson
                    )
                }
            }
        }
    }
}

/**
 * The existing top-bar logo (`R.drawable.ic_logo`, unchanged size/tint) with a
 * premium tap animation shared by both scaffolds: a full 360° turn about its
 * center with smooth acceleration/deceleration, a barely-there spring
 * overshoot as it settles back upright, a subtle scale bump while it spins,
 * and a graded haptic choreography synced to the motion (a contact tick on
 * press and again on landing, faint spin-up/mid-turn ticks in between — see
 * [rememberLogoHapticPulse]). Rapid repeat taps are ignored while it plays,
 * and nothing moves when the system animator duration scale is off.
 */
@Composable
internal fun AnimatedTopBarLogo() {
    val rotation = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val logoPulse = rememberLogoHapticPulse()
    var isAnimating by remember { mutableStateOf(false) }

    // Invisible touch target around the tiny glyph. The glyph itself keeps
    // its original top-bar position (start of the title slot, vertically
    // centered: (48-23)/2 below the box top), so the bar looks unchanged.
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 48.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = !isAnimating,
                onClick = {
                    if (!isAnimating) {
                        // Contact tick, synced with the scale bump starting
                        // below; the rest of the sequence only plays with
                        // the motion itself.
                        logoPulse(LogoHapticPulse.Press)
                        val animationsEnabled = Settings.Global.getFloat(
                            context.contentResolver,
                            Settings.Global.ANIMATOR_DURATION_SCALE,
                            1f
                        ) > 0f
                        if (animationsEnabled) {
                            isAnimating = true
                            scope.launch {
                                try {
                                    coroutineScope {
                                        val spinJob = async {
                                            // Spin: eased up to speed and back
                                            // down, landing just past upright...
                                            rotation.animateTo(
                                                targetValue = LOGO_FULL_TURN_DEGREES + LOGO_OVERSHOOT_DEGREES,
                                                animationSpec = tween(
                                                    durationMillis = LOGO_SPIN_DURATION_MS,
                                                    easing = EaseInOutCubic
                                                )
                                            )
                                            // ...then a soft spring settles the
                                            // overshoot back to exactly one turn.
                                            rotation.animateTo(
                                                targetValue = LOGO_FULL_TURN_DEGREES,
                                                animationSpec = spring(
                                                    dampingRatio = 0.65f,
                                                    stiffness = 220f,
                                                    visibilityThreshold = 0.5f
                                                )
                                            )
                                        }
                                        val scaleJob = async {
                                            scale.animateTo(
                                                targetValue = LOGO_PEAK_SCALE,
                                                animationSpec = spring(
                                                    dampingRatio = 0.75f,
                                                    stiffness = 280f,
                                                    visibilityThreshold = 0.01f
                                                )
                                            )
                                            scale.animateTo(
                                                targetValue = 1f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.85f,
                                                    stiffness = 220f,
                                                    visibilityThreshold = 0.01f
                                                )
                                            )
                                        }
                                        // Mid-spin ticks fired by the rotation
                                        // itself as it crosses each detent, so
                                        // they stay glued to the visual motion.
                                        val tickJob = launch {
                                            var buildupFired = false
                                            var midTicksFired = 0
                                            snapshotFlow { rotation.value }.collect { angle ->
                                                when {
                                                    !buildupFired &&
                                                        angle >= LOGO_BUILDUP_DEGREES -> {
                                                        buildupFired = true
                                                        logoPulse(LogoHapticPulse.Buildup)
                                                    }
                                                    midTicksFired == 0 &&
                                                        angle >= LOGO_MID_TICK_1_DEGREES -> {
                                                        midTicksFired = 1
                                                        logoPulse(LogoHapticPulse.MidSpin)
                                                    }
                                                    midTicksFired == 1 &&
                                                        angle >= LOGO_MID_TICK_2_DEGREES -> {
                                                        midTicksFired = 2
                                                        logoPulse(LogoHapticPulse.MidSpin)
                                                    }
                                                }
                                            }
                                        }
                                        spinJob.await()
                                        // Spring has settled the logo upright:
                                        // the landing tick (same as the press
                                        // tick), then stop watching for detents.
                                        logoPulse(LogoHapticPulse.Settled)
                                        tickJob.cancel()
                                        scaleJob.await()
                                    }
                                    // 360° is 0°: reset so the next tap replays
                                    // from upright and the rest state is exact.
                                    rotation.snapTo(0f)
                                    scale.snapTo(1f)
                                } finally {
                                    isAnimating = false
                                }
                            }
                        }
                    }
                }
            )
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_logo),
            contentDescription = "Pair",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = 12.5.dp)
                .size(width = 15.dp, height = 23.dp)
                .graphicsLayer {
                    rotationZ = rotation.value
                    scaleX = scale.value
                    scaleY = scale.value
                    transformOrigin = TransformOrigin.Center
                }
        )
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        shape = RoundedCornerShape(32.dp),
        border = amoledCardBorder(),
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
    // Selected tab paints with primary itself — the same color as the
    // top-bar logo — with onPrimary content on top of it.
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "tabContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
        else LocalContentColor.current,
        label = "tabContent"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(containerColor)
            .then(if (!selected) Modifier.amoledOutline(RoundedCornerShape(18.dp)) else Modifier)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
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