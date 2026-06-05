package com.aihot.app.feature.daily

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.aihot.app.core.designsystem.AiHotTheme
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.model.EntryOrigin
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DailyScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingShowsSkeleton() {
        setDailyContent(DailyUiState.Loading)

        composeRule.onNodeWithTag("daily-skeleton").assertIsDisplayed()
    }

    @Test
    fun contentRendersSections() {
        setDailyContent(contentState())

        composeRule.onAllNodesWithText("模型").assertCountEquals(2)
        composeRule.onNodeWithText("模型日报").assertIsDisplayed()
    }

    @Test
    fun fallbackRendersBanner() {
        setDailyContent(
            DailyUiState.Fallback(
                report = report(),
                fallbackDate = "2026-06-04",
            ),
        )

        composeRule.onNodeWithText("今日日报尚未生成，当前展示的是昨日日报（2026-06-04）")
            .assertIsDisplayed()
    }

    @Test
    fun emptyButtonTriggersRefresh() {
        var refreshCount = 0
        setDailyContent(
            state = DailyUiState.Empty(title = "暂无日报", message = "稍后刷新看看。"),
            onRefresh = { refreshCount += 1 },
        )
        composeRule.onNodeWithText("刷新").performClick()
        assertEquals(1, refreshCount)
    }

    @Test
    fun errorButtonTriggersRetry() {
        var retryCount = 0
        setDailyContent(
            state = DailyUiState.Error(title = "加载失败", message = "请重试。"),
            onRetry = { retryCount += 1 },
        )
        composeRule.onNodeWithText("重试").performClick()
        assertEquals(1, retryCount)
    }

    @Test
    fun clickingEntrySendsEntryKey() {
        var openedEntryKey = ""
        setDailyContent(
            state = contentState(),
            onOpenDetail = { openedEntryKey = it },
        )

        composeRule.onNodeWithText("模型日报").performClick()

        assertEquals("daily:2026-06-05:model", openedEntryKey)
    }

    @Test
    fun pullingContentTriggersRefresh() {
        var refreshCount = 0
        setDailyContent(
            state = contentState(),
            onRefresh = { refreshCount += 1 },
        )

        composeRule.onNodeWithTag("daily-list").performTouchInput {
            swipeDown()
        }
        composeRule.waitUntil(timeoutMillis = 3_000) { refreshCount > 0 }

        assertEquals(1, refreshCount)
    }

    private fun setDailyContent(
        state: DailyUiState,
        onRefresh: () -> Unit = {},
        onRetry: () -> Unit = {},
        onOpenDetail: (String) -> Unit = {},
        onOpenArchive: () -> Unit = {},
    ) {
        composeRule.setContent {
            AiHotTheme(darkTheme = false) {
                DailyScreen(
                    uiState = state,
                    onRefresh = onRefresh,
                    onRetry = onRetry,
                    onOpenDetail = onOpenDetail,
                    onOpenArchive = onOpenArchive,
                )
            }
        }
    }

    private fun contentState(): DailyUiState.Content =
        DailyUiState.Content(report = report())

    private fun report(): DailyUiReport =
        DailyUiReport(
            date = "2026-06-05",
            sections = listOf(
                DailyUiSection(
                    label = "模型",
                    entries = listOf(
                        AiHotEntry(
                            entryKey = "daily:2026-06-05:model",
                            itemId = null,
                            url = "https://example.com/model",
                            title = "模型日报",
                            summary = "摘要",
                            sourceName = "Example",
                            publishedAt = null,
                            category = null,
                            origin = EntryOrigin.DAILY,
                        ),
                    ),
                ),
            ),
        )
}
