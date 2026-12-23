package com.coding.iperf3client.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.coding.iperf3client.R
import com.coding.iperf3client.data.SavedServer
import com.coding.iperf3client.data.Settings
import com.coding.iperf3client.iperf.SessionState
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.ui.components.AnimatedBackground
import com.coding.iperf3client.ui.components.FloatingPillBar
import com.coding.iperf3client.ui.components.PillBarItem
import com.coding.iperf3client.ui.history.HistoryScreen
import com.coding.iperf3client.ui.history.HistoryViewModel
import com.coding.iperf3client.ui.history.ResultScreen
import com.coding.iperf3client.ui.servers.ServersSheet
import com.coding.iperf3client.ui.servers.ServersViewModel
import com.coding.iperf3client.ui.settings.LicencesScreen
import com.coding.iperf3client.ui.settings.SettingsScreen
import com.coding.iperf3client.ui.settings.SettingsViewModel
import com.coding.iperf3client.ui.test.TestScreen
import com.coding.iperf3client.ui.test.TestViewModel
import com.coding.iperf3client.ui.theme.Dimens
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.serialization.Serializable

@Serializable
private data object TestRoute : NavKey

@Serializable
private data object HistoryRoute : NavKey

@Serializable
private data class ResultRoute(val id: Long) : NavKey

@Serializable
private data object SettingsRoute : NavKey

@Serializable
private data object LicencesRoute : NavKey

/** The view models live as long as the activity, since the tabs share what they hold. */
class AppViewModels(
    val test: TestViewModel,
    val servers: ServersViewModel,
    val history: HistoryViewModel,
    val settings: SettingsViewModel,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppNavigation(settings: Settings, viewModels: AppViewModels) {
    // The test screen is always at the bottom, so back leads there from every other tab
    val backStack = rememberNavBackStack(TestRoute)
    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    fun open(tab: NavKey) {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (tab != TestRoute) backStack.add(tab)
    }

    val session by viewModels.test.sessionState.collectAsStateWithLifecycle()
    var areServersOpen by rememberSaveable { mutableStateOf(false) }
    val backdrop = rememberHazeState()
    val isTyping = WindowInsets.isImeVisible
    val contentPadding = contentPadding(isTyping)

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().hazeSource(backdrop)) {
            // Holds still during a test, so that drawing it takes nothing away from the measurement
            AnimatedBackground(moving = settings.animatedBackground && session !is SessionState.Active)
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                NavDisplay(
                    backStack = backStack,
                    onBack = back,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    popTransitionSpec = { fadeIn() togetherWith fadeOut() },
                    entryProvider = entryProvider {
                        entry<TestRoute> {
                            TestScreen(viewModels.test, settings.speedUnit, contentPadding, onOpenServers = { areServersOpen = true })
                        }
                        entry<HistoryRoute> {
                            HistoryScreen(viewModels.history, settings.speedUnit, contentPadding, onOpen = { backStack.add(ResultRoute(it.id)) })
                        }
                        entry<ResultRoute> { route ->
                            ResultScreen(
                                resultId = route.id,
                                viewModel = viewModels.history,
                                speedUnit = settings.speedUnit,
                                contentPadding = contentPadding,
                                onBack = back,
                                onRunAgain = {
                                    open(TestRoute)
                                    viewModels.test.runAgain(it)
                                },
                            )
                        }
                        entry<SettingsRoute> {
                            SettingsScreen(settings, viewModels.settings::update, contentPadding, onOpenLicences = { backStack.add(LicencesRoute) })
                        }
                        entry<LicencesRoute> { LicencesScreen(contentPadding, back) }
                    },
                )
            }
        }
        AnimatedVisibility(
            visible = !isTyping,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            val currentTab = backStack.getOrNull(1) ?: TestRoute
            FloatingPillBar(
                items = listOf(
                    PillBarItem(stringResource(R.string.tab_test), R.drawable.ic_speed, currentTab == TestRoute) { open(TestRoute) },
                    PillBarItem(stringResource(R.string.tab_history), R.drawable.ic_history, currentTab == HistoryRoute) { open(HistoryRoute) },
                    PillBarItem(stringResource(R.string.tab_settings), R.drawable.ic_settings, currentTab == SettingsRoute) { open(SettingsRoute) },
                ),
                backdrop = backdrop,
                modifier = Modifier.padding(
                    bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + Dimens.SpaceSmall,
                ),
            )
        }
    }

    if (areServersOpen) {
        ServersSheet(
            viewModel = viewModels.servers,
            draft = viewModels.test.form.let {
                SavedServer(name = "", host = it.host.trim(), port = it.port.toIntOrNull() ?: TestConfig.DEFAULT_PORT)
            },
            onPick = { host, port ->
                viewModels.test.edit(viewModels.test.form.copy(host = host, port = port.toString()))
                areServersOpen = false
            },
            onDismiss = { areServersOpen = false },
        )
    }
}

private val PillBarHeight = 64.dp

/** Keeps content clear of the system bars and of the bar floating at the bottom. */
@Composable
private fun contentPadding(isTyping: Boolean): PaddingValues {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val bar = if (isTyping) 0.dp else PillBarHeight + Dimens.SpaceSmall
    return PaddingValues(
        start = insets.calculateStartPadding(direction) + Dimens.SpaceLarge,
        top = insets.calculateTopPadding(),
        end = insets.calculateEndPadding(direction) + Dimens.SpaceLarge,
        // Includes the keyboard while it is open
        bottom = insets.calculateBottomPadding() + bar + Dimens.SpaceMedium,
    )
}
