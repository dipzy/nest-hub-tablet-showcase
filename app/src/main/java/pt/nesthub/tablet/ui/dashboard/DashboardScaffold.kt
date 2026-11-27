package pt.nesthub.tablet.ui.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Today
import androidx.compose.ui.platform.LocalContext
import pt.nesthub.tablet.ui.util.ExternalIntents
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.unit.dp
import pt.nesthub.tablet.ui.copy.HomeLabels
import pt.nesthub.tablet.ui.DashboardTab
import pt.nesthub.tablet.ui.HubUiState
import pt.nesthub.tablet.ui.HubViewModel

@Composable
fun DashboardScaffold(
    state: HubUiState,
    viewModel: HubViewModel,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { viewModel.onUserInteraction() })
                },
    ) {
        Surface(tonalElevation = 3.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.dashboardTab == DashboardTab.HOME) {
                        AssistChip(
                            onClick = { viewModel.openSettings() },
                            label = { Text(HomeLabels.sourceChip(state.settings.homeBackend)) },
                        )
                    }
                    DashboardTab.entries.forEach { tab ->
                        FilterChip(
                            selected = state.dashboardTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            label = { Text(tabLabel(tab)) },
                            leadingIcon = {
                                Icon(
                                    when (tab) {
                                        DashboardTab.YOUR_DAY -> Icons.Outlined.Today
                                        DashboardTab.CALENDAR -> Icons.Outlined.CalendarMonth
                                        DashboardTab.HOME -> Icons.Outlined.Home
                                        DashboardTab.MEDIA -> Icons.Outlined.Speaker
                                        DashboardTab.CLOCK -> Icons.Outlined.Schedule
                                    },
                                    contentDescription = null,
                                )
                            },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { ExternalIntents.launchGoogleAssistant(context) }) {
                        Icon(Icons.Outlined.Mic, contentDescription = "Assistente Google")
                    }
                    IconButton(onClick = { viewModel.enterAmbient() }) {
                        Icon(Icons.Outlined.Photo, contentDescription = "Modo Ambiente")
                    }
                    IconButton(onClick = { viewModel.toggleNightDim() }) {
                        Icon(Icons.Outlined.Bedtime, contentDescription = "Modo Noite")
                    }
                    IconButton(onClick = { viewModel.openSettings() }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Definições")
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
        ) {
            content()
        }
    }
}

private fun tabLabel(tab: DashboardTab): String =
    when (tab) {
        DashboardTab.YOUR_DAY -> "O teu dia"
        DashboardTab.CALENDAR -> "Agenda"
        DashboardTab.HOME -> "Casa"
        DashboardTab.MEDIA -> "Multimédia"
        DashboardTab.CLOCK -> "Relógio"
    }