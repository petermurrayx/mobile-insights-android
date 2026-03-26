// LegalComplianceScreen.kt
// Legal Compliance screen with table format

package com.example.palmistryshowcase.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.palmistryshowcase.theme.KozGoPro

// MARK: - Legal Compliance Data Model
data class LegalComplianceItem(
    val title: String,
    val content: String
)

// MARK: - Legal Compliance Screen with Table Format
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalComplianceScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val legalItems = listOf(
        LegalComplianceItem(
            title = "販売業者",
            content = "Sample Publisher LLC"
        ),
        LegalComplianceItem(
            title = "所在地",
            content = "公開用サンプルのため非公開"
        ),
        LegalComplianceItem(
            title = "電話番号",
            content = "公開用サンプルのため非公開"
        ),
        LegalComplianceItem(
            title = "メールアドレス",
            content = "dev@example.com"
        ),
        LegalComplianceItem(
            title = "サイトURL",
            content = "https://example.com/showcase"
        ),
        LegalComplianceItem(
            title = "販売価格",
            content = "アプリ内で表示される購入画面に記載の金額となります。価格はストアの価格設定に基づき、変更される場合があります。"
        ),
        LegalComplianceItem(
            title = "お支払い方法",
            content = "Apple App Store または Google Play ストアで選択された決済方法によりお支払いいただきます。"
        ),
        LegalComplianceItem(
            title = "お支払い時期",
            content = "各ストアの定める決済タイミングによります。"
        ),
        LegalComplianceItem(
            title = "商品の引き渡し時期（役務の提供時期）",
            content = "アプリ内課金による決済が完了後、即時に有料機能が利用可能となります。"
        ),
        LegalComplianceItem(
            title = "返品・交換・キャンセルについて（デジタルコンテンツ）",
            content = "デジタル商品であるため、購入後の返品・交換・キャンセルはできません。ただし、Apple または Google が各ストアのポリシーに基づき返金判断を行う場合があります。"
        )
    )

    Scaffold(
        containerColor = Color.White,
        topBar = {
            SmallTopAppBar(
                title = {
                    Text(
                        text = "特定商取引法に基づく表記",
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
            // Table Content with centered layout and border
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    legalItems.forEachIndexed { index, item ->
                        LegalComplianceRow(item = item)

                        HorizontalDivider(
                            color = Color.Gray.copy(alpha = 0.3f),
                            thickness = 1.dp
                        )
                    }
                }
            }
        }
    }
}

// MARK: - Legal Compliance Table Row
@Composable
fun LegalComplianceRow(
    item: LegalComplianceItem,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        // Left column - Title (grayish background fills full height)
        Box(
            modifier = Modifier
                .weight(0.35f)
                .fillMaxHeight()
                .background(Color(0xFFF2F2F2))
        ) {
            Text(
                text = item.title,
                fontFamily = KozGoPro,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = Color.Black,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
            )
        }

        // Vertical divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(Color.Gray.copy(alpha = 0.3f))
        )

        // Right column - Content (white background fills full height)
        Box(
            modifier = Modifier
                .weight(0.65f)
                .fillMaxHeight()
                .background(Color.White)
        ) {
            Text(
                text = item.content,
                fontFamily = KozGoPro,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                color = Color.Black,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
            )
        }
    }
}
