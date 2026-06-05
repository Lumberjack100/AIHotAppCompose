package com.aihot.app.feature.selected

import com.aihot.app.core.model.AiHotCategory
import com.aihot.app.core.network.ItemMode
import com.aihot.app.core.network.ItemQuery

private const val MIN_SEARCH_LENGTH = 2

/**
 * 精选页筛选状态。
 *
 * `committedQuery` 表示用户已经提交的搜索词，和输入框里的草稿文本分开保存；这样输入过程
 * 不会逐字触发网络请求，只有提交后才重建 Paging 查询。
 *
 * @property category 浏览态选中的分类，`null` 表示全部。
 * @property isSearching 是否处于搜索模式。
 * @property committedQuery 已提交搜索词，少于 2 字符时不会发起服务端搜索。
 */
data class SelectedFilter(
    val category: AiHotCategory? = null,
    val isSearching: Boolean = false,
    val committedQuery: String = "",
)

/**
 * 根据筛选状态构造 `/items` 查询。
 *
 * 浏览态始终返回 `mode=selected` 的分类查询；搜索态只有提交词 trim 后不少于 2 个字符
 * 才带 `q` 建 Pager，避免把无效短词发给服务端。
 *
 * @param filter 当前精选筛选状态。
 * @return 可用于 Repository 的查询；搜索短词返回 `null`。
 */
fun buildQueryOrNull(filter: SelectedFilter): ItemQuery? {
    val committedQuery = filter.committedQuery.trim()
    return if (filter.isSearching) {
        if (committedQuery.length < MIN_SEARCH_LENGTH) {
            null
        } else {
            ItemQuery(mode = ItemMode.SELECTED, q = committedQuery)
        }
    } else {
        ItemQuery(
            mode = ItemMode.SELECTED,
            category = filter.category?.apiSlug,
        )
    }
}

internal fun SelectedFilter.hasCommittedSearch(): Boolean =
    isSearching && committedQuery.trim().length >= MIN_SEARCH_LENGTH
