package com.aihot.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aihot.app.core.designsystem.AiHotTheme
import com.aihot.app.navigation.AiHotNavHost
import com.aihot.app.navigation.BottomNavItem
import com.aihot.app.navigation.TopLevelRoutes
import com.aihot.app.navigation.navigateToTopLevelRoute
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AiHotTheme {
                AiHotMainScreen()
            }
        }
    }
}

@Composable
private fun AiHotMainScreen() {
    val navController = rememberNavController()
    val tabs = BottomNavItem.entries
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val selectedRoute = currentRoute?.takeIf { it in TopLevelRoutes }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                tabs.forEach { item ->
                    val label = stringResource(item.labelRes)
                    NavigationBarItem(
                        selected = selectedRoute == item.route.route,
                        onClick = { navController.navigateToTopLevelRoute(item) },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = label,
                            )
                        },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        AiHotNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
        )
    }
}
