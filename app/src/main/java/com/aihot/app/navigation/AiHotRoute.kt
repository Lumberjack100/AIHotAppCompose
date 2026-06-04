package com.aihot.app.navigation

import android.net.Uri

/**
 * AI HOT 的路由契约。
 *
 * P0-2 先固定 8 个目的地名称，后续真实页面接入时沿用这些 route，避免每个
 * feature 自行拼字符串。`DetailRoute` 预留 `entryKey` 参数位，是为了和后续
 * 日报条目的本地稳定 key 对齐；即便当前详情页只是占位，也不用再改路由签名。
 */
sealed interface AiHotRoute {
    val route: String
}

data object DailyRoute : AiHotRoute {
    override val route: String = "daily"
}

data object SelectedRoute : AiHotRoute {
    override val route: String = "selected"
}

data object FollowRoute : AiHotRoute {
    override val route: String = "follow"
}

data object MineRoute : AiHotRoute {
    override val route: String = "mine"
}

data object DetailRoute : AiHotRoute {
    const val EntryKeyArg = "entryKey"
    override val route: String = "detail/{$EntryKeyArg}"

    fun createRoute(entryKey: String): String = "detail/${Uri.encode(entryKey)}"
}

data object ArchiveRoute : AiHotRoute {
    override val route: String = "archive"
}

data object FavoritesRoute : AiHotRoute {
    override val route: String = "favorites"
}

data object AboutRoute : AiHotRoute {
    override val route: String = "about"
}

internal val TopLevelRoutes = BottomNavItem.entries.map { it.route.route }.toSet()
