package com.aihot.app.feature.selected

import androidx.paging.PagingData
import com.aihot.app.core.model.AiHotCategory
import com.aihot.app.core.model.AiHotEntry
import com.aihot.app.core.network.ItemQuery
import com.aihot.app.core.repository.SelectedPage
import com.aihot.app.core.repository.SelectedRepository
import com.aihot.app.core.repository.SettingsRepository
import com.aihot.app.core.repository.UserPreferences
import com.aihot.app.core.repository.mapper.toQueryKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SelectedViewModelTest {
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
    fun defaultFilterBuildsAllSelectedQuery() {
        val filter = SelectedFilter()

        val query = buildQueryOrNull(filter)

        requireNotNull(query)
        assertNull(query.category)
        assertEquals(ItemQuery().toQueryKey(), query.toQueryKey())
    }

    @Test
    fun selectingCategoryChangesQuerySlug() = runTest {
        val repository = FakeSelectedRepository()
        val viewModel = SelectedViewModel(repository, FakeSettingsRepository())

        viewModel.selectCategory(AiHotCategory.AI_MODELS)

        assertEquals("ai-models", buildQueryOrNull(viewModel.filter.value)?.category)
    }

    @Test
    fun shortSearchDoesNotCreatePagerAndExposesHistory() = runTest {
        val repository = FakeSelectedRepository()
        val settings = FakeSettingsRepository(
            UserPreferences.DEFAULT.copy(searchHistory = listOf("OpenAI")),
        )
        val viewModel = SelectedViewModel(repository, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.searchHistory.collect {}
        }
        advanceUntilIdle()

        viewModel.enterSearch()
        viewModel.onQueryInputChange("o")
        viewModel.submitSearch()

        assertEquals(null, buildQueryOrNull(viewModel.filter.value))
        assertEquals(listOf("OpenAI"), viewModel.searchHistory.value)
    }

    @Test
    fun validSearchCommitsQueryAndWritesHistory() = runTest {
        val repository = FakeSelectedRepository()
        val settings = FakeSettingsRepository()
        val viewModel = SelectedViewModel(repository, settings)

        viewModel.enterSearch()
        viewModel.onQueryInputChange(" OpenAI ")
        viewModel.submitSearch()
        advanceUntilIdle()

        assertEquals("OpenAI", buildQueryOrNull(viewModel.filter.value)?.q)
        assertEquals(listOf("OpenAI"), settings.addedHistory)
    }

    @Test
    fun clearHistoryDelegatesToSettingsRepository() = runTest {
        val settings = FakeSettingsRepository()
        val viewModel = SelectedViewModel(FakeSelectedRepository(), settings)

        viewModel.clearHistory()
        advanceUntilIdle()

        assertEquals(1, settings.clearHistoryCount)
    }

    private class FakeSelectedRepository : SelectedRepository {
        val queries = mutableListOf<ItemQuery>()

        override suspend fun loadPage(query: ItemQuery): SelectedPage =
            SelectedPage(entries = emptyList(), nextCursor = null, etag = null, fromCache = true)

        override fun pagedEntries(query: ItemQuery): Flow<PagingData<AiHotEntry>> {
            queries += query
            return flowOf(PagingData.empty())
        }

        override suspend fun clearCache() = Unit
    }

    private class FakeSettingsRepository(
        initialPreferences: UserPreferences = UserPreferences.DEFAULT,
    ) : SettingsRepository {
        private val preferencesState = MutableStateFlow(initialPreferences)
        val addedHistory = mutableListOf<String>()
        var clearHistoryCount = 0

        override val preferences: Flow<UserPreferences> = preferencesState

        override suspend fun setAppearance(appearance: String) = Unit

        override suspend fun setFontScale(fontScale: Int) = Unit

        override suspend fun setDailyNotificationEnabled(enabled: Boolean) = Unit

        override suspend fun setDailyNotificationHour(hour: Int) = Unit

        override suspend fun setFollowKeywords(keywords: List<String>) = Unit

        override suspend fun addSearchHistory(keyword: String) {
            addedHistory += keyword
            preferencesState.value = preferencesState.value.copy(searchHistory = listOf(keyword))
        }

        override suspend fun clearSearchHistory() {
            clearHistoryCount += 1
            preferencesState.value = preferencesState.value.copy(searchHistory = emptyList())
        }
    }
}
