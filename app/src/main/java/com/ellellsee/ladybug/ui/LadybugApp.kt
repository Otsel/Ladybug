package com.ellellsee.ladybug.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ellellsee.ladybug.ui.cycle.CycleScreen
import com.ellellsee.ladybug.ui.dashboard.DashboardScreen
import com.ellellsee.ladybug.ui.metrics.MetricsScreen
import com.ellellsee.ladybug.ui.onboarding.OnboardingRoute
import com.ellellsee.ladybug.ui.profile.ProfileRoute
import com.ellellsee.ladybug.ui.settings.SettingsScreen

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
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.onAppForegrounded()
            }
            MainAppHost()
        }
    }
}

@Composable
private fun MainAppHost() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showProfile by rememberSaveable { mutableStateOf(false) }

    if (showProfile) {
        ProfileRoute(onBack = { showProfile = false })
    } else {
        MainScaffold(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onOpenProfile = { showProfile = true }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onOpenProfile: () -> Unit
) {
    val tabs = remember {
        listOf(
            NavTab("Today", Icons.Outlined.Home),
            NavTab("Metrics", Icons.AutoMirrored.Outlined.ShowChart),
            NavTab("Cycle", Icons.Outlined.CalendarMonth),
            NavTab("Settings", Icons.Outlined.Tune)
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tabs[selectedTab].label,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    Surface(
                        onClick = onOpenProfile,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = "Profile",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { onTabSelected(index) },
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
            else -> SettingsScreen(modifier = Modifier.padding(innerPadding))
        }
    }
}
