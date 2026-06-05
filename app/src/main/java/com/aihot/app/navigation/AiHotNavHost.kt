package com.aihot.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.aihot.app.feature.daily.DailyScreen
import com.aihot.app.feature.daily.DailyViewModel
import com.aihot.app.feature.selected.SelectedScreen
import com.aihot.app.feature.selected.SelectedViewModel
import com.aihot.app.feature.placeholder.AboutPlaceholderScreen
import com.aihot.app.feature.placeholder.ArchivePlaceholderScreen
import com.aihot.app.feature.placeholder.DetailPlaceholderScreen
import com.aihot.app.feature.placeholder.FavoritesPlaceholderScreen
import com.aihot.app.feature.placeholder.FollowPlaceholderScreen
import com.aihot.app.feature.placeholder.MinePlaceholderScreen

/**
 * 应用主导航图。
 *
 * 四个 Tab 使用 Navigation Compose 的标准多返回栈写法：切换 Tab 时 pop 到图的
 * startDestination 并 `saveState`，再用 `restoreState` 回到该 Tab 之前保存的栈。
 * 这样从「日报」进入详情后切到「精选」，再切回「日报」仍会停留在详情占位页。
 */
@Composable
fun AiHotNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = DailyRoute.route,
        modifier = modifier,
    ) {
        composable(DailyRoute.route) {
            val viewModel: DailyViewModel = hiltViewModel()
            DailyScreen(
                viewModel = viewModel,
                onOpenDetail = { entryKey -> navController.navigate(DetailRoute.createRoute(entryKey)) },
                onOpenArchive = { navController.navigate(ArchiveRoute.route) },
            )
        }
        composable(SelectedRoute.route) {
            val viewModel: SelectedViewModel = hiltViewModel()
            SelectedScreen(
                viewModel = viewModel,
                onOpenDetail = { entryKey -> navController.navigate(DetailRoute.createRoute(entryKey)) },
            )
        }
        composable(FollowRoute.route) {
            FollowPlaceholderScreen()
        }
        composable(MineRoute.route) {
            MinePlaceholderScreen(
                onOpenFavorites = { navController.navigate(FavoritesRoute.route) },
                onOpenAbout = { navController.navigate(AboutRoute.route) },
                onOpenArchive = { navController.navigate(ArchiveRoute.route) },
            )
        }
        composable(
            route = DetailRoute.route,
            arguments = listOf(navArgument(DetailRoute.EntryKeyArg) { type = NavType.StringType }),
        ) { backStackEntry ->
            DetailPlaceholderScreen(
                entryKey = backStackEntry.arguments?.getString(DetailRoute.EntryKeyArg).orEmpty(),
                onNavigateBack = navController::navigateUp,
            )
        }
        composable(ArchiveRoute.route) {
            ArchivePlaceholderScreen(onNavigateBack = navController::navigateUp)
        }
        composable(FavoritesRoute.route) {
            FavoritesPlaceholderScreen(onNavigateBack = navController::navigateUp)
        }
        composable(AboutRoute.route) {
            AboutPlaceholderScreen(onNavigateBack = navController::navigateUp)
        }
    }
}

fun NavController.navigateToTopLevelRoute(item: BottomNavItem) {
    navigate(item.route.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
