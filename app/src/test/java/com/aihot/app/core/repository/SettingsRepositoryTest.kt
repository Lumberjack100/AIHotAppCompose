package com.aihot.app.core.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.aihot.app.core.repository.impl.SettingsRepositoryImpl
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: SettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        dataStore = PreferenceDataStoreFactory.create {
            File(temporaryFolder.root, "settings.preferences_pb")
        }
        repository = SettingsRepositoryImpl(
            dataStore = dataStore,
            ioDispatcher = Dispatchers.Unconfined,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun preferencesExposeDefaultsAndPersistWrittenValues() = runTest {
        assertEquals(UserPreferences.DEFAULT, repository.preferences.first())

        repository.setAppearance("dark")
        repository.setFontScale(125)
        repository.setDailyNotificationEnabled(true)
        repository.setDailyNotificationHour(9)

        assertEquals(
            UserPreferences(
                appearance = "dark",
                fontScale = 125,
                dailyNotificationEnabled = true,
                dailyNotificationHour = 9,
                followKeywords = emptyList(),
                searchHistory = emptyList(),
            ),
            repository.preferences.first(),
        )
    }

    @Test
    fun followKeywordsKeepInsertionOrder() = runTest {
        repository.setFollowKeywords(listOf("OpenAI", "RAG", "Sora"))

        assertEquals(
            listOf("OpenAI", "RAG", "Sora"),
            repository.preferences.first().followKeywords,
        )
    }

    @Test
    fun searchHistoryIsDedupedPromotedAndCappedAtTen() = runTest {
        (1..10).forEach { index ->
            repository.addSearchHistory("term-$index")
        }
        repository.addSearchHistory("term-3")
        repository.addSearchHistory("term-11")

        assertEquals(
            listOf(
                "term-11",
                "term-3",
                "term-10",
                "term-9",
                "term-8",
                "term-7",
                "term-6",
                "term-5",
                "term-4",
                "term-2",
            ),
            repository.preferences.first().searchHistory,
        )
    }

    @Test
    fun searchHistoryCanBeClearedWithoutTouchingOtherPreferences() = runTest {
        repository.setAppearance("light")
        repository.addSearchHistory("OpenAI")

        repository.clearSearchHistory()

        val preferences = repository.preferences.first()
        assertEquals("light", preferences.appearance)
        assertEquals(emptyList<String>(), preferences.searchHistory)
    }
}
