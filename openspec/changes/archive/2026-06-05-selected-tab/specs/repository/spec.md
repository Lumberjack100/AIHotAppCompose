## ADDED Requirements

### Requirement: SelectedRepository 精选分页编排

`SelectedRepository` SHALL 暴露分页读入口，对外产出 `Flow<PagingData<AiHotEntry>>`，用 **Room-backed `Pager` + `RemoteMediator`** 在既有 `loadPage()` 之上编排多页加载，而不是让 UI 自行拼接翻页。编排 SHALL 满足：

- 首屏 `REFRESH` 用 `cursor=null` 调 `loadPage`，`APPEND` 用上一页返回的 `nextCursor` 调 `loadPage`；翻页 SHALL **串行**，不并发请求多页。
- 当某页 `nextCursor` 为 `null`（即 `hasNext=false`）时 SHALL 标记 `endOfPaginationReached`，停止后续翻页。
- 列表数据 SHALL 由 Room（`FeedItemDao`）支撑，以便离线回显并复用 `loadPage` 的 ETag/304 缓存与「同一 `queryKey` 一个缓存桶、`cursor` 不进入 `queryKey`」既定语义。
- 不同 `queryKey`（分类 / 搜索词 / `since` 等维度不同）SHALL 各自独立分页，互不串桶。

#### Scenario: 首屏从 cursor=null 加载并落地缓存

- **WHEN** 以某查询发起首屏分页加载
- **THEN** 用 `cursor=null` 调 `loadPage`，结果落地该 `queryKey` 的 Room 缓存并对外发出首屏 `PagingData`

#### Scenario: 翻页用 nextCursor 串行加载

- **WHEN** 首屏返回了非空 `nextCursor` 且列表滚动触发 `APPEND`
- **THEN** 用上一页的 `nextCursor` 串行调 `loadPage` 追加下一页，不并发请求

#### Scenario: nextCursor 为空时停止翻页

- **WHEN** 某页 `loadPage` 返回的 `nextCursor` 为 `null`
- **THEN** 标记 `endOfPaginationReached`，不再触发后续 `APPEND` 请求

#### Scenario: 不同 queryKey 各自独立分页

- **WHEN** 切换分类或搜索词导致 `queryKey` 变化
- **THEN** 以新 `queryKey` 重建分页流并从首屏加载，旧 `queryKey` 的缓存桶不被污染
