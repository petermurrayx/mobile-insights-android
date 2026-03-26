// MainScreen.kt

// ============================================================================
// MainScreen.kt - Navigation and main menu
// ============================================================================
package com.example.palmistryshowcase.ui

import com.example.palmistryshowcase.theme.*
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
//import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.runtime.collectAsState
import com.example.palmistryshowcase.viewmodel.MainViewModel
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import com.example.palmistryshowcase.theme.AppColors
import com.example.palmistryshowcase.theme.Gradients
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import com.example.palmistryshowcase.ExplanationType
import androidx.compose.ui.tooling.preview.Preview
import com.example.palmistryshowcase.data.UserData

// ✅ 1. ADD THESE IMPORTS
import androidx.compose.ui.res.painterResource
import com.example.palmistryshowcase.R
import androidx.compose.ui.layout.ContentScale
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
 import com.example.palmistryshowcase.viewmodel.PalmFetcherViewModel
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import kotlin.random.Random
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration

private val CARD_HEIGHT = 250.dp
private val BANNER_TOP_SPACING = 16.dp

// 🔍 MARKED: Jiggle Animation Modifier (recreated from iOS)
@Composable
fun Modifier.jiggleAnimation(
    duration: Int = 300,
    amplitude: Float = 5f,
    startDelay: Int = Random.nextInt(0, 600)
): Modifier {
    val infiniteTransition = rememberInfiniteTransition(label = "jiggle")

    val rotation by infiniteTransition.animateFloat(
        initialValue = -amplitude,
        targetValue = amplitude,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = duration,
                delayMillis = startDelay,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggle_rotation"
    )

    val offsetY by infiniteTransition.animateFloat(
        initialValue = 2f,
        targetValue = -2f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = duration,
                delayMillis = startDelay,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggle_offset"
    )

    return this
        .rotate(rotation)
        .offset(y = offsetY.dp)
}

// Data class for promoted apps
data class PromotedApp(
    val name: String,
    val description: String,
    val icon: ImageVector,
    val packageName: String? = null, // Make packageName nullable
    val url: String? = null           // Add nullable url property
)

// TOS and Privacy Policy text content (public-safe placeholders)
private const val TOS_TEXT = """InsightsApp 利用規約（公開用サンプル）
---------------------------------------------
【利用規約】
この文面は、長文の法務テキストを表示するUIサンプルです。

第1条　目的
公開版では、元アプリの正式な利用規約全文を掲載していません。

第2条　公開範囲
社名、住所、電話番号、問い合わせ先、販売条件などの機微情報はプレースホルダーへ置き換えています。

第3条　個人情報と課金
個人情報、通知、課金、返金に関する本番文面は公開版から除外しています。

第4条　免責
このテキストはポートフォリオ展示用であり、実運用向けの法的効力を意図したものではありません。
"""

private const val COMMERCIAL_TRANSACTION_ACT_TEXT = """特定商取引法に基づく表記（公開用サンプル）

販売業者 Sample Publisher LLC

所在地 公開用サンプルのため非公開

電話番号 公開用サンプルのため非公開

メールアドレス support@example.com

サイトURL https://example.com/showcase

販売価格 UIサンプルのため非掲載

お支払い方法 実運用情報は公開版から除外しています。

お支払い時期 実運用情報は公開版から除外しています。

商品の引き渡し時期（役務の提供時期）
実運用情報は公開版から除外しています。

返品・交換・キャンセルについて（デジタルコンテンツ）
本番運用の法務文面はプレースホルダーへ置き換えています。
"""

private const val PRIVACY_POLICY_TEXT = """InsightsApp プライバシーポリシー（公開用サンプル）

第1条（目的）
この文面は、法務ページの長文表示と見出しレイアウトを確認するためのプレースホルダーです。

第2条（公開版で除外した内容）
公開版では、実在する社名、住所、電話番号、問い合わせ窓口、運用中の課金条件、広告設定を掲載していません。

第3条（個人情報に関する扱い）
元アプリの個人情報・通知・広告配信に関する本番文面は、一般化した説明へ置き換えています。

第4条（問い合わせ先）
公開版の連絡先は support@example.com です。これは展示用プレースホルダーであり、実運用の窓口ではありません。
"""

// Calculate Western zodiac sign from date of birth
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
        else -> "牡羊座" // fallback
    }
}

// Helper function to map zodiac signs to drawable resources
fun getZodiacImageResource(zodiacSign: String): Int {
    return when (zodiacSign) {
        "牡羊座" -> R.drawable.ohituji_za
        "牡牛座" -> R.drawable.oushi_za
        "双子座" -> R.drawable.futago_za
        "蟹座" -> R.drawable.kani_za
        "獅子座" -> R.drawable.sisi_za
        "乙女座" -> R.drawable.otome_za
        "天秤座" -> R.drawable.tennbinn_za
        "蠍座" -> R.drawable.sasori_za
        "射手座" -> R.drawable.ite_za
        "山羊座" -> R.drawable.yagi_za
        "水瓶座" -> R.drawable.mizugame_za
        "魚座" -> R.drawable.uo_za
        else -> R.drawable.ohituji_za // fallback
    }
}

// Helper function to get Western zodiac emoji and label from zodiac sign (kanji)
fun getZodiacEmojiAndLabel(zodiacSign: String): Pair<String, String> {
    val zodiacMap = mapOf(
        "牡羊座" to Pair("♈️", "おひつじ座"),
        "牡牛座" to Pair("♉️", "おうし座"),
        "双子座" to Pair("♊️", "ふたご座"),
        "蟹座" to Pair("♋️", "かに座"),
        "獅子座" to Pair("♌️", "しし座"),
        "乙女座" to Pair("♍️", "おとめ座"),
        "天秤座" to Pair("♎️", "てんびん座"),
        "蠍座" to Pair("♏️", "さそり座"),
        "射手座" to Pair("♐️", "いて座"),
        "山羊座" to Pair("♑️", "やぎ座"),
        "水瓶座" to Pair("♒️", "みずがめ座"),
        "魚座" to Pair("♓️", "うお座")
    )
    return zodiacMap[zodiacSign] ?: Pair("⭐", "")
}

// ✅ 2. ADD THE AppBanner COMPOSABLE HERE
@Composable
fun AppBanner(modifier: Modifier = Modifier) { // <-- ADD THIS PARAMETER
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Column(modifier = modifier) {
        // Keep this spacer to preserve the white gap above the banner; do not change without permission.
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarPadding + BANNER_TOP_SPACING)
                .background(Color.White)
        )

        Image(
            painter = painterResource(id = R.drawable.banner),
            contentDescription = "App Banner", // Important for accessibility
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            contentScale = ContentScale.Crop
        )
    }
}


@Composable
fun GradientBackground(content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(AppColors.AppBGTop, AppColors.AppBGBot),
                    start = Offset.Zero,
                    end = Offset(
                        Float.POSITIVE_INFINITY,
                        Float.POSITIVE_INFINITY
                    ) // Correct way for a diagonal gradient
                )
            )
    ) {
        // Screen content provided by the caller
        content()

        // ✅ 3. ADD THE BANNER TO THE BOTTOM OF THE BACKGROUND
        AppBanner(
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}



// ... (MainScreen NavHost setup remains the same)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val userData by viewModel.userData.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    // ✅ FIX: Initialize BillingManager and UserDataRepository for purchase logic
    val userDataRepository = remember { com.example.palmistryshowcase.data.UserDataRepository(context) }
    val billingManager = remember { com.example.palmistryshowcase.billing.BillingManager(context, userDataRepository) }

    NavHost(
        navController = navController,
        startDestination = Screen.Menu.route
    ) {
        composable(Screen.Menu.route) {
            MenuScreen(
                navController = navController,
                userData = userData,
                viewModel = viewModel
            )
        }

        composable(Screen.PhotoPicker.route) { backStackEntry ->
            val hand = backStackEntry.arguments?.getString("hand") ?: "左"
            PhotoPickerScreen(hand = hand, navController = navController)
        }

        composable(Screen.DOBPicker.route) {
            DateOfBirthPickerScreen(
                navController = navController,
                viewModel = viewModel,
                currentDOB = userData.dateOfBirth
            )
        }

        composable(Screen.Fortune.route) {
            TodaysFortuneScreen(
                navController = navController,
                userData = userData,
                viewModel = viewModel
            )
        }

        composable(Screen.Terms.route) {
            DocumentScreen(
                title = "利用規約",
                content = TOS_TEXT,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Privacy.route) {
            DocumentScreen(
                title = "プライバシーポリシー",
                content = PRIVACY_POLICY_TEXT,
                onBack = { navController.popBackStack() }
            )
        }

        // ✅ FIX: Added legal compliance route to match iOS
        composable(Screen.CommercialTransactionAct.route) {
            LegalComplianceScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // ✅ NEW: Puzzle game route
        composable(Screen.PuzzleGame.route) {
            com.example.palmistryshowcase.ui.puzzle.PuzzleGameScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // ✅ NEW: Mandala meditation route
        composable(Screen.Mandala.route) {
            FlowingMandalaScreen()
        }

        // ✅ NEW: Paywall Screen route
        composable("paywall/{hand}") { backStackEntry ->
            val hand = backStackEntry.arguments?.getString("hand") ?: "左"
            val viewModel = hiltViewModel<PalmFetcherViewModel>()
            val dummyBitmap = android.graphics.Bitmap.createBitmap(400, 600, android.graphics.Bitmap.Config.ARGB_8888)

            PaywallScreen(
                hand = hand,
                processedImageBitmap = dummyBitmap,
                imageUrl = "",
                isAnalyzing = false,
                billingManager = billingManager,
                onStartAnalysis = {
                    // TODO: add your analysis logic here
                },
                onDismiss = {
                    // ✅ Explicit navigation back to main menu
                    navController.navigate(Screen.Menu.route) {
                        popUpTo(0) { inclusive = true } // clear all backstack
                    }
                }
            )
        }

        composable("palmistry/{hand}") { backStackEntry ->
            val hand = backStackEntry.arguments?.getString("hand") ?: "左"
            val viewModel = hiltViewModel<PalmFetcherViewModel>()
            val dummyBitmap = android.graphics.Bitmap.createBitmap(400, 600, android.graphics.Bitmap.Config.ARGB_8888)

            PalmistryScreen(
                hand = hand,
                bitmap = dummyBitmap,
                viewModel = viewModel,
                billingManager = billingManager,  // ✅ FIX: Pass BillingManager
                userDataRepository = userDataRepository,  // ✅ FIX: Pass UserDataRepository
                onDismiss = {
                    // ✅ this runs when "TOPへ戻る" is tapped in PaywallScreen
                    navController.navigate(Screen.Menu.route) {
                        popUpTo(Screen.Menu.route) { inclusive = true }
                    }
                },
                onCaptureOppositeHand = { targetHand ->
                    navController.navigate(Screen.PhotoPicker.createRoute(targetHand)) {
                        popUpTo(Screen.Menu.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }



    }

}

/**
 * A Text composable that automatically resizes its font size to fit within
 * its constraints, similar to SwiftUI's minimumScaleFactor.
 *
 * @param text The text to be displayed.
 * @param modifier The modifier to be applied to the layout.
 * @param color The color of the text.
 * @param suggestedFontSize The initial font size to start with. The text will scale down from this size.
 * @param minFontSize The minimum font size the text is allowed to shrink to.
 * @param style The text style to be applied. Note that fontSize will be overridden.
 * @param maxLines Maximum number of lines for the text.
 */
@Composable
fun AutoSizingText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    suggestedFontSize: TextUnit = 14.sp,
    minFontSize: TextUnit = 8.sp,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 1
) {
    var scaledFontSize by remember(text) { mutableStateOf(suggestedFontSize) }
    var readyToDraw by remember(text) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        modifier = modifier.drawWithContent {
            if (readyToDraw) {
                drawContent()
            }
        },
        style = style.copy(fontSize = scaledFontSize),
        softWrap = maxLines > 1,
        maxLines = maxLines,
        onTextLayout = { textLayoutResult ->
            if (textLayoutResult.didOverflowWidth || textLayoutResult.didOverflowHeight) {
                // Calculate scale factor needed
                val newSize = (scaledFontSize.value * 0.9f).sp

                if (newSize >= minFontSize) {
                    // Try smaller size
                    scaledFontSize = newSize
                    readyToDraw = false
                } else {
                    // Hit minimum, stop scaling
                    scaledFontSize = minFontSize
                    readyToDraw = true
                }
            } else {
                // Text fits, ready to draw
                readyToDraw = true
            }
        }
    )
}

// ... (keep all the code above this function as is)

// ✅ NEW: Recommended Apps List Composable
@Composable
fun RecommendedAppsSection(
    apps: List<PromotedApp>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Section title
        Text(
            text = "おすすめアプリ",
            fontFamily = KozGoPro,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            color = Color.Gray,
            modifier = Modifier.padding(start = 0.dp, bottom = 8.dp)
        )

        // White card container - no internal scrolling
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
            color = Color.White,
            shadowElevation = 2.dp
        ) {
            Column {
                apps.forEachIndexed { index, app ->
//                    PromotedAppRow(
//                        app = app,
//                        onClick = {
//                            // Try to open the app, fall back to Play Store
//                            val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
//                            if (intent != null) {
//                                context.startActivity(intent)
//                            } else {
//                                // Open Play Store
//                                val playStoreIntent = Intent(
//                                    Intent.ACTION_VIEW,
//                                    Uri.parse("https://play.google.com/store/apps/details?id=${app.packageName}")
//                                )
//                                context.startActivity(playStoreIntent)
//                            }
//                        }
//                    )
                    PromotedAppRow(
                        app = app,
                        onClick = {
                            // --- START: MODIFIED LOGIC ---

                            // Priority 1: If it's a web link, open it in the browser.
                            if (app.url != null) {
                                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(app.url))
                                context.startActivity(browserIntent)
                            }
                            // Priority 2: If it's a native app, try to launch it.
                            else if (app.packageName != null) {
                                val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                                if (launchIntent != null) {
                                    // App is installed, open it.
                                    context.startActivity(launchIntent)
                                } else {
                                    // App not installed, open its Play Store page.
                                    val playStoreIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/apps/details?id=${app.packageName}")
                                    )
                                    context.startActivity(playStoreIntent)
                                }
                            }

                            // --- END: MODIFIED LOGIC ---
                        }
                    )

                    // Divider (skip for last item)
                    if (index < apps.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 0.dp),
                            color = Color.Gray.copy(alpha = 0.3f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
// ✅ FIX: Helper function to detect headings and subheadings (matching iOS logic)
private fun isHeading(line: String): Boolean {
    val trimmed = line.trim()
    if (trimmed.isEmpty()) return false

    // Main headings: 第X条, 【...】, InsightsApp title
    if (trimmed.startsWith("第") && trimmed.contains("条")) return true
    if (trimmed.startsWith("【") && trimmed.contains("】")) return true
    if (trimmed.contains("InsightsApp")) return true

    // Subheadings (matching iOS subheadingPrefixes)
    val subheadingPrefixes = listOf(
        "販売業者",
        "所在地",
        "電話番号",
        "メールアドレス",
        "サイトURL",
        "販売価格",
        "お支払い方法",
        "お支払い時期",
        "商品の引き渡し時期",
        "返品",
        "個人情報",
        "利用規約"
    )
    return subheadingPrefixes.any { trimmed.startsWith(it) }
}

// ✅ FIX: Format content with bold headings (matching iOS DocumentView)
private fun formatDocumentContent(content: String): AnnotatedString {
    return buildAnnotatedString {
        val lines = content.split("\n")
        lines.forEachIndexed { index, line ->
            if (isHeading(line)) {
                // Bold for headings (matching iOS HiraKakuProN-W6)
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(line)
                }
            } else {
                // Normal for body text (matching iOS HiraKakuProN-W3)
                withStyle(style = SpanStyle(fontWeight = FontWeight.Normal)) {
                    append(line)
                }
            }
            if (index < lines.lastIndex) {
                append("\n")
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentScreen(
    title: String,
    content: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val formattedContent = remember(content) { formatDocumentContent(content) }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            SmallTopAppBar(
                title = {
                    Text(
                        text = title,
                        fontFamily = KozGoPro,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.Black
                    )
                },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF036EB8)
                        )
                    ) {
                        Text(
                            text = "戻る",
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.smallTopAppBarColors(
                    containerColor = Color.White
                )
            )
        }
    ) { padding ->
        Surface(
            modifier = modifier
                .fillMaxSize()
                .padding(padding),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // ✅ FIX: Use formatted content with bold headings
                Text(
                    text = formattedContent,
                    fontFamily = KozGoPro,
                    fontSize = 13.sp,
                    color = Color.Black,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun PromotedAppRow(app: PromotedApp, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ✅ App icon with rounded square frame and border
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(
                    width = 1.dp,
                    color = Color.LightGray.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = app.icon,
                contentDescription = app.name,
                tint = Color(0xFF7C3AED),
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // App name and description
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = app.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = app.description,
                fontSize = 10.sp,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier .basicMarquee()
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Chevron icon
        Icon(
            imageVector = Icons.Default.ArrowForwardIos,
            contentDescription = "Open app",
            tint = Color.LightGray,
            modifier = Modifier.size(24.dp)
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    navController: NavHostController,
    userData: com.example.palmistryshowcase.data.UserData,
    viewModel: MainViewModel
) {
    val dateFormatter = remember {
        SimpleDateFormat("yyyy/M/d", Locale("ja", "JP"))
    }
    val isDOBSet = viewModel.isDOBSet(userData.dateOfBirth)
    val readFortuneToday = viewModel.isFortuneReadToday(userData.todaysFortuneLastRead)

    // Promoted apps data (public-safe placeholders)
    val promotedApps = remember {
        listOf(
            PromotedApp(
                name = "Study Notes",
                description = "学習記録をまとめるサンプルアプリ。",
                icon = Icons.Default.Edit,
                url = "https://example.com/showcase/study-notes"
            ),
            PromotedApp(
                name = "Shift Board",
                description = "求人導線付きカードレイアウトのサンプル。",
                icon = Icons.Default.Work,
                url = "https://example.com/showcase/shift-board"
            ),
            PromotedApp(
                name = "Studio Services",
                description = "制作会社紹介カードのUIサンプル。",
                icon = Icons.Default.Build,
                url = "https://example.com/showcase/studio-services"
            ),
//            PromotedApp(
//                name = "レター",
//                description = "毎月贈る写真カレンダーで成長報告",
//                imageRes = R.drawable.icon_radar, // Replace with actual icon
//                packageName = "com.example.letter"
//            ),
//            PromotedApp(
//                name = "MUSEUM",
//                description = "子供の作品をスキャンして簡単整理",
//                imageRes = R.drawable.circle_pink, // Replace with actual icon
//                packageName = "com.example.museum"
//            ),
//            PromotedApp(
//                name = "Instagram",
//                description = "写真や動画を友達とシェア",
//                imageRes = R.drawable.circle_blue, // Replace with actual icon
//                packageName = "com.instagram.android"
//            ),
//            PromotedApp(
//                name = "LINE",
//                description = "無料通話とメッセージアプリ",
//                imageRes = R.drawable.circle_pink, // Replace with actual icon
//                packageName = "jp.naver.line.android"
//            ),
//            PromotedApp(
//                name = "メルカリ",
//                description = "かんたんフリマアプリ",
//                imageRes = R.drawable.circle_blue, // Replace with actual icon
//                packageName = "com.kouzoh.mercari"
//            )
        )
    }

    @Composable
    fun DebugChip(text: String) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, Color(0xFFE9D5FF))
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = AppColors.TitleColor,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }

    @Composable
    fun FortuneCard(
        userData: com.example.palmistryshowcase.data.UserData,
        isDOBSet: Boolean,
        onClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        // 🔍 MARKED: Fortune card height increased from 95.dp to 110.dp
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(105.dp)
                .clickable(onClick = onClick)
        ) {
            // Background image - switch based on DOB status
            val bgImage = if (isDOBSet && userData.zodiacName.isNotEmpty()) {
                R.drawable.fortune_set
            } else {
                R.drawable.today_fortune
            }

            // 🔍 MARKED: ContentScale - FillBounds for set fortune, Fit for unset to prevent stretching
            val contentScale = if (isDOBSet && userData.zodiacName.isNotEmpty()) {
                ContentScale.FillBounds  // Set fortune - fill the card
            } else {
                ContentScale.Fit  // Unset fortune - prevent stretching
            }

            Image(
                painter = painterResource(id = bgImage),
                contentDescription = "今日の占いボタン",
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )

            // Show zodiac info overlay when DOB is set and fortune is loaded
            if (isDOBSet && userData.zodiacName.isNotEmpty()) {
                val (zodiacEmoji, zodiacName) = getZodiacEmojiAndLabel(userData.zodiacSign)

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
                        // Replace emoji with custom zodiac image (70x70 dp, circular - reduced from 75dp)
                        // 🔍 MARKED: Reduced image size from 75.dp to 70.dp for more text space
                        Image(
                            painter = painterResource(id = getZodiacImageResource(userData.zodiacSign)),
                            contentDescription = userData.zodiacName,
                            modifier = Modifier
                                .size(70.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape),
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
                                if (userData.dailyRanking > 0) {
                                // 🔍 MARKED: Removed Spacer that was adding phantom space before ranking
                                Row(
                                    modifier = Modifier
                                        .padding(start = 18.dp)
                                        .padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = "${userData.dailyRanking} 位",
                                        fontSize = 18.sp, // iOS: 17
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
                            .padding(start = 52.dp)
                    ) {
                        if (userData.luckyColor.isNotEmpty()) {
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
                                    text = userData.luckyColor,
                                    fontSize = 12.sp, // iOS: 14
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = KozGoPro,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis

                                )
                            }
                        }
                        if (userData.luckyItem.isNotEmpty()) {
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
                                    text = userData.luckyItem,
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
        }
    }

    @Composable
    fun GradientCard(
        title: String,
        subtitle: String?,
        gradientColors: List<Color>,
        modifier: Modifier = Modifier,
        isPink: Boolean = false,
        isLeftHand: Boolean = false
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(CARD_HEIGHT)
                .clip(RoundedCornerShape(15.dp)),
                //.background(brush = Brush.horizontalGradient(gradientColors)), // Old Android gradient – now using iOS-style art
            //.padding(horizontal = 5.dp),

            contentAlignment = Alignment.Center
        ) {
            // iOS-style illustrated backgrounds (left/right)
            val backgroundRes = if (isLeftHand) R.drawable.menu_left else R.drawable.menu_right
            Image(
                painter = painterResource(id = backgroundRes),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize(),
                contentScale = ContentScale.Crop
            )

            // Subtle gradient overlay to keep text legible on bright art
            val overlayBrush = if (gradientColors.size >= 2) {
                Brush.verticalGradient(
                    colors = listOf(
                        gradientColors.first().copy(alpha = 0.22f),
                        gradientColors[1].copy(alpha = 0.32f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.12f),
                        Color.Black.copy(alpha = 0.22f)
                    )
                )
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(brush = overlayBrush)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 🟣 Title (top center)
//                Text(
//                    text = title,
//                    color = Color.White,
//                    fontFamily = KozGoPro,
//                    fontWeight = FontWeight.Bold,
//                    fontSize = 15.sp,
//                    textAlign = TextAlign.Justify,
//                    lineHeight = 20.sp,
//                    letterSpacing = (-0.9).sp,
//                )

                Spacer(modifier = Modifier.height(8.dp))

                // 🟢 Icon (centered)
                val handRes = if (isLeftHand) R.drawable.left else R.drawable.right
                val circleRes = if (isPink) R.drawable.circle_pink else R.drawable.circle_blue
                // 🟢 Icon background
                Box(
                    modifier = Modifier.size(110.dp),  // Reduced from 90dp to 80dp
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = circleRes),
                        contentDescription = null,
                        modifier = Modifier.size(110.dp),  // Reduced from 85dp to 76dp
                        contentScale = ContentScale.Crop
                    )

                    val handOffsetX = if (isLeftHand) -3.dp else (3).dp

                    // 🔍 MARKED: Hand image with jiggle animation applied
                    Image(
                        painter = painterResource(id = handRes),
                        contentDescription = null,
                        modifier = Modifier
                            .size(70.dp)  // Reduced from 60dp to 54dp
                            .offset(x = handOffsetX, y = 1.dp)
                            .jiggleAnimation(),  // Apply jiggle animation
                        contentScale = ContentScale.Fit
                    )
                }


                Spacer(modifier = Modifier.height(10.dp))

                // 🟡 Subtitle (below icon)
                subtitle?.let {
//                    Text(
//                        text = it,
//                        color = Color.White.copy(alpha = 0.95f),
//                        fontFamily = KozGoPro,
//                        fontWeight = FontWeight.Bold,
//                        fontSize = 11.sp,  // Reduced from 10sp to 9.5sp
//                        lineHeight = 15.sp,  // Reduced from 12sp to 11.5sp
//                        textAlign = TextAlign.Justify,
//                        modifier = Modifier.fillMaxWidth(0.9f),
//                        overflow = TextOverflow.Ellipsis,
//                        maxLines = 4,
//                        letterSpacing = (0.8).sp,
//                    )
                }
            }
        }
    }


    // This part wraps the screen and provides the gradient and banner
    GradientBackground {
        Scaffold(
            // The container must be transparent for the gradient to be visible
            containerColor = Color.Transparent
        ) { paddingValues ->
            // Main content - everything scrolls together like iOS
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())  // Make entire menu scrollable
                    .padding(horizontal = 12.dp)
                    .padding(top = 75.dp, bottom = 20.dp),  // Space for banner and bottom padding
                verticalArrangement = Arrangement.spacedBy((-3).dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ✅ FIX: Add white spacer below banner (matching OLD version line 928)
                Spacer(Modifier.height(10.dp))

                // 1. Conditional Fortune Card - above everything (when DOB is set)
                if (isDOBSet && userData.zodiacName.isNotEmpty()) {
                    FortuneCard(
                        userData = userData,
                        isDOBSet = isDOBSet,
                        onClick = {
                            navController.navigate(Screen.Fortune.route)
                        }
                    )
                    Spacer(modifier = Modifier.height(15.dp))
                }

                // 2. ★おすすめ section (always visible, matching iOS)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
//                    Text(
//                        text = "★おすすめ",
//                        fontFamily = KozGoPro,
//                        fontWeight = FontWeight.Normal,
//                        fontSize = 12.4.sp,
//                        color = Color(0xFF4C4A49),
//                        modifier = Modifier.padding(bottom = 2.dp)
//                    )

                    // Show fortune card only when DOB is not set
                    if (!isDOBSet || userData.zodiacName.isEmpty()) {
                        FortuneCard(
                            userData = userData,
                            isDOBSet = isDOBSet,
                            onClick = {
                                navController.navigate(Screen.DOBPicker.route)
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // ✅ Puzzle game button (always visible, matching iOS)
                    Image(
                        painter = painterResource(id = R.drawable.puzzle_banner),
                        contentDescription = "パズルゲーム",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                navController.navigate(Screen.PuzzleGame.route)
                            }
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(20.dp),
                                spotColor = Color.Black.copy(alpha = 0.2f)
                            )
                            .clip(RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.FillWidth
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // ✅ Mandala button (matching iOS)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(20.dp),
                                spotColor = Color.Black.copy(alpha = 0.2f)
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                brush = Brush.linearGradient(
                                    colors = Gradients.G4
                                )
                            )
                            .clickable {
                                navController.navigate(Screen.Mandala.route)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Icon circle
                            Box(
                                modifier = Modifier.size(62.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .background(
                                            color = Color.White.copy(alpha = 0.18f),
                                            shape = CircleShape
                                        )
                                )
                                Icon(
                                    painter = painterResource(id = android.R.drawable.ic_menu_rotate),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            // Text content
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "流れる マンダラ",
                                    fontFamily = KozGoPro,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "呼吸に合わせてゆっくり",
                                    fontFamily = KozGoPro,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }

                            // Chevron
                            Icon(
                                painter = painterResource(id = android.R.drawable.ic_menu_more),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Title Image
                Image(
                    painter = painterResource(id = R.drawable.title),
                    contentDescription = "AI手相診断 ～あなたの手が語る運命～",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(35.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(4.dp))

                // 4. Gradient Cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradientCard(
                        title = "左手のひら\n（先天的）",
                        subtitle = "遺伝的な要素や幼少期からの資質が反映されます。生まれ持った性格や才能・運命を占います。",
                        isLeftHand = true,
                        gradientColors = Gradients.G2,
                        isPink = false,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                navController.navigate(Screen.PhotoPicker.createRoute("左"))
                            }
                    )

                    GradientCard(
                        title = "右手のひら\n（後天的）",
                        subtitle = "成長や努力・環境の影響によって変化します。現在の運勢や未来の傾向を占います。",
                        isLeftHand = false,
                        gradientColors = Gradients.G1,
                        isPink = true, // 💗 pink circle
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                navController.navigate(Screen.PhotoPicker.createRoute("右"))
                            }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Scan Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.menu_button_left),
                        contentDescription = "左手のひらをスキャン",
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(5.4f)  // 📏 derived from actual PNG ratio
                            .clickable {
                                navController.navigate(Screen.PhotoPicker.createRoute("左"))
                            },
                        contentScale = ContentScale.Fit
                    )

                    Image(
                        painter = painterResource(id = R.drawable.menu_button_right),
                        contentDescription = "右手のひらをスキャン",
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(5.4f)  // same ratio to match
                            .clickable {
                                navController.navigate(Screen.PhotoPicker.createRoute("右"))
                            },
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(15.dp))

                // ✅ NEW: Add the recommended apps section
                RecommendedAppsSection(
                    apps = promotedApps,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ✅ FIX: Reduced spacing to match iOS - using negative vertical padding
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp), // Minimal 1-line spacing
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextButton(
                        onClick = { navController.navigate(Screen.Terms.route) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF036EB8)
                        ),
                        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 0.dp), // Reduce vertical padding
                        modifier = Modifier.height(32.dp) // Constrain button height
                    ) {
                        Text(
                            text = "利用規約",
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            textDecoration = TextDecoration.Underline
                        )
                    }

                    TextButton(
                        onClick = { navController.navigate(Screen.Privacy.route) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF036EB8)
                        ),
                        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "プライバシーポリシー",
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            textDecoration = TextDecoration.Underline
                        )
                    }

                    // ✅ FIX: Added legal compliance button to match iOS
                    TextButton(
                        onClick = { navController.navigate(Screen.CommercialTransactionAct.route) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF036EB8)
                        ),
                        contentPadding = PaddingValues(vertical = 4.dp, horizontal = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "特定商取引法に基づく表記",
                            fontFamily = KozGoPro,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }


}
