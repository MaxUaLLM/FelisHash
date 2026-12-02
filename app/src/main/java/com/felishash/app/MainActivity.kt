package com.felishash.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import com.felishash.app.engine.FelisHashViewModel
import com.felishash.app.ui.screens.AttackScreen
import com.felishash.app.ui.screens.BenchmarkScreen
import com.felishash.app.ui.screens.ConsoleScreen
import com.felishash.app.ui.screens.ResultsScreen
import com.felishash.app.ui.theme.FelisColors
import com.felishash.app.ui.theme.FelisHashTheme

class MainActivity : ComponentActivity() {
    private val vm: FelisHashViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            FelisHashTheme {
                FelisHashRoot(vm = vm, activity = this)
            }
        }
    }
}

private data class NavTab(
    val title: String,
    val icon: ImageVector
)

@Composable
private fun FelisHashRoot(
    vm: FelisHashViewModel,
    activity: ComponentActivity
) {
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val crackedThisRun by vm.crackedThisRun.collectAsState()
    val devices by vm.devices.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        NavTab("Forge", Icons.Rounded.Bolt),
        NavTab("Vault", Icons.Rounded.LockOpen),
        NavTab("GPU Lab", Icons.Rounded.Speed),
        NavTab("Console", Icons.Rounded.Terminal)
    )

    Scaffold(
        containerColor = FelisColors.Obsidian,
        bottomBar = {
            NavigationBar(
                containerColor = FelisColors.ObsidianElevated
            ) {
                tabs.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = {
                            if (idx == 1 && crackedThisRun.isNotEmpty()) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = FelisColors.CrackEmerald) {
                                            Text(crackedThisRun.size.toString(), color = FelisColors.Obsidian)
                                        }
                                    }
                                ) {
                                    Icon(tab.icon, contentDescription = tab.title)
                                }
                            } else if (idx == 2 && devices.isNotEmpty()) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = FelisColors.OpenClCyan) {
                                            Text(devices.size.toString(), color = FelisColors.Obsidian)
                                        }
                                    }
                                ) {
                                    Icon(tab.icon, contentDescription = tab.title)
                                }
                            } else {
                                Icon(tab.icon, contentDescription = tab.title)
                            }
                        },
                        label = { Text(tab.title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FelisColors.LynxGold,
                            selectedTextColor = FelisColors.LynxGold,
                            indicatorColor = FelisColors.LynxAmberContainer,
                            unselectedIconColor = FelisColors.TextMuted,
                            unselectedTextColor = FelisColors.TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> AttackScreen(vm = vm, onNavigateToResults = { selectedTab = 1 })
                1 -> ResultsScreen(vm = vm)
                2 -> BenchmarkScreen(vm = vm)
                else -> ConsoleScreen(vm = vm)
            }
        }
    }
}
