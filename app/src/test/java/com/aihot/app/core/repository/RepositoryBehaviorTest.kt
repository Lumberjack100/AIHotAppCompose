package com.aihot.app.core.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.aihot.app.core.database.dao.CacheMetaDao
import com.aihot.app.core.database.dao.DailyDao
import com.aihot.app.core.database.dao.FavoriteDao
import com.aihot.app.core.database.dao.FeedItemDao
import com.aihot.app.core.database.entity.CacheMetaEntity
import com.aihot.app.core.database.entity.DailyEntryEntity
import com.aihot.app.core.database.entity.DailyEntity
import com.aihot.app.core.database.entity.DailySectionEntity
import com.aihot.app.core.database.entity.FavoriteEntity
import com.aihot.app.core.database.entity.FeedItemEntity
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.model.EntryOrigin
import com.aihot.app.core.network.AiHotApi
import com.aihot.app.core.network.AiHotApiException
import com.aihot.app.core.network.ItemListResponse
import com.aihot.app.core.network.ItemQuery
import com.aihot.app.core.network.dto.DailyEntriesDto
import com.aihot.app.core.network.dto.DailyReportDto
import com.aihot.app.core.network.dto.DailyReportSectionDto
import com.aihot.app.core.network.dto.DailyReportSectionItemDto
import com.aihot.app.core.network.dto.ItemDto
import com.aihot.app.core.network.dto.ItemListDto
import com.aihot.app.core.repository.impl.DailyRepositoryImpl
import com.aihot.app.core.repository.impl.FavoriteRepositoryImpl
import com.aihot.app.core.repository.impl.SelectedRepositoryImpl
import com.aihot.app.core.repository.mapper.toQueryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryBehaviorTest {
    @Test
    fun dailyRepositoryFallsBackToYesterdayCacheWhenLatestIsNotFound() = runTest {
        val api = FakeAiHotApi().apply {
            latestDaily = { throw AiHotApiException.NotFound() }
        }
        val dailyDao = FakeDailyDao().apply {
            replaceDaily(
                report = DailyEntity(
                    date = "2026-06-04",
                    generatedAt = "2026-06-04T08:00:00Z",
                    windowStart = null,
                    windowEnd = null,
                    leadTitle = null,
                    leadParagraph = null,
                ),
                sections = listOf(DailySectionEntity("2026-06-04", sectionIndex = 0, label = "模型")),
                entries = listOf(
                    DailyEntryEntity(
                        date = "2026-06-04",
                        sectionIndex = 0,
                        entryIndex = 0,
                        entryKey = "daily:2026-06-04:a",
                        title = "Yesterday",
                        summary = null,
                        sourceUrl = "https://example.com/yesterday",
                        sourceName = "Example",
                    ),
                ),
            )
        }
        val repository = DailyRepositoryImpl(
            api = api,
            dailyDao = dailyDao,
            cacheCleaner = FakeCacheCleaner(),
            ioDispatcher = Dispatchers.Unconfined,
        )

        val result = repository.getDaily(today = LocalDate(2026, 6, 5))

        assertTrue(result is DailyResult.Success)
        result as DailyResult.Success
        assertEquals("2026-06-04", result.date)
        assertEquals(true, result.fallbackToYesterday)
        assertEquals("模型", result.sections.single().label)
        assertEquals("Yesterday", result.entries.single().title)
    }

    @Test
    fun dailyRepositoryReadsCachedTodayBeforeYesterday() = runTest {
        val dailyDao = FakeDailyDao().apply {
            replaceDaily(
                report = DailyEntity(
                    date = "2026-06-05",
                    generatedAt = "2026-06-05T08:00:00Z",
                    windowStart = null,
                    windowEnd = null,
                    leadTitle = null,
                    leadParagraph = null,
                ),
                sections = listOf(DailySectionEntity("2026-06-05", sectionIndex = 0, label = "产品")),
                entries = listOf(
                    DailyEntryEntity(
                        date = "2026-06-05",
                        sectionIndex = 0,
                        entryIndex = 0,
                        entryKey = "daily:2026-06-05:a",
                        title = "Today",
                        summary = null,
                        sourceUrl = "https://example.com/today",
                        sourceName = "Example",
                    ),
                ),
            )
        }
        val repository = DailyRepositoryImpl(
            api = FakeAiHotApi(),
            dailyDao = dailyDao,
            cacheCleaner = FakeCacheCleaner(),
            ioDispatcher = Dispatchers.Unconfined,
        )

        val cached = repository.getCachedDaily(today = LocalDate(2026, 6, 5))

        requireNotNull(cached)
        assertEquals("2026-06-05", cached.date)
        assertEquals(false, cached.fallbackToYesterday)
        assertEquals("产品", cached.sections.single().label)
    }

    @Test
    fun dailyRepositoryRequestsYesterdayWhenFallbackCacheMisses() = runTest {
        var requestedDate: LocalDate? = null
        val api = FakeAiHotApi().apply {
            latestDaily = { throw AiHotApiException.NotFound() }
            datedDaily = { date ->
                requestedDate = date
                makeDailyDto(date.toString())
            }
        }
        val repository = DailyRepositoryImpl(
            api = api,
            dailyDao = FakeDailyDao(),
            cacheCleaner = FakeCacheCleaner(),
            ioDispatcher = Dispatchers.Unconfined,
        )

        val result = repository.getDaily(today = LocalDate(2026, 6, 5))

        assertEquals(LocalDate(2026, 6, 4), requestedDate)
        assertTrue(result is DailyResult.Success)
        result as DailyResult.Success
        assertEquals("2026-06-04", result.date)
        assertEquals(true, result.fallbackToYesterday)
    }

    @Test
    fun selectedRepositoryReusesCacheWhenItemsAreNotModified() = runTest {
        val query = ItemQuery(take = 20)
        val queryKey = query.toQueryKey()
        val feedDao = FakeFeedItemDao().apply {
            replacePage(queryKey, listOf(feedItem(queryKey, "old", sortIndex = 0)))
        }
        val cacheMetaDao = FakeCacheMetaDao().apply {
            upsert(CacheMetaEntity(queryKey, etag = "v1", nextCursor = "cursor-old", updatedAt = 1))
        }
        val api = FakeAiHotApi().apply {
            items = { _, etag ->
                assertEquals("v1", etag)
                ItemListResponse.NotModified
            }
        }
        val repository = SelectedRepositoryImpl(
            api = api,
            feedItemDao = feedDao,
            cacheMetaDao = cacheMetaDao,
            cacheCleaner = FakeCacheCleaner(),
            ioDispatcher = Dispatchers.Unconfined,
            nowMillis = { 2 },
        )

        val page = repository.loadPage(query)

        assertEquals(true, page.fromCache)
        assertEquals("old", page.entries.single().itemId)
        assertEquals("cursor-old", page.nextCursor)
    }

    @Test
    fun selectedRepositoryUpdatesCacheAndMetaWhenItemsReturnSuccess() = runTest {
        val query = ItemQuery(take = 20)
        val queryKey = query.toQueryKey()
        val feedDao = FakeFeedItemDao()
        val cacheMetaDao = FakeCacheMetaDao()
        val api = FakeAiHotApi().apply {
            items = { _, _ ->
                ItemListResponse.Success(
                    body = ItemListDto(
                        count = 1,
                        hasNext = true,
                        nextCursor = "cursor-new",
                        items = listOf(itemDto("new")),
                    ),
                    etag = "v2",
                )
            }
        }
        val repository = SelectedRepositoryImpl(
            api = api,
            feedItemDao = feedDao,
            cacheMetaDao = cacheMetaDao,
            cacheCleaner = FakeCacheCleaner(),
            ioDispatcher = Dispatchers.Unconfined,
            nowMillis = { 3 },
        )

        val page = repository.loadPage(query)

        assertEquals(false, page.fromCache)
        assertEquals("new", page.entries.single().itemId)
        assertEquals("v2", cacheMetaDao.get(queryKey)?.etag)
        assertEquals("cursor-new", cacheMetaDao.get(queryKey)?.nextCursor)
    }

    @Test
    fun favoriteRepositoryDeduplicatesAndRemovesFavorites() = runTest {
        val favoriteDao = FakeFavoriteDao()
        val repository = FavoriteRepositoryImpl(
            favoriteDao = favoriteDao,
            ioDispatcher = Dispatchers.Unconfined,
            nowMillis = { 10 },
        )
        val entry = AiHotEntry(
            entryKey = "entry-a",
            itemId = null,
            url = "https://example.com/a",
            title = "A",
            summary = null,
            sourceName = "Example",
            publishedAt = Instant.parse("2026-06-05T09:00:00Z"),
            category = null,
            origin = EntryOrigin.DAILY,
        )

        repository.addFavorite(entry)
        repository.addFavorite(entry.copy(title = "A updated"))
        repository.removeFavorite(entry.entryKey)

        assertEquals(emptyList<AiHotEntry>(), repository.favorites.first())
        assertEquals(false, repository.isFavorite(entry.entryKey))
    }

    private class FakeAiHotApi : AiHotApi {
        var latestDaily: suspend () -> DailyReportDto = { makeDailyDto("2026-06-05") }
        var datedDaily: suspend (LocalDate) -> DailyReportDto = { date -> makeDailyDto(date.toString()) }
        var items: suspend (ItemQuery, String?) -> ItemListResponse = { _, _ ->
            ItemListResponse.Success(ItemListDto(count = 0, hasNext = false), etag = null)
        }

        override suspend fun getLatestDaily(): DailyReportDto = latestDaily()
        override suspend fun getDaily(date: LocalDate): DailyReportDto = datedDaily(date)
        override suspend fun getDailies(take: Int): DailyEntriesDto = DailyEntriesDto(count = 0)
        override suspend fun getItems(query: ItemQuery, etag: String?): ItemListResponse = items(query, etag)
    }

    private class FakeDailyDao : DailyDao() {
        private val reports = mutableMapOf<String, DailyEntity>()
        private val sections = mutableListOf<DailySectionEntity>()
        private val entries = mutableListOf<DailyEntryEntity>()

        protected override suspend fun insertReport(report: DailyEntity) {
            reports[report.date] = report
        }

        protected override suspend fun insertSections(sections: List<DailySectionEntity>) {
            this.sections += sections
        }

        protected override suspend fun insertEntries(entries: List<DailyEntryEntity>) {
            this.entries += entries
        }

        protected override suspend fun getReport(date: String): DailyEntity? = reports[date]

        protected override suspend fun getSections(date: String): List<DailySectionEntity> =
            sections.filter { it.date == date }.sortedBy { it.sectionIndex }

        protected override suspend fun getEntries(date: String, sectionIndex: Int): List<DailyEntryEntity> =
            entries.filter { it.date == date && it.sectionIndex == sectionIndex }.sortedBy { it.entryIndex }

        protected override suspend fun deleteEntries(date: String) {
            entries.removeAll { it.date == date }
        }

        protected override suspend fun deleteSections(date: String) {
            sections.removeAll { it.date == date }
        }

        protected override suspend fun deleteReport(date: String) {
            reports.remove(date)
        }

        protected override suspend fun deleteAllEntries() {
            entries.clear()
        }

        protected override suspend fun deleteAllSections() {
            sections.clear()
        }

        protected override suspend fun deleteAllReports() {
            reports.clear()
        }
    }

    private class FakeFeedItemDao : FeedItemDao() {
        private val items = mutableListOf<FeedItemEntity>()

        override suspend fun appendPage(items: List<FeedItemEntity>) {
            this.items.removeAll { existing ->
                items.any { it.queryKey == existing.queryKey && it.itemId == existing.itemId }
            }
            this.items += items
        }

        override suspend fun readItems(queryKey: String): List<FeedItemEntity> =
            items.filter { it.queryKey == queryKey }.sortedBy { it.sortIndex }

        override fun pagingSource(queryKey: String): PagingSource<Int, FeedItemEntity> =
            object : PagingSource<Int, FeedItemEntity>() {
                override fun getRefreshKey(state: PagingState<Int, FeedItemEntity>): Int? = null

                override suspend fun load(
                    params: PagingSource.LoadParams<Int>,
                ): PagingSource.LoadResult<Int, FeedItemEntity> =
                    PagingSource.LoadResult.Page(
                        data = items.filter { it.queryKey == queryKey }.sortedBy { it.sortIndex },
                        prevKey = null,
                        nextKey = null,
                    )
            }

        override suspend fun deleteAll() {
            items.clear()
        }

        protected override suspend fun insertAll(items: List<FeedItemEntity>) {
            appendPage(items)
        }

        protected override suspend fun deleteByQueryKey(queryKey: String) {
            items.removeAll { it.queryKey == queryKey }
        }
    }

    private class FakeFavoriteDao : FavoriteDao {
        private val favoritesFlow = MutableStateFlow(emptyList<FavoriteEntity>())

        override suspend fun upsert(favorite: FavoriteEntity) {
            favoritesFlow.value = favoritesFlow.value
                .filterNot { it.entryKey == favorite.entryKey }
                .plus(favorite)
                .sortedByDescending { it.savedAt }
        }

        override fun observeFavorites(): Flow<List<FavoriteEntity>> = favoritesFlow

        override suspend fun get(entryKey: String): FavoriteEntity? =
            favoritesFlow.value.firstOrNull { it.entryKey == entryKey }

        override suspend fun deleteByEntryKey(entryKey: String) {
            favoritesFlow.value = favoritesFlow.value.filterNot { it.entryKey == entryKey }
        }
    }

    private class FakeCacheMetaDao : CacheMetaDao {
        private val values = mutableMapOf<String, CacheMetaEntity>()

        override suspend fun upsert(meta: CacheMetaEntity) {
            values[meta.queryKey] = meta
        }

        override suspend fun get(queryKey: String): CacheMetaEntity? = values[queryKey]

        override suspend fun deleteAll() {
            values.clear()
        }
    }

    private class FakeCacheCleaner : LocalCacheCleaner {
        var clearCount = 0

        override suspend fun clearCachedData() {
            clearCount += 1
        }
    }

    private fun dailyDto(date: String): DailyReportDto =
        DailyReportDto(
            date = date,
            generatedAt = "${date}T08:00:00Z",
            sections = listOf(
                DailyReportSectionDto(
                    label = "模型",
                    items = listOf(
                        DailyReportSectionItemDto(
                            title = "Daily",
                            sourceUrl = "https://example.com/daily",
                        ),
                    ),
                ),
            ),
        )

    private fun itemDto(id: String): ItemDto =
        ItemDto(
            id = id,
            title = "Title $id",
            url = "https://example.com/$id",
            source = "Example",
            category = "ai-models",
        )

    private fun feedItem(queryKey: String, id: String, sortIndex: Int): FeedItemEntity =
        FeedItemEntity(
            queryKey = queryKey,
            itemId = id,
            entryKey = "item:$id",
            sortIndex = sortIndex,
            title = "Title $id",
            url = "https://example.com/$id",
            sourceName = "Example",
            publishedAt = null,
            summary = null,
            categorySlug = "ai-models",
        )
}

private fun makeDailyDto(date: String): DailyReportDto =
    DailyReportDto(
        date = date,
        generatedAt = "${date}T08:00:00Z",
        sections = listOf(
            DailyReportSectionDto(
                label = "模型",
                items = listOf(
                    DailyReportSectionItemDto(
                        title = "Daily",
                        sourceUrl = "https://example.com/daily",
                    ),
                ),
            ),
        ),
    )
