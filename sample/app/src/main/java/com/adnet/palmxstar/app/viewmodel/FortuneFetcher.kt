// ============================================================================
// FortuneFetcher.kt - ViewModel for daily fortune
// ============================================================================
package com.example.palmistryshowcase.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.palmistryshowcase.repository.FortuneManager
import com.example.palmistryshowcase.data.UserDataRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date

data class FortuneUiState(
    val zodiac: String = "",
    val date: String = "",
    val fortune: String = "",
    val ranking: Int = 0,
    val luckyItem: String = "",
    val luckyColor: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class FortuneFetcher(application: Application) : AndroidViewModel(application) {

    private val fortuneManager = FortuneManager()
    private val userDataRepository = UserDataRepository(application)

    private val _uiState = MutableStateFlow(FortuneUiState())
    val uiState = _uiState.asStateFlow()

    // 🔍 MARKED: Check if fortune was already fetched today
    private fun isSameDay(date1: Date, date2: Date): Boolean {
        val cal1 = java.util.Calendar.getInstance().apply { time = date1 }
        val cal2 = java.util.Calendar.getInstance().apply { time = date2 }
        return cal1.get(java.util.Calendar.YEAR) == cal2.get(java.util.Calendar.YEAR) &&
                cal1.get(java.util.Calendar.DAY_OF_YEAR) == cal2.get(java.util.Calendar.DAY_OF_YEAR)
    }

    fun fetchDailyFortune(dateOfBirth: String, zodiacSign: String = "", zodiacName: String = "") {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            try {
                // 🔍 MARKED: Check if fortune was already fetched today
                val userData = userDataRepository.getUserData()
                val today = Date()
                val alreadyFetchedToday = isSameDay(userData.todaysFortuneLastRead, today)

                if (alreadyFetchedToday && userData.todayFortune.isNotEmpty()) {
                    // Use cached fortune data
                    _uiState.value = FortuneUiState(
                        zodiac = userData.zodiacSign,
                        date = java.text.SimpleDateFormat("yyyy年MM月dd日", java.util.Locale.JAPANESE).format(today),
                        fortune = userData.todayFortune,
                        ranking = userData.dailyRanking,
                        luckyItem = userData.luckyItem,
                        luckyColor = userData.luckyColor,
                        isLoading = false
                    )
                } else {
                    // Fetch new fortune from API
                    val result = fortuneManager.fetchAndSaveFortune(dateOfBirth)

                    // Update UI state
                    _uiState.value = FortuneUiState(
                        zodiac = result.zodiac,
                        date = result.date,
                        fortune = result.fortune,
                        ranking = result.ranking,
                        luckyItem = result.luckyItem,
                        luckyColor = result.luckyColor,
                        isLoading = false
                    )

                    // Save to UserDataRepository
                    userDataRepository.updateFortune(result.fortune, Date())

                    // Update zodiac info if provided
                    if (zodiacSign.isNotEmpty() && zodiacName.isNotEmpty()) {
                        userDataRepository.updateZodiacInfo(
                            zodiacSign = zodiacSign,
                            zodiacName = zodiacName,
                            ranking = result.ranking,
                            luckyColor = result.luckyColor,
                            luckyItem = result.luckyItem
                        )
                    }
                }
            } catch (e: Exception) {
                // 🔍 MARKED: On error, try to use cached data if available
                val userData = userDataRepository.getUserData()
                if (userData.todayFortune.isNotEmpty()) {
                    _uiState.value = FortuneUiState(
                        zodiac = userData.zodiacSign,
                        date = java.text.SimpleDateFormat("yyyy年MM月dd日", java.util.Locale.JAPANESE).format(Date()),
                        fortune = userData.todayFortune,
                        ranking = userData.dailyRanking,
                        luckyItem = userData.luckyItem,
                        luckyColor = userData.luckyColor,
                        isLoading = false,
                        errorMessage = null  // Don't show error if we have cached data
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "今日の運勢を取得できませんでした (${e.message})"
                    )
                }
            }
        }
    }
}
