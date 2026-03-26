package com.example.palmistryshowcase.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.palmistryshowcase.data.UserData
import com.example.palmistryshowcase.data.UserDataRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val userDataRepository = UserDataRepository(application)

    val userData: StateFlow<UserData> = userDataRepository.userDataFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Companion.WhileSubscribed(5000),
            initialValue = UserData(
                dateOfBirth = Calendar.getInstance().apply { add(Calendar.YEAR, -20) }.time,
                todayFortune = "",
                palmReading = "",
                todaysFortuneLastRead = Date(0),
                zodiacSign = "",
                zodiacName = "",
                dailyRanking = 0,
                luckyColor = "",
                luckyItem = ""
            )
        )

    init {
        // 🔍 MARKED: Check if it's a new day and fetch fortune if needed
        viewModelScope.launch {
            checkAndUpdateFortuneCache()
        }
    }

    // 🔍 MARKED: Updated to only clear fortune data, NOT DOB, and auto-fetch fortune
    private suspend fun checkAndUpdateFortuneCache() {
        val userData = userDataRepository.getUserData()
        val isDOBSet = userData.dateOfBirth.time != 0L

        if (!isFortuneReadToday(userData.todaysFortuneLastRead)) {
            // New day detected - clear old fortune data only (keep DOB!)
            userDataRepository.clearFortuneData()

            // 🔍 MARKED: Auto-fetch today's fortune if DOB is set
            if (isDOBSet) {
                try {
                    val fortuneManager = com.example.palmistryshowcase.repository.FortuneManager()
                    val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    val result = fortuneManager.fetchAndSaveFortune(dateFormat.format(userData.dateOfBirth))

                    // Save fortune and update zodiac info
                    userDataRepository.updateFortune(result.fortune, Date())
                    userDataRepository.updateZodiacInfo(
                        zodiacSign = userData.zodiacSign,
                        zodiacName = userData.zodiacName,
                        ranking = result.ranking,
                        luckyColor = result.luckyColor,
                        luckyItem = result.luckyItem
                    )
                } catch (e: Exception) {
                    // Silently fail - user can manually fetch later
                    android.util.Log.e("MainViewModel", "Failed to auto-fetch fortune on launch: ${e.message}")
                }
            }
        }
    }

    suspend fun updateDateOfBirth(date: Date) {
        userDataRepository.updateDateOfBirth(date)
        // Calculate and store zodiac info
        val zodiacSign = calculateZodiacSign(date)
        val zodiacName = getZodiacHiraganaName(zodiacSign)
        userDataRepository.updateZodiacInfo(
            zodiacSign = zodiacSign,
            zodiacName = zodiacName,
            ranking = 0,
            luckyColor = "",
            luckyItem = ""
        )
    }

    fun clearDateOfBirth() {
        viewModelScope.launch {
            userDataRepository.clearDateOfBirth()
            userDataRepository.clearFortuneData()
        }
    }

    fun isFortuneReadToday(lastReadDate: Date): Boolean {
        val today = Calendar.getInstance()
        val lastRead = Calendar.getInstance().apply { time = lastReadDate }
        return today.get(Calendar.YEAR) == lastRead.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == lastRead.get(Calendar.DAY_OF_YEAR)
    }

    fun isDOBSet(dob: Date): Boolean {
        return dob.time != 0L
    }

    // Calculate Western zodiac from Date
    fun calculateZodiacSign(dateOfBirth: Date): String {
        val calendar = Calendar.getInstance().apply {
            time = dateOfBirth
        }
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        return when {
            (month == 3 && day >= 21) || (month == 4 && day <= 19) -> "牡羊座"
            (month == 4 && day >= 20) || (month == 5 && day <= 20) -> "牡牛座"
            (month == 5 && day >= 21) || (month == 6 && day <= 20) -> "双子座"
            (month == 6 && day >= 21) || (month == 7 && day <= 22) -> "蟹座"
            (month == 7 && day >= 23) || (month == 8 && day <= 22) -> "獅子座"
            (month == 8 && day >= 23) || (month == 9 && day <= 22) -> "乙女座"
            (month == 9 && day >= 23) || (month == 10 && day <= 22) -> "天秤座"
            (month == 10 && day >= 23) || (month == 11 && day <= 21) -> "蠍座"
            (month == 11 && day >= 22) || (month == 12 && day <= 21) -> "射手座"
            (month == 12 && day >= 22) || (month == 1 && day <= 19) -> "山羊座"
            (month == 1 && day >= 20) || (month == 2 && day <= 18) -> "水瓶座"
            (month == 2 && day >= 19) || (month == 3 && day <= 20) -> "魚座"
            else -> "牡羊座"
        }
    }

    // Convert Kanji Zodiac to Hiragana Name
    fun getZodiacHiraganaName(kanjiZodiac: String): String {
        val zodiacMap = mapOf(
            "牡羊座" to "おひつじ座",
            "牡牛座" to "おうし座",
            "双子座" to "ふたご座",
            "蟹座" to "かに座",
            "獅子座" to "しし座",
            "乙女座" to "おとめ座",
            "天秤座" to "てんびん座",
            "蠍座" to "さそり座",
            "射手座" to "いて座",
            "山羊座" to "やぎ座",
            "水瓶座" to "みずがめ座",
            "魚座" to "うお座"
        )
        return zodiacMap[kanjiZodiac] ?: "おひつじ座"
    }
}