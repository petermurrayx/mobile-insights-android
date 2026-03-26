// ============================================================================
// TodaysFortuneScreen.kt - Display daily fortune with zodiac animal
// ============================================================================
package com.example.palmistryshowcase.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.palmistryshowcase.data.UserData
import com.example.palmistryshowcase.viewmodel.FortuneFetcher
import java.text.SimpleDateFormat
import java.util.*
import com.example.palmistryshowcase.viewmodel.MainViewModel
import androidx.compose.foundation.clickable
import androidx.navigation.NavHostController
import com.example.palmistryshowcase.theme.KozGoPro
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.res.painterResource
import com.example.palmistryshowcase.R
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIos
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.rotate

// Data class for fortune sections
data class FortuneSection(
    val title: String,
    val content: String,
    val iconName: String? = null
)

// Parse fortune text into sections
fun parseFortuneIntoSections(fortuneText: String): List<FortuneSection> {
    val sections = mutableListOf<FortuneSection>()

    // Define section patterns to match
    val sectionPatterns = listOf(
        "総合運" to null,
        "恋愛運" to "恋愛運",
        "金運" to "金運",
        "仕事運" to "仕事運",
        "健康運" to "健康運"
    )

    // Try to split by section headers (could be 【総合運】 or ##総合運 or just 総合運:)
    var remainingText = fortuneText.trim()

    // 🔍 MARKED: Capture intro text (text before first section header) - matches iOS behavior
    var introText = ""
    var firstSectionIndex = Int.MAX_VALUE
    var firstSectionPattern = ""

    // Find the first section header to extract intro text
    for ((sectionName, _) in sectionPatterns) {
        val patterns = listOf(
            "【$sectionName】",
            "##$sectionName",
            "$sectionName:",
            "**$sectionName**",
            "$sectionName\n"
        )
        for (pattern in patterns) {
            val index = remainingText.indexOf(pattern, ignoreCase = true)
            if (index >= 0 && index < firstSectionIndex) {
                firstSectionIndex = index
                firstSectionPattern = pattern
            }
        }
    }

    // Extract intro text if a section header was found
    if (firstSectionIndex < Int.MAX_VALUE && firstSectionIndex > 0) {
        introText = remainingText.substring(0, firstSectionIndex).trim()
    }

    for ((sectionName, iconName) in sectionPatterns) {
        // Try various patterns for section headers
        val patterns = listOf(
            "【$sectionName】",
            "##$sectionName",
            "$sectionName:",
            "**$sectionName**",
            "$sectionName\n"
        )

        var sectionContent = ""
        var found = false

        for (pattern in patterns) {
            val index = remainingText.indexOf(pattern, ignoreCase = true)
            if (index >= 0) {
                // Extract content after this section header
                val afterHeader = remainingText.substring(index + pattern.length).trim()

                // Find where the next section starts
                var nextSectionIndex = afterHeader.length
                for ((nextSection, _) in sectionPatterns) {
                    for (nextPattern in patterns) {
                        val nextPatternText = nextPattern.replace(sectionName, nextSection)
                        val nextIndex = afterHeader.indexOf(nextPatternText, ignoreCase = true)
                        if (nextIndex >= 0 && nextIndex < nextSectionIndex) {
                            nextSectionIndex = nextIndex
                        }
                    }
                }

                sectionContent = afterHeader.substring(0, nextSectionIndex).trim()

                // 🔍 MARKED: Combine intro text with 総合運 section (matches iOS behavior)
                if (sectionName == "総合運" && introText.isNotEmpty()) {
                    sectionContent = if (sectionContent.isNotEmpty()) {
                        "$introText\n\n$sectionContent"
                    } else {
                        introText
                    }
                }

                found = true
                break
            }
        }

        if (found && sectionContent.isNotEmpty()) {
            sections.add(FortuneSection(sectionName, sectionContent, iconName))
        }
    }

    // If no sections were found, treat the entire text as 総合運
    if (sections.isEmpty() && fortuneText.isNotEmpty()) {
        sections.add(FortuneSection("総合運", fortuneText, null))
    }

    return sections
}

// Helper function to get fortune section icon resource
fun getFortuneSectionIcon(sectionTitle: String): Int? {
    return when (sectionTitle) {
        "恋愛運" -> R.drawable.fortune_love
        "金運" -> R.drawable.fortune_money
        "仕事運" -> R.drawable.fortune_work
        "健康運" -> R.drawable.fortune_health
        else -> null
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodaysFortuneScreen(
    navController: NavHostController,
    userData: UserData,
    viewModel: MainViewModel
) {
    val fortuneViewModel: FortuneFetcher = viewModel()
    val uiState by fortuneViewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val rotationTransition = rememberInfiniteTransition(label = "todaysFortuneSpinner")
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )

    // Define the primary color for the screen
    // Previous purple: val iosZodiacPurple = Color(0xFF8B5CF6)
    val primaryColor = Color(0xFF056FB8)
    val titleColor = primaryColor
    val cardTitleColor = primaryColor

    val isDOBSet = viewModel.isDOBSet(userData.dateOfBirth)
    val isFortuneReady = uiState.fortune.isNotEmpty() || userData.todayFortune.isNotEmpty()

    // Get zodiac emoji and name from API response or fallback to empty
    val (zodiacEmoji, zodiacName) = remember(uiState.zodiac) {
        if (uiState.zodiac.isNotEmpty()) {
            getZodiacEmojiAndLabel(uiState.zodiac)
        } else {
            Pair("⭐", "")
        }
    }

    LaunchedEffect(isDOBSet) {
        if (isDOBSet) {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale("ja", "JP"))
            fortuneViewModel.fetchDailyFortune(dateFormat.format(userData.dateOfBirth))
        }
    }

    GradientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                // Back button (matching PhotoPickerScreen pattern)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 105.dp, start = 8.dp)
                        .clickable {
                            navController.navigate(Screen.Menu.route) {
                                popUpTo(Screen.Menu.route) { inclusive = true }
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBackIos,
                        contentDescription = "Back",
                        tint = titleColor,
                        modifier = Modifier
                            .size(20.dp)
                            .padding(start = 8.dp) // Added padding to align visually
                    )
                    Text(
                        text = "  戻る",
                        color = titleColor,
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )

                    Spacer(modifier = Modifier.width(70.dp))


                    // Title with primary color styling
                    Text(
                        text = "今日の占い",
                        fontSize = 17.sp,
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                     )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp)
                    .padding(top = 1.dp, bottom = 20.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                    when {
                        uiState.isLoading -> {
                            Image(
                                painter = painterResource(id = R.drawable.spin),
                                contentDescription = "Loading spinner",
                                modifier = Modifier
                                    .size(45.dp)
                                    .rotate(rotation)
                            )
                            Text(
                                text = "今日の占いを計算中...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.Black
                            )
                        }

                        uiState.errorMessage != null -> {
                            Text(
                                text = "エラー",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = uiState.errorMessage!!,
                                textAlign = TextAlign.Center,
                                color = Color.Black
                            )
                        }

                        uiState.fortune.isNotEmpty() || userData.todayFortune.isNotEmpty() -> {
                            val fortuneText = uiState.fortune.ifEmpty { userData.todayFortune }
                            val ranking = if (uiState.ranking > 0) uiState.ranking else (if (userData.dailyRanking > 0) userData.dailyRanking else null)
                            val luckyItem = uiState.luckyItem.ifEmpty { userData.luckyItem }
                            val luckyColor = uiState.luckyColor.ifEmpty { userData.luckyColor }
                            val displayZodiacName = if (userData.zodiacName.isNotEmpty()) userData.zodiacName else zodiacName

                            // Parse fortune into sections
                            val fortuneSections = parseFortuneIntoSections(fortuneText)



                            // 🔍 MARKED: Top Card with fortune_set.png background - COPIED SETTINGS FROM MENU
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.fortune_set),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.FillBounds
                                )

                                // 🔍 MARKED: Reduced horizontal padding from 16.dp to 12.dp for more space
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Left: Zodiac image and name
                                    // 🔍 MARKED: Removed weight, using wrapContentWidth to prevent squeezing
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.wrapContentWidth()
                                    ) {
                                        // 🔍 MARKED: Reduced image size from 75.dp to 70.dp for more text space
                                        Image(
                                            painter = painterResource(id = getZodiacImageResource(uiState.zodiac)),
                                            contentDescription = displayZodiacName,
                                            modifier = Modifier
                                                .size(65.dp)
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                        // 🔍 MARKED: Reduced spacer width from 6.dp to 4.dp
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Column(
                                            modifier = Modifier
                                                .padding(start = 8.dp)
                                                .padding(top = 20.dp)
                                        )  {
                                            // 🔍 MARKED: Removed padding(start = 5.dp) that was causing phantom space
                                            Text(
                                                text = userData.zodiacName,
                                                fontSize = 21.sp, // iOS: 25
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = KozGoPro,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            ranking?.let {
                                                // 🔍 MARKED: Removed Spacer that was adding phantom space before ranking
                                                Row(
                                                    modifier = Modifier
                                                        .padding(start = 18.dp)
                                                        .padding(top = 4.dp)
                                                ) {
                                                Text(
                                                    text = "${it} 位",
                                                    fontSize = 17.sp, // iOS: 17
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = KozGoPro,
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center


                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Right: Lucky items
                                    // 🔍 MARKED: Added padding(start = 16.dp) to move lucky items to the right
                                    Column(
                                        horizontalAlignment = Alignment.Start,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(top = 4.dp)
                                            .padding(start = 62.dp)
                                    ) {
                                        if (luckyColor.isNotEmpty()) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy((-8).dp)
                                            ) {
                                                Text(
                                                    text = "★ラッキーカラー",
                                                    fontSize = 11.sp, // iOS: 13
                                                    fontFamily = KozGoPro,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = luckyColor,
                                                    fontSize = 12.sp, // iOS: 14
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = KozGoPro,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis

                                                )
                                            }
                                        }
                                        if (luckyItem.isNotEmpty()) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy((-8).dp)
                                            )  {
                                                Text(
                                                    text = "★ラッキーアイテム",
                                                    fontSize = 11.sp, // iOS: 13
                                                    fontFamily = KozGoPro,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = luckyItem,
                                                    fontSize = 12.sp, // iOS: 14
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = KozGoPro,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                           // Spacer(modifier = Modifier.height(1.dp))

                            // Fortune Card with Sections (matching new design)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Transparent,
                                shadowElevation = 0.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    fortuneSections.forEachIndexed { index, section ->
                                        // Overall fortune (総合運) - no heading, just text
                                        if (section.title == "総合運") {
                                            // ✅ FIX: Clean the text by removing ALL empty lines, extra newlines, and trimming whitespace (matching iOS)
                                            // iOS code: .split(separator: "\n", omittingEmptySubsequences: false)
                                            //           .map { $0.trimmingCharacters(in: .whitespaces) }
                                            //           .filter { !$0.isEmpty }
                                            //           .joined(separator: "\n")
                                            val cleanedText = section.content
                                                .split("\n")
                                                .map { it.trim() }
                                                .filter { it.isNotEmpty() }
                                                .joinToString(" ")  // Join with space instead of newline to create continuous text

                                            Text(
                                                text = cleanedText,
                                                fontSize = 14.sp,
                                                lineHeight = 22.sp,
                                                color = Color.Black,
                                                modifier = Modifier.padding(bottom = 16.dp)
                                            )
                                        } else {
                                            // Other sections with icon and heading
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                // Gray divider (if not first section after 総合運)
                                                // ✅ FIX: Updated divider color to match iOS (#949494)
                                                if (index > 0) {
                                                    HorizontalDivider(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 12.dp),
                                                        color = Color(0xFF949494),
                                                        thickness = 1.dp
                                                    )
                                                }

                                                // --- Start of the new grouping ---
                                                // Use a Row to control the horizontal position of the title group
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.Start // This pushes the content to the start
                                                ) {
                                                    // This Column groups the icon and title vertically
                                                    // and centers them horizontally.
                                                    Column (
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ){
                                                        val iconRes = getFortuneSectionIcon(section.title)
                                                        if (iconRes != null) {


                                                            Image(
                                                                painter = painterResource(id = iconRes),
                                                                contentDescription = section.title,
                                                                modifier = Modifier
                                                                    .size(24.dp)
                                                                    .padding(bottom = 4.dp),
                                                                contentScale = ContentScale.Fit
                                                            )

                                                        }

                                                        // Section title
                                                        Text(
                                                            text = section.title,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.Black,
                                                            modifier = Modifier.padding(bottom = 8.dp)
                                                        )
                                                    }
                                                }
                                                // --- End of the new grouping ---


                                                // Section content
                                                Text(
                                                    text = section.content,
                                                    fontSize = 14.sp,
                                                    lineHeight = 22.sp,
                                                    color = Color.Black,
                                                    textAlign = TextAlign.Start,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 28.dp)
                                                        .padding(bottom = if (index < fortuneSections.lastIndex) 0.dp else 0.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Manual DOB reset button - clears data, waits 2s, then navigates to DOB picker
                            // ✅ FIX: Updated button color to blue to match iOS
                            TextButton(
                                onClick = {
                                    viewModel.clearDateOfBirth()
                                    coroutineScope.launch {
                                        delay(2000) // 2 second delay to prevent accidental double-tap
                                        navController.navigate(Screen.DOBPicker.route)
                                    }
                                },
                                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
                            ) {
                                Text(
                                    text = "生年月日をリセット",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Blue,
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                                )
                            }
                        }

                        else -> {
                            if (!isDOBSet) {
                                Text(
                                    text = "生年月日が未入力のため、今日の運勢を占うことができません。",
                                    textAlign = TextAlign.Center,
                                    color = Color.Black
                                )
                                Text(
                                    text = "ナビゲーションバーの戻るボタンでメニューに戻り、生年月日を入力してください。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Text(
                                    text = "データの読み込みに失敗しました。時間をおいて再度お試しください。",
                                    textAlign = TextAlign.Center,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
