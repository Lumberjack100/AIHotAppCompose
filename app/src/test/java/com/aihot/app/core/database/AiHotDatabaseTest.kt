package com.aihot.app.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aihot.app.core.database.entity.CacheMetaEntity
import com.aihot.app.core.database.entity.DailyEntryEntity
import com.aihot.app.core.database.entity.DailyEntity
import com.aihot.app.core.database.entity.DailySectionEntity
import com.aihot.app.core.database.entity.FavoriteEntity
import com.aihot.app.core.database.entity.FeedItemEntity
import com.aihot.app.core.model.EntryOrigin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiHotDatabaseTest {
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
    fun dailyDaoReplacesSameDateAndKeepsSectionOrder() = runTest {
        val dailyDao = database.dailyDao()
        dailyDao.replaceDaily(
            report = dailyReport("2026-06-05"),
            sections = listOf(
                DailySectionEntity("2026-06-05", sectionIndex = 1, label = "产品"),
                DailySectionEntity("2026-06-05", sectionIndex = 0, label = "模型"),
            ),
            entries = listOf(
                DailyEntryEntity(
                    date = "2026-06-05",
                    sectionIndex = 0,
                    entryIndex = 0,
                    entryKey = "daily:2026-06-05:a",
                    title = "A",
                    summary = null,
                    sourceUrl = "https://example.com/a",
                    sourceName = "Example",
                ),
            ),
        )

        dailyDao.replaceDaily(
            report = dailyReport("2026-06-05"),
            sections = listOf(DailySectionEntity("2026-06-05", sectionIndex = 0, label = "替换")),
            entries = emptyList(),
        )

        val cached = dailyDao.readDaily("2026-06-05")

        assertEquals("2026-06-05", cached?.report?.date)
        assertEquals(listOf("替换"), cached?.sections?.map { it.section.label })
        assertEquals(emptyList<DailyEntryEntity>(), cached?.sections?.flatMap { it.entries })
    }

    @Test
    fun feedItemsAreBucketedByQueryKeyAndSorted() = runTest {
        val feedDao = database.feedItemDao()
        feedDao.replacePage(
            queryKey = "query-a",
            items = listOf(
                feedItem("query-a", "2", sortIndex = 1),
                feedItem("query-a", "1", sortIndex = 0),
            ),
        )
        feedDao.replacePage(
            queryKey = "query-b",
            items = listOf(feedItem("query-b", "3", sortIndex = 0)),
        )

        val items = feedDao.readItems("query-a")

        assertEquals(listOf("1", "2"), items.map { it.itemId })
    }

    @Test
    fun cacheMetaCanBeUpsertedByQueryKey() = runTest {
        val cacheMetaDao = database.cacheMetaDao()

        cacheMetaDao.upsert(CacheMetaEntity("query-a", etag = "v1", nextCursor = "c1", updatedAt = 1))
        cacheMetaDao.upsert(CacheMetaEntity("query-a", etag = "v2", nextCursor = "c2", updatedAt = 2))

        val meta = cacheMetaDao.get("query-a")
        assertEquals("v2", meta?.etag)
        assertEquals("c2", meta?.nextCursor)
    }

    @Test
    fun favoritesAreDeduplicatedAndCanBeRemoved() = runTest {
        val favoriteDao = database.favoriteDao()
        val first = favorite("entry-a", title = "First")
        val second = first.copy(title = "Second", savedAt = 2)

        favoriteDao.upsert(first)
        favoriteDao.upsert(second)
        favoriteDao.deleteByEntryKey("entry-a")

        assertEquals(emptyList<FavoriteEntity>(), favoriteDao.observeFavorites().first())
        assertNull(favoriteDao.get("entry-a"))
    }

    @Test
    fun clearCachedDataKeepsFavorites() = runTest {
        database.dailyDao().replaceDaily(
            report = dailyReport("2026-06-05"),
            sections = listOf(DailySectionEntity("2026-06-05", sectionIndex = 0, label = "模型")),
            entries = emptyList(),
        )
        database.feedItemDao().replacePage(
            queryKey = "query-a",
            items = listOf(feedItem("query-a", "1", sortIndex = 0)),
        )
        database.cacheMetaDao().upsert(CacheMetaEntity("query-a", etag = "v1", nextCursor = null, updatedAt = 1))
        database.favoriteDao().upsert(favorite("entry-a"))

        database.clearCachedData()

        assertNull(database.dailyDao().readDaily("2026-06-05"))
        assertEquals(emptyList<FeedItemEntity>(), database.feedItemDao().readItems("query-a"))
        assertNull(database.cacheMetaDao().get("query-a"))
        assertEquals(1, database.favoriteDao().observeFavorites().first().size)
    }

    private fun dailyReport(date: String): DailyEntity =
        DailyEntity(
            date = date,
            generatedAt = "${date}T08:00:00Z",
            windowStart = null,
            windowEnd = null,
            leadTitle = null,
            leadParagraph = null,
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

    private fun favorite(entryKey: String, title: String = "Favorite"): FavoriteEntity =
        FavoriteEntity(
            entryKey = entryKey,
            itemId = null,
            url = "https://example.com/favorite",
            title = title,
            summary = null,
            sourceName = "Example",
            publishedAt = null,
            categorySlug = null,
            origin = EntryOrigin.DAILY.name,
            savedAt = 1,
        )
}
