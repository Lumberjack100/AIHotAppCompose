package com.aihot.app.core.model

/**
 * 条目进入本地领域层的来源。
 *
 * `/items` 有远端 id，日报分节条目没有远端 id；用来源区分两种 shape，能让
 * `entryKey` 派生、详情展示和收藏逻辑在同一个 `AiHotEntry` 上保持一致。
 */
enum class EntryOrigin {
    /** 来自 `/api/public/daily` 或 `/api/public/daily/{date}` 的日报分节条目。 */
    DAILY,

    /** 来自 `/api/public/items` 的精选或全量条目。 */
    ITEM,
}
