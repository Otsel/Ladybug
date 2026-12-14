package com.ladybug.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ladybug.app.ui.cycle.CycleScreen
import com.ladybug.app.ui.dashboard.DashboardScreen
import com.ladybug.app.ui.metrics.MetricsScreen
import com.ladybug.app.ui.onboarding.OnboardingRoute

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
fun LadybugApp(
    viewModel: MainViewModel = hiltViewModel()
) {
    val entryState by viewModel.entryState.collectAsStateWithLifecycle()

    when (entryState) {
        AppEntryState.Loading -> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {}
        }
        AppEntryState.Onboarding -> {
            OnboardingRoute()
        }
        AppEntryState.Main -> {
            MainScaffold()
        }
    }
}

@Composable
private fun MainScaffold() {
    val tabs = remember {
        listOf(
            NavTab("Today", Icons.Outlined.Home),
            NavTab("Metrics", Icons.AutoMirrored.Outlined.ShowChart),
            NavTab("Cycle", Icons.Outlined.CalendarMonth),
            NavTab("Settings", Icons.Outlined.Tune)
        )
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> DashboardScreen(modifier = Modifier.padding(innerPadding))
            1 -> MetricsScreen(modifier = Modifier.padding(innerPadding))
            2 -> CycleScreen(modifier = Modifier.padding(innerPadding))
            else -> PlaceholderScreen(
                title = "${tabs[selectedTab].label} Screen",
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "$title — ready for implementation")
    }
}
