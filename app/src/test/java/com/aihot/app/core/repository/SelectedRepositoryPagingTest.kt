package com.aihot.app.core.repository

import androidx.paging.testing.asSnapshot
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aihot.app.core.database.AiHotDatabase
import com.aihot.app.core.network.AiHotApi
import com.aihot.app.core.network.ItemListResponse
import com.aihot.app.core.network.ItemQuery
import com.aihot.app.core.network.dto.DailyEntriesDto
import com.aihot.app.core.network.dto.DailyReportDto
import com.aihot.app.core.network.dto.ItemDto
import com.aihot.app.core.network.dto.ItemListDto
import com.aihot.app.core.repository.impl.SelectedRepositoryImpl
import com.aihot.app.core.repository.mapper.toQueryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SelectedRepositoryPagingTest {
    private lateinit var database: AiHotDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AiHotDatabase::class.java,
        ).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun pagedEntriesRefreshesWithNullCursorAndAppendsWithNextCursor() = runTest {
        val api = FakePagingApi(
            pages = mapOf(
                null to Page(items = listOf(itemDto("first")), nextCursor = "cursor-2"),
                "cursor-2" to Page(items = listOf(itemDto("second")), nextCursor = null),
            ),
        )
        val repository = repository(api)
        val query = ItemQuery(take = 1)

        val entries = repository.pagedEntries(query).asSnapshot {
            scrollTo(index = 1)
        }

        assertEquals(listOf(null, "cursor-2"), api.requestedCursors)
        assertEquals(listOf("first", "second"), entries.map { it.itemId })
        assertEquals(null, database.cacheMetaDao().get(query.toQueryKey())?.nextCursor)
    }

    @Test
    fun pagedEntriesStopsAppendingWhenNextCursorIsNull() = runTest {
        val api = FakePagingApi(
            pages = mapOf(null to Page(items = listOf(itemDto("only")), nextCursor = null)),
        )
        val repository = repository(api)

        val entries = repository.pagedEntries(ItemQuery(take = 1)).asSnapshot {
            scrollTo(index = 0)
        }

        assertEquals(listOf(null), api.requestedCursors)
        assertEquals(listOf("only"), entries.map { it.itemId })
    }

    @Test
    fun pagedEntriesKeepsDifferentQueryKeysIndependent() = runTest {
        val api = FakePagingApi(
            pageForQuery = { query ->
                Page(
                    items = listOf(itemDto(query.category ?: "all")),
                    nextCursor = null,
                )
            },
        )
        val repository = repository(api)
        val allQuery = ItemQuery(take = 1)
        val modelQuery = ItemQuery(take = 1, category = "ai-models")

        repository.pagedEntries(allQuery).asSnapshot()
        repository.pagedEntries(modelQuery).asSnapshot()

        assertEquals(listOf("all"), database.feedItemDao().readItems(allQuery.toQueryKey()).map { it.itemId })
        assertEquals(
            listOf("ai-models"),
            database.feedItemDao().readItems(modelQuery.toQueryKey()).map { it.itemId },
        )
    }

    private fun repository(api: FakePagingApi): SelectedRepositoryImpl =
        SelectedRepositoryImpl(
            api = api,
            feedItemDao = database.feedItemDao(),
            cacheMetaDao = database.cacheMetaDao(),
            cacheCleaner = object : LocalCacheCleaner {
                override suspend fun clearCachedData() {
                    database.clearCachedData()
                }
            },
            ioDispatcher = Dispatchers.Unconfined,
            nowMillis = { 1L },
        )

    private class FakePagingApi(
        private val pages: Map<String?, Page> = emptyMap(),
        private val pageForQuery: (ItemQuery) -> Page = { query ->
            pages.getValue(query.cursor)
        },
    ) : AiHotApi {
        val requestedCursors = mutableListOf<String?>()

        override suspend fun getLatestDaily(): DailyReportDto = error("not used")

        override suspend fun getDaily(date: LocalDate): DailyReportDto = error("not used")

        override suspend fun getDailies(take: Int): DailyEntriesDto = error("not used")

        override suspend fun getItems(query: ItemQuery, etag: String?): ItemListResponse {
            requestedCursors += query.cursor
            val page = pageForQuery(query)
            return ItemListResponse.Success(
                body = ItemListDto(
                    count = page.items.size,
                    hasNext = page.nextCursor != null,
                    nextCursor = page.nextCursor,
                    items = page.items,
                ),
                etag = "etag-${query.cursor ?: "first"}",
            )
        }
    }

    private data class Page(
        val items: List<ItemDto>,
        val nextCursor: String?,
    )

    private fun itemDto(id: String): ItemDto =
        ItemDto(
            id = id,
            title = "Title $id",
            url = "https://example.com/$id",
            source = "Example",
            category = "ai-models",
        )
}
