
// ============================================================================
// DateOfBirthPickerScreen.kt
// ============================================================================
package com.example.palmistryshowcase.ui

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import java.util.Date
import com.example.palmistryshowcase.viewmodel.MainViewModel
import com.example.palmistryshowcase.theme.KozGoPro
import java.util.Calendar
import android.widget.Toast
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.res.painterResource
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.rotate
import com.example.palmistryshowcase.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIos

@Composable
fun DateOfBirthPickerScreen(
    navController: NavHostController,
    viewModel: MainViewModel,
    currentDOB: Date
) {
    var selectedDate by remember { mutableStateOf(currentDOB) }
    var showPopup by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val fortuneViewModel: com.example.palmistryshowcase.viewmodel.FortuneFetcher = androidx.lifecycle.viewmodel.compose.viewModel()
    val initialCalendar = remember(currentDOB) {
        Calendar.getInstance().apply { time = currentDOB }
    }

    // Check if currentDOB is the default epoch date (1970/01/01)
    val isDefaultDate = remember(currentDOB) {
        val epochCalendar = Calendar.getInstance().apply {
            set(1970, 0, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        currentDOB.time == epochCalendar.time.time || currentDOB.time == 0L
    }

    // Use empty strings if it's the default date, so placeholders show
    var yearText by remember {
        mutableStateOf(if (isDefaultDate) "" else initialCalendar.get(Calendar.YEAR).toString())
    }
    var monthText by remember {
        mutableStateOf(if (isDefaultDate) "" else (initialCalendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0'))
    }
    var dayText by remember {
        mutableStateOf(if (isDefaultDate) "" else initialCalendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0'))
    }

    DateOfBirthPickerContent(
        yearText = yearText,
        monthText = monthText,
        dayText = dayText,
        isLoading = isLoading,
        onBack = {
            navController.navigate(Screen.Menu.route) {
                popUpTo(Screen.Menu.route) { inclusive = true }
            }
        },
        onYearChange = { yearText = sanitizeNumberInput(it, 4) },
        onMonthChange = { monthText = sanitizeNumberInput(it, 2) },
        onDayChange = { dayText = sanitizeNumberInput(it, 2) },
        onConfirm = {
            parseTypedDate(yearText, monthText, dayText)?.let { parsed ->
                selectedDate = parsed
                isLoading = true
                coroutineScope.launch {
                    viewModel.updateDateOfBirth(parsed)

                    // Trigger fortune fetch
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.JAPAN)
                    val zodiacSign = viewModel.calculateZodiacSign(parsed)
                    val zodiacName = viewModel.getZodiacHiraganaName(zodiacSign)
                    fortuneViewModel.fetchDailyFortune(
                        dateFormat.format(parsed),
                        zodiacSign,
                        zodiacName
                    )

                    isLoading = false
                    showPopup = true
                }
            } ?: Toast.makeText(context, "正しい日付を入力してください", Toast.LENGTH_SHORT).show()
        }
    )

    if (showPopup) {
        DOBConfirmationPopup(
            onDismiss = {
                showPopup = false
                navController.navigate(Screen.Menu.route) {
                    popUpTo(Screen.Menu.route) { inclusive = true }
                }
            }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateOfBirthPickerContent(
    yearText: String,
    monthText: String,
    dayText: String,
    isLoading: Boolean,
    onBack: () -> Unit,
    onYearChange: (String) -> Unit,
    onMonthChange: (String) -> Unit,
    onDayChange: (String) -> Unit,
    onConfirm: () -> Unit
) {
    val orangeGradientStart = Color(0xFFEE8A4F)
    val orangeGradientEnd = Color(0xFFEF6264)
    val calendarOrange = Color(0xFFEE7844)
    val scrollState = rememberScrollState()
    val rotationTransition = rememberInfiniteTransition(label = "dobSpinner")
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )

    // The user wants to keep navigation functionality, which is `onBack`.
    // The provided snippet has a `navController.popBackStack()`, which is what `onBack` does.
    Scaffold(
        containerColor = Color.White,
        topBar = {
            // ✅ FIX: Added more top padding to prevent overlap with system clock (was 5.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 50.dp, start = 8.dp)
                    .clickable { onBack() }
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBackIos,
                    contentDescription = "Back",
                    tint = Color(0xFF0067B6),
                    modifier = Modifier
                        .size(20.dp)
                        .padding(start = 4.dp)
                )
                Text(
                    text = "  戻る",
                    color = Color(0xFF0067B6), // accentColor
                    fontFamily = KozGoPro,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    ) { paddingValues ->
        // We'll create a new PaddingValues for the additional horizontal and vertical space.
        val additionalPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                // Combine the scaffold's padding with your additional padding.
                .padding(paddingValues)
                .padding(additionalPadding)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ✅ FIX: Removed Surface to eliminate black border, using Box directly
            Box(
                modifier = Modifier.size(90.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = com.example.palmistryshowcase.R.drawable.icon_calendar),
                    contentDescription = "Calendar icon",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit // Changed from FillBounds to Fit to preserve aspect ratio
                )
            }
            Spacer(modifier = Modifier.height(40.dp))

            Text(
                text = "生年月日を選択",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.Black,
                modifier = Modifier.padding(top = 4.dp, bottom = 15.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically

            ) {
                DOBField(
                    value = yearText,
                    onValueChange = onYearChange,
                    modifier = Modifier.weight(1f),
                    label = "年",
                    placeholder = "2000",
                    maxLength = 4
                )
                DOBField(
                    value = monthText,
                    onValueChange = onMonthChange,
                    modifier = Modifier.weight(1f),
                    label = "月",
                    placeholder = "01",
                    maxLength = 2
                )
                DOBField(
                    value = dayText,
                    onValueChange = onDayChange,
                    modifier = Modifier.weight(1f),
                    label = "日",
                    placeholder = "01",
                    maxLength = 2
                )
            }

            Text(
                text = "※生年月日は運勢占いに使用されます。",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.Gray,
                modifier = Modifier.padding(top = 10.dp, bottom = 15.dp)
            )
            // want the button to be at the bottom of the screen on all display sizes
            Spacer(modifier = Modifier.height(60.dp))

            // This Box will take up the remaining space and push the button to the bottom.
            Box(
                modifier = Modifier
                    .weight(1f),
                contentAlignment = Alignment.BottomCenter
            ) {
                Button(
                    onClick = onConfirm,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent
                    ),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(orangeGradientStart, orangeGradientEnd)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            Image(
                                painter = painterResource(id = R.drawable.spin),
                                contentDescription = "Loading spinner",
                                modifier = Modifier
                                    .size(45.dp)
                                    .rotate(rotation)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = com.example.palmistryshowcase.R.drawable.sparkles),
                                    contentDescription = "A white version of the sparkles emoji",
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "次へ",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DOBField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String,
    placeholder: String,
    maxLength: Int
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = label,
            fontFamily = KozGoPro,
            fontSize = 12.sp,
            color = Color(0xFF0067B6),
            modifier = Modifier
                .padding(bottom = 4.dp)
                .fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(sanitizeNumberInput(it, maxLength)) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            label = null,
            placeholder = { Text(placeholder, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}

private fun sanitizeNumberInput(input: String, maxLength: Int): String {
    return input.filter { it.isDigit() }.take(maxLength)
}

private fun parseTypedDate(yearText: String, monthText: String, dayText: String): Date? {
    // Use placeholder defaults (2000/01/01) when fields are empty
    val year = yearText.toIntOrNull() ?: if (yearText.isEmpty()) 2000 else return null
    val month = monthText.toIntOrNull() ?: if (monthText.isEmpty()) 1 else return null
    val day = dayText.toIntOrNull() ?: if (dayText.isEmpty()) 1 else return null

    return try {
        Calendar.getInstance().apply {
            isLenient = false
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun DOBConfirmationPopup(onDismiss: () -> Unit) {
    // By default, a Dialog is centered. We can't directly move it.
    // The solution is to use a full-screen Box inside the dialog and then offset its content.
    androidx.compose.ui.window.Dialog(
        onDismissRequest = { /* We control dismissal manually */ },
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnClickOutside = false,
            dismissOnBackPress = true,
            // This allows our layout to draw into the system window area.
            usePlatformDefaultWidth = false
        )
    ) {
        // This Box fills the dialog's window and lets us control the alignment of the Surface.
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center // Center the content horizontally and vertically
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 30.dp) // Control the side margins of the popup
                    // --- MOVE THE POPUP UP HERE ---
                    .offset(y = (-80).dp), // Use a negative value to move it up
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                tonalElevation = 0.dp,
                shadowElevation = 16.dp
            ) {
                // Main Column with no padding
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally // Center children like the divider and button
                ) {
                    // Inner Column for padded content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 32.dp,
                                end = 32.dp,
                                top = 28.dp,
                                bottom = 8.dp // Adjusted spacing
                            ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        // This is your original content column, no changes needed inside
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {

                            Text(
                                text = "生年月日から導かれる\n\"あなたの星の動き\"をもとに、\n今日のメッセージをお届けします🌙\n今日の運勢をAIがチェック！",
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = Color.Black,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.padding(bottom = 0.dp)
                            )

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(0.dp),
                                //horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "毎日、占いで気分アップ",
                                        fontSize = 14.sp,
                                        color = Color.Black,
                                        textAlign = TextAlign.Start
                                    )
                                    Image(
                                        painter = painterResource(id = com.example.palmistryshowcase.R.drawable.rainbow_sparkles),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Text(
                                    text = "ラッキーを見逃さないでね！",
                                    fontSize = 14.sp,
                                    color = Color.Black,
                                    textAlign = TextAlign.Start
                                )
                            }
                            

                            Text(
                                text = "[INSIGHTS SAMPLE]",
                                fontSize = 15.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 0.dp)
                            )
                        }
                    }

                    // Divider is now a direct child of the un-padded Column
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(), // This will now work correctly
                        thickness = 1.dp,
                        color = Color.Gray.copy(alpha = 0.3f)
                    )

                    // The TextButton needs padding to align with the content above
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp) // Add padding to match content
                            .padding(top = 12.dp, bottom = 2.dp), // Adjust vertical padding as needed
                        contentPadding = PaddingValues(
                            top = 1.dp,
                            bottom = 2.dp
                        ),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color(0xFF056FB8)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "閉じる",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
