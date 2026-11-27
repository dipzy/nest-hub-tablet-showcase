package pt.nesthub.tablet.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.viewmodel.compose.viewModel
import pt.nesthub.tablet.NestHubApplication
import pt.nesthub.tablet.ui.ambient.AmbientScreen
import pt.nesthub.tablet.ui.dashboard.DashboardScaffold
import pt.nesthub.tablet.ui.dashboard.tabs.CalendarTab
import pt.nesthub.tablet.ui.dashboard.tabs.ClockTab
import pt.nesthub.tablet.ui.dashboard.tabs.HomeTab
import pt.nesthub.tablet.ui.dashboard.tabs.MediaTab
import pt.nesthub.tablet.ui.dashboard.tabs.OverviewTab
import pt.nesthub.tablet.presentation.home.HomeViewModel
import pt.nesthub.tablet.ui.help.HelpScreen
import pt.nesthub.tablet.ui.onboarding.WelcomeOnboardingScreen
import pt.nesthub.tablet.ui.settings.SettingsScreen
import pt.nesthub.tablet.ui.theme.NestHubTheme
import pt.nesthub.tablet.ui.util.applyImmersiveFullscreen

@Composable
fun NestHubApp(application: NestHubApplication) {
    val factory = AppViewModelFactory(application.container)
    val viewModel: HubViewModel = viewModel(factory = factory)
    val homeViewModel: HomeViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsState()
    val homeState by homeViewModel.state.collectAsState()
    val activity = LocalContext.current as? Activity
    LaunchedEffect(state.settings.keepScreenOn) {
        activity?.applyImmersiveFullscreen(state.settings.keepScreenOn)
    }

    val modifier =
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(state.screen) {
                if (state.screen == HubScreen.AMBIENT) {
                    detectDragGestures { _, _ -> viewModel.wakeDashboard() }
                }
            }

    NestHubTheme(darkTheme = state.settings.nightModeDimEnabled) {
        when (state.screen) {
        HubScreen.ONBOARDING ->
            WelcomeOnboardingScreen(
                onChooseDemo = viewModel::onboardingChooseDemo,
                onChooseHomeAssistant = viewModel::onboardingChooseHomeAssistant,
                onOpenSettings = viewModel::openSettings,
                onFinish = viewModel::finishOnboarding,
            )
        HubScreen.AMBIENT ->
            AmbientScreen(
                settings = state.settings,
                weather = state.weather,
                nightDim = state.nightDimActive,
                onWake = viewModel::wakeDashboard,
            )
        HubScreen.DASHBOARD ->
            DashboardScaffold(state = state, viewModel = viewModel, modifier = modifier) {
                when (state.dashboardTab) {
                    DashboardTab.YOUR_DAY -> OverviewTab(state, viewModel)
                    DashboardTab.CALENDAR -> CalendarTab(state, viewModel)
                    DashboardTab.HOME -> HomeTab(homeState, state.settings, homeViewModel, viewModel)
                    DashboardTab.MEDIA -> MediaTab(state, viewModel)
                    DashboardTab.CLOCK -> ClockTab(state, viewModel)
                }
            }
        HubScreen.SETTINGS -> SettingsScreen(state, viewModel)
        HubScreen.HELP -> HelpScreen(onBack = viewModel::closeHelp)
        }
    }
}