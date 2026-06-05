package com.aihot.app.feature.daily

import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.model.EntryOrigin
import com.aihot.app.core.repository.DailySection
import org.junit.Assert.assertEquals
import org.junit.Test

class DailySectionOrderingTest {
    @Test
    fun ordersKnownSectionsAndSkipsMissingSections() {
        val sections = listOf(
            section("论文研究", "paper"),
            section("模型", "model"),
            section("产品", "product"),
        )

        val ordered = sections.toOrderedDailyUiSections()

        assertEquals(listOf("模型", "产品", "论文研究"), ordered.map { it.label })
        assertEquals(listOf("model", "product", "paper"), ordered.map { it.entries.single().title })
    }

    @Test
    fun appendsUnknownSectionsAfterKnownSections() {
        val sections = listOf(
            section("新栏目", "unknown"),
            section("行业动态", "industry"),
            section("tip", "tip"),
        )

        val ordered = sections.toOrderedDailyUiSections()

        assertEquals(listOf("行业动态", "技巧与观点", "新栏目"), ordered.map { it.label })
        assertEquals(listOf("industry", "tip", "unknown"), ordered.map { it.entries.single().title })
    }

    @Test
    fun doesNotRenderEmptySections() {
        val sections = listOf(
            DailySection(label = "模型", entries = emptyList()),
            section("产品", "product"),
        )

        val ordered = sections.toOrderedDailyUiSections()

        assertEquals(listOf("产品"), ordered.map { it.label })
    }

    private fun section(label: String, title: String): DailySection =
        DailySection(
            label = label,
            entries = listOf(
                AiHotEntry(
                    entryKey = "daily:2026-06-05:$title",
                    itemId = null,
                    url = "https://example.com/$title",
                    title = title,
                    summary = null,
                    sourceName = "Example",
                    publishedAt = null,
                    category = null,
                    origin = EntryOrigin.DAILY,
                ),
            ),
        )
}
