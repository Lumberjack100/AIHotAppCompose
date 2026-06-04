package com.aihot.app.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.aihot.app.R

enum class BottomNavItem(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val route: AiHotRoute,
) {
    Daily(R.string.tab_daily, Icons.Filled.DateRange, DailyRoute),
    Selected(R.string.tab_selected, Icons.Filled.Star, SelectedRoute),
    Follow(R.string.tab_follow, Icons.Filled.Favorite, FollowRoute),
    Mine(R.string.tab_mine, Icons.Filled.Person, MineRoute),
}
