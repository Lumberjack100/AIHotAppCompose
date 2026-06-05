package com.aihot.app.feature.daily

import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.model.EntryOrigin
import com.aihot.app.core.repository.DailyRepository
import com.aihot.app.core.repository.DailyResult
import com.aihot.app.core.repository.DailySection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DailyViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun emitsCachedContentBeforeRefreshFinishes() = runTest(dispatcher) {
        val refreshResult = CompletableDeferred<DailyResult>()
        val repository = FakeDailyRepository(
            cached = success(date = "2026-06-04", title = "缓存日报"),
            daily = { refreshResult.await() },
        )

        val viewModel = DailyViewModel(repository)
        runCurrent()

        val cachedState = viewModel.uiState.value
        assertTrue(cachedState is DailyUiState.Content)
        cachedState as DailyUiState.Content
        assertEquals("缓存日报", cachedState.report.sections.single().entries.single().title)
        assertEquals(true, cachedState.isRefreshing)

        refreshResult.complete(success(date = "2026-06-05", title = "最新日报"))
        advanceUntilIdle()

        val refreshedState = viewModel.uiState.value as DailyUiState.Content
        assertEquals("最新日报", refreshedState.report.sections.single().entries.single().title)
        assertEquals(false, refreshedState.isRefreshing)
    }

    @Test
    fun mapsRepositorySuccessFallbackEmptyAndError() = runTest(dispatcher) {
        val contentViewModel = DailyViewModel(
            FakeDailyRepository(daily = { success(fallback = false) }),
        )
        advanceUntilIdle()
        assertTrue(contentViewModel.uiState.value is DailyUiState.Content)

        val fallbackViewModel = DailyViewModel(
            FakeDailyRepository(daily = { success(fallback = true) }),
        )
        advanceUntilIdle()
        assertTrue(fallbackViewModel.uiState.value is DailyUiState.Fallback)

        val emptyViewModel = DailyViewModel(
            FakeDailyRepository(
                daily = {
                    DailyResult.Success(
                        date = "2026-06-05",
                        entries = emptyList(),
                        fallbackToYesterday = false,
                        sections = emptyList(),
                    )
                },
            ),
        )
        advanceUntilIdle()
        assertTrue(emptyViewModel.uiState.value is DailyUiState.Empty)

        val errorViewModel = DailyViewModel(
            FakeDailyRepository(daily = { DailyResult.Unavailable(RuntimeException("boom")) }),
        )
        advanceUntilIdle()
        assertTrue(errorViewModel.uiState.value is DailyUiState.Error)
    }

    @Test
    fun keepsContentAndShowsMessageWhenRefreshFails() = runTest(dispatcher) {
        val repository = FakeDailyRepository(
            daily = { success(title = "首次日报") },
        )
        val viewModel = DailyViewModel(repository)
        advanceUntilIdle()

        repository.daily = { DailyResult.Unavailable(RuntimeException("offline")) }
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is DailyUiState.Content)
        state as DailyUiState.Content
        assertEquals("首次日报", state.report.sections.single().entries.single().title)
        assertEquals(false, state.isRefreshing)
        assertNotNull(state.refreshMessage)
    }

    private class FakeDailyRepository(
        private val cached: DailyResult.Success? = null,
        var daily: suspend () -> DailyResult = { success() },
    ) : DailyRepository {
        override suspend fun getCachedDaily(today: LocalDate): DailyResult.Success? = cached
        override suspend fun getDaily(today: LocalDate): DailyResult = daily()
        override suspend fun clearCache() = Unit
    }

    private companion object {
        fun success(
            date: String = "2026-06-05",
            title: String = "日报条目",
            fallback: Boolean = false,
        ): DailyResult.Success {
            val entry = AiHotEntry(
                entryKey = "daily:$date:$title",
                itemId = null,
                url = "https://example.com/$title",
                title = title,
                summary = null,
                sourceName = "Example",
                publishedAt = null,
                category = null,
                origin = EntryOrigin.DAILY,
            )
            val sections = listOf(DailySection(label = "模型", entries = listOf(entry)))
            return DailyResult.Success(
                date = date,
                entries = listOf(entry),
                fallbackToYesterday = fallback,
                sections = sections,
            )
        }
    }
}
