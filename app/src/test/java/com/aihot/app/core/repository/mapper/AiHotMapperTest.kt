package com.aihot.app.core.repository.mapper

import com.aihot.app.core.model.AiHotCategory
import com.aihot.app.core.model.EntryOrigin
import com.aihot.app.core.network.ItemMode
import com.aihot.app.core.network.ItemQuery
import com.aihot.app.core.network.dto.DailyReportSectionItemDto
import com.aihot.app.core.network.dto.ItemDto
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AiHotMapperTest {
    @Test
    fun categoryFromSlugOnlyMapsPublicCategories() {
        assertEquals(AiHotCategory.AI_MODELS, AiHotCategory.fromSlug("ai-models"))
        assertEquals(AiHotCategory.AI_PRODUCTS, AiHotCategory.fromSlug("ai-products"))
        assertEquals(AiHotCategory.INDUSTRY, AiHotCategory.fromSlug("industry"))
        assertEquals(AiHotCategory.PAPER, AiHotCategory.fromSlug("paper"))
        assertEquals(AiHotCategory.TIP, AiHotCategory.fromSlug("tip"))
        assertNull(AiHotCategory.fromSlug(null))
        assertNull(AiHotCategory.fromSlug("hidden"))
    }

    @Test
    fun itemEntryUsesRemoteIdAndParsesFields() {
        val entry = ItemDto(
            id = "abc123",
            title = "New model",
            url = "https://example.com/model",
            source = "Example",
            publishedAt = "2026-06-05T09:00:00Z",
            summary = "Summary",
            category = "ai-models",
        ).toFeedItemEntity(
            queryKey = "query-a",
            sortIndex = 0,
        ).toAiHotEntry()

        assertEquals("item:abc123", entry.entryKey)
        assertEquals("abc123", entry.itemId)
        assertEquals(EntryOrigin.ITEM, entry.origin)
        assertEquals(AiHotCategory.AI_MODELS, entry.category)
        assertEquals(Instant.parse("2026-06-05T09:00:00Z"), entry.publishedAt)
    }

    @Test
    fun dailyEntryKeyIsStableAndFallsBackToTitle() {
        val item = DailyReportSectionItemDto(
            title = "Daily title",
            sourceUrl = "https://example.com/daily",
            sourceName = "Example",
        )
        val first = item.toDailyEntryEntity(date = "2026-06-05", sectionIndex = 0, entryIndex = 0)
        val second = item.toDailyEntryEntity(date = "2026-06-05", sectionIndex = 0, entryIndex = 1)
        val withoutUrl = item.copy(sourceUrl = null)
            .toDailyEntryEntity(date = "2026-06-05", sectionIndex = 0, entryIndex = 0)

        assertEquals(first.entryKey, second.entryKey)
        assertEquals(EntryOrigin.DAILY, first.toAiHotEntry().origin)
        assertNotEquals(first.entryKey, withoutUrl.entryKey)
        assertEquals(withoutUrl.entryKey, withoutUrl.copy(entryIndex = 4).entryKey)
    }

    @Test
    fun queryKeyNormalizesEquivalentQueries() {
        val queryA = ItemQuery(
            mode = ItemMode.SELECTED,
            category = "ai-models",
            since = "2026-06-01T00:00:00Z",
            take = 20,
            q = " OpenAI ",
        )
        val queryB = queryA.copy(q = "OpenAI", cursor = "ignored-cursor")
        val queryC = queryA.copy(category = "paper")

        assertEquals(queryA.toQueryKey(), queryB.toQueryKey())
        assertNotEquals(queryA.toQueryKey(), queryC.toQueryKey())
    }

    @Test
    fun parseInstantOrNullKeepsDirtyDataLocalToOneItem() {
        assertEquals(
            Instant.parse("2026-06-05T09:00:00Z"),
            parseInstantOrNull("2026-06-05T09:00:00Z"),
        )
        assertNull(parseInstantOrNull(null))
        assertNull(parseInstantOrNull("not-a-date"))
    }
}
