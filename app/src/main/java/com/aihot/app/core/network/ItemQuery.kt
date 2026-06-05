package com.aihot.app.core.network

/**
 * `/api/public/items` 支持的查询维度。
 *
 * `cursor` 是上一页响应给出的 opaque token，必须原样回传，不得解析或自增。
 * `category` 用公开 API 的英文 slug（如 `ai-models`）；领域分类枚举留待 P0-4 的
 * model/mapper 里程碑，避免传输层提前耦合业务模型。
 *
 * @param mode 精选流（[ItemMode.SELECTED]）或全量池（[ItemMode.ALL]），默认精选。
 * @param category 分类 slug，`null` 表示不按分类筛选。
 * @param since 起始时间过滤，仅覆盖最近 7 天；更早历史走 `/dailies`。
 * @param take 单页条数。
 * @param cursor 翻页游标，首页为 `null`。
 * @param q 搜索关键词，至少 2 个字符服务端才会发起搜索。
 */
data class ItemQuery(
    val mode: ItemMode = ItemMode.SELECTED,
    val category: String? = null,
    val since: String? = null,
    val take: Int = 50,
    val cursor: String? = null,
    val q: String? = null,
)

/**
 * `/items` 的浏览模式。
 *
 * @property apiValue 透传给服务端 `mode` 参数的字符串值。
 */
enum class ItemMode(val apiValue: String) {
    /** 精选流：服务端按事件聚类去重后的主菜单，对应不传 `mode` 时的默认行为。 */
    SELECTED("selected"),

    /** 全量池：用户明确要「全部/完整」时使用。 */
    ALL("all"),
}
