package com.ustadhpro.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// =====================================================
// USTADHPRO - COLORS
// =====================================================

private val Navy = Color(0xFF101B35)
private val DeepBlue = Color(0xFF19345F)
private val RoyalBlue = Color(0xFF326CE5)
private val Gold = Color(0xFFD9B978)
private val Background = Color(0xFFF4F6FA)
private val White = Color.White
private val Ink = Color(0xFF202D45)
private val Muted = Color(0xFF8993A5)
private val BorderColor = Color(0xFFE9EDF4)
private val Green = Color(0xFF279B83)
private val Red = Color(0xFFD36A6A)
private val Purple = Color(0xFF8562C9)

// =====================================================
// DATE AND PERIOD
// =====================================================

private enum class DashboardPeriod(val label: String) {
    TODAY("اليوم"),
    WEEK("هذا الأسبوع"),
    MONTH("هذا الشهر"),
    YEAR("هذه السنة"),
    ALL("منذ بداية الاستخدام"),
    CUSTOM("فترة مخصصة")
}

private data class DateRange(
    val start: String,
    val end: String
)

private fun formatDate(date: Date, pattern: String): String {
    return SimpleDateFormat(pattern, Locale("ar", "DZ")).format(date)
}

private fun todayDate(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

private fun getDateRange(
    period: DashboardPeriod,
    customStart: String,
    customEnd: String
): DateRange {

    val calendar = Calendar.getInstance()
    val today = todayDate()

    return when (period) {

        DashboardPeriod.TODAY -> {
            DateRange(today, today)
        }

        DashboardPeriod.WEEK -> {
            val day = calendar.get(Calendar.DAY_OF_WEEK)
            val difference =
                if (day == Calendar.SUNDAY) 6 else day - Calendar.MONDAY

            calendar.add(Calendar.DAY_OF_MONTH, -difference)

            DateRange(
                SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    .format(calendar.time),
                today
            )
        }

        DashboardPeriod.MONTH -> {
            calendar.set(Calendar.DAY_OF_MONTH, 1)

            DateRange(
                SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    .format(calendar.time),
                today
            )
        }

        DashboardPeriod.YEAR -> {
            calendar.set(Calendar.DAY_OF_YEAR, 1)

            DateRange(
                SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    .format(calendar.time),
                today
            )
        }

        DashboardPeriod.ALL -> {
            DateRange("0001-01-01", today)
        }

        DashboardPeriod.CUSTOM -> {
            DateRange(customStart, customEnd)
        }
    }
}

// =====================================================
// DASHBOARD DATA
// =====================================================

private data class HomeStats(
    val schools: Int = 0,
    val groups: Int = 0,
    val students: Int = 0,
    val totalLessons: Int = 0,
    val periodLessons: Int = 0,
    val newStudents: Int = 0,
    val present: Int = 0,
    val absent: Int = 0,
    val hasError: Boolean = false
) {
    val attendanceTotal: Int
        get() = present + absent

    val attendanceRate: Int
        get() = if (attendanceTotal == 0) {
            0
        } else {
            (present * 100) / attendanceTotal
        }
}

// =====================================================
// DATABASE
// =====================================================

private fun safeScalar(
    db: SQLiteDatabase,
    sql: String,
    args: Array<String> = emptyArray()
): Pair<Int, Boolean> {

    return try {
        val value = db.rawQuery(sql, args).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
        Pair(value, false)
    } catch (e: Exception) {
        Pair(0, true)
    }
}

private fun loadHomeStats(
    context: Context,
    range: DateRange
): HomeStats {

    val helper = DatabaseHelper(context)
    var error = false

    try {
        val db = helper.readableDatabase

        fun read(
            sql: String,
            args: Array<String> = emptyArray()
        ): Int {
            val result = safeScalar(db, sql, args)
            if (result.second) error = true
            return result.first
        }

        val schools = read(
            "SELECT COUNT(*) FROM schools"
        )

        val groups = read(
            "SELECT COUNT(*) FROM groups_table"
        )

        val students = read(
            "SELECT COUNT(*) FROM students"
        )

        val totalLessons = read(
            """
            SELECT
                (SELECT COUNT(*) FROM group_sessions) +
                (SELECT COUNT(*) FROM individual_sessions)
            """.trimIndent()
        )

        val periodLessons = read(
            """
            SELECT
                (SELECT COUNT(*) FROM group_sessions
                 WHERE session_date BETWEEN ? AND ?) +
                (SELECT COUNT(*) FROM individual_sessions
                 WHERE session_date BETWEEN ? AND ?)
            """.trimIndent(),
            arrayOf(
                range.start,
                range.end,
                range.start,
                range.end
            )
        )

        val newStudents = read(
            """
            SELECT COUNT(*)
            FROM students
            WHERE substr(created_at, 1, 10) BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(range.start, range.end)
        )

        val present = read(
            """
            SELECT COALESCE(SUM(present_count), 0)
            FROM group_sessions
            WHERE session_date BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(range.start, range.end)
        )

        val absent = read(
            """
            SELECT COALESCE(SUM(absent_count), 0)
            FROM group_sessions
            WHERE session_date BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(range.start, range.end)
        )

        return HomeStats(
            schools = schools,
            groups = groups,
            students = students,
            totalLessons = totalLessons,
            periodLessons = periodLessons,
            newStudents = newStudents,
            present = present,
            absent = absent,
            hasError = error
        )

    } catch (e: Exception) {
        return HomeStats(hasError = true)
    } finally {
        helper.close()
    }
}

// =====================================================
// MAIN SCREEN
// =====================================================

@Composable
fun UstadhHome(
    onGroupsClick: () -> Unit = {},
    onStudentsClick: () -> Unit = {},
    onFinanceClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onBackupClick: () -> Unit = {},
    onSecurityClick: () -> Unit = {},
    onAgendaClick: () -> Unit = {}
) {

    val context = LocalContext.current

    var selectedPeriod by remember {
        mutableStateOf(DashboardPeriod.MONTH)
    }

    var customStart by remember { mutableStateOf("") }
    var customEnd by remember { mutableStateOf("") }

    var refreshKey by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    val dateRange = remember(
        selectedPeriod,
        customStart,
        customEnd
    ) {
        getDateRange(selectedPeriod, customStart, customEnd)
    }

    val validRange =
        selectedPeriod != DashboardPeriod.CUSTOM ||
        (
            customStart.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
            customEnd.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
            customStart <= customEnd
        )

    val stats by produceState(
        initialValue = HomeStats(),
        key1 = refreshKey,
        key2 = dateRange,
        key3 = validRange
    ) {
        value = if (validRange) {
            withContext(Dispatchers.IO) {
                loadHomeStats(
                    context.applicationContext,
                    dateRange
                )
            }
        } else {
            HomeStats()
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {

        Scaffold(
            containerColor = Background,
            bottomBar = {
                HomeBottomBar(
                    onHomeClick = { refreshKey++ },
                    onIndividualClick = onStudentsClick,
                    onSettingsClick = {
                        showSettings = true
                    }
                )
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = 16.dp,
                        vertical = 14.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(17.dp)
            ) {

                HomeHeader()

                InstitutionsCard(
                    schoolsCount = stats.schools,
                    onClick = onGroupsClick
                )

                // بطاقة الأجندة اليومية
                AgendaCard(
                    onClick = onAgendaClick
                )

                SectionTitle("ملخص النشاط التعليمي")

                PeriodSelector(
                    selected = selectedPeriod,
                    onSelect = { selectedPeriod = it }
                )

                if (selectedPeriod == DashboardPeriod.CUSTOM) {
                    CustomDateInputs(
                        start = customStart,
                        end = customEnd,
                        onStartChange = { customStart = it },
                        onEndChange = { customEnd = it }
                    )

                    if (!validRange) {
                        Text(
                            "يرجى إدخال تاريخين صحيحين، مع وضع تاريخ البداية قبل تاريخ النهاية.",
                            color = Red,
                            fontSize = 11.sp
                        )
                    }
                }

                if (stats.hasError) {
                    ErrorMessage()
                }

                StatisticsGrid(stats)

                SectionTitle("النشاط خلال الفترة المحددة")

                PeriodActivityCard(stats)

                SectionTitle("إحصائيات الحضور")

                AttendanceCard(stats)

                Spacer(Modifier.height(5.dp))

                FooterCard()

                Text(
                    "USTADHPRO • SMART EDUCATION MANAGEMENT",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    color = Muted,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.5.sp
                )
            }
        }

        if (showSettings) {
            SettingsDialog(
                onDismiss = { showSettings = false },
                onReports = {
                    showSettings = false
                    onFinanceClick()
                },
                onExport = {
                    showSettings = false
                    onExportClick()
                },
                onBackup = {
                    showSettings = false
                    onBackupClick()
                },
                onSecurity = {
                    showSettings = false
                    onSecurityClick()
                }
            )
        }
    }
}
// =====================================================
// HEADER
// =====================================================

@Composable
private fun HomeHeader() {

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    val greeting = when {
        hour < 12 -> "صباح الخير"
        hour < 18 -> "مساء الخير"
        else -> "مساء النور"
    }

    val today = formatDate(
        Date(),
        "EEEE، dd MMMM yyyy"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(Navy, DeepBlue, RoyalBlue)
                )
            )
            .border(
                1.dp,
                Gold.copy(alpha = 0.55f),
                RoundedCornerShape(26.dp)
            )
            .padding(
                horizontal = 20.dp,
                vertical = 21.dp
            )
    ) {

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(White.copy(alpha = 0.12f))
                        .border(
                            1.dp,
                            Gold.copy(alpha = 0.8f),
                            RoundedCornerShape(15.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "U",
                        color = Gold,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column {
                    Text(
                        "USTADHPRO",
                        color = White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )

                    Text(
                        "SMART EDUCATION MANAGEMENT",
                        color = Color(0xFFE7D6B5),
                        fontSize = 8.sp,
                        letterSpacing = 0.7.sp
                    )
                }
            }

            Spacer(Modifier.height(21.dp))

            Text(
                greeting,
                color = Gold,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(5.dp))

            Text(
                "مرحباً بك في لوحة التحكم",
                color = White,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(Modifier.height(9.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "◷",
                    color = Gold,
                    fontSize = 16.sp
                )

                Spacer(Modifier.width(7.dp))

                Text(
                    today,
                    color = Color(0xFFDCE5F4),
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(17.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Gold.copy(alpha = 0.35f))
            )

            Spacer(Modifier.height(12.dp))

            Text(
                "إدارة أسهل • تنظيم أفضل • نجاح مستمر",
                color = White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// =====================================================
// INSTITUTIONS CARD
// =====================================================

@Composable
private fun InstitutionsCard(
    schoolsCount: Int,
    onClick: () -> Unit
) {

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    Gold.copy(alpha = 0.5f),
                    RoundedCornerShape(23.dp)
                )
                .background(
                    Brush.horizontalGradient(
                        listOf(White, Color(0xFFF4F7FF))
                    )
                )
                .padding(17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(57.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Navy, RoyalBlue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "▦",
                    color = Gold,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    "إدارة المؤسسات",
                    color = Navy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    "المؤسسات والأقسام والأفواج والتلاميذ",
                    color = Muted,
                    fontSize = 10.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "الدخول إلى الإدارة  ‹",
                    color = RoyalBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    schoolsCount.toString(),
                    color = RoyalBlue,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    "مؤسسة",
                    color = Muted,
                    fontSize = 10.sp
                )
            }
        }
    }
}

// =====================================================
// DAILY AGENDA CARD
// =====================================================

@Composable
private fun AgendaCard(
    onClick: () -> Unit
) {

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    RoyalBlue.copy(alpha = 0.22f),
                    RoundedCornerShape(23.dp)
                )
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFFF1F5FF),
                            White
                        )
                    )
                )
                .padding(17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(57.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(DeepBlue, RoyalBlue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    "▣",
                    color = Gold,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    "الأجندة اليومية",
                    color = Navy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    "نظّم مهامك ومواعيدك اليومية",
                    color = Muted,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "عرض الأجندة  ‹",
                    color = RoyalBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "◷",
                color = Gold,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// =====================================================
// SECTION TITLE
// =====================================================

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = Navy,
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold
    )
}

// =====================================================
// PERIOD SELECTOR
// =====================================================

@Composable
private fun PeriodSelector(
    selected: DashboardPeriod,
    onSelect: (DashboardPeriod) -> Unit
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {

        Text(
            "الفترة الزمنية",
            color = Muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )

        Box {

            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = White,
                    contentColor = Navy
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    BorderColor
                )
            ) {

                Text(
                    selected.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Text(
                    "⌄",
                    color = RoyalBlue,
                    fontSize = 20.sp
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(White)
            ) {

                DashboardPeriod.values().forEach { period ->

                    DropdownMenuItem(
                        text = {
                            Text(
                                period.label,
                                color = if (period == selected) {
                                    RoyalBlue
                                } else {
                                    Ink
                                },
                                fontWeight = if (period == selected) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        },
                        onClick = {
                            onSelect(period)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

// =====================================================
// CUSTOM DATE INPUTS
// =====================================================

@Composable
private fun CustomDateInputs(
    start: String,
    end: String,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {

        OutlinedTextField(
            value = start,
            onValueChange = onStartChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("من تاريخ") },
            placeholder = { Text("2026-01-01") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        OutlinedTextField(
            value = end,
            onValueChange = onEndChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("إلى تاريخ") },
            placeholder = { Text("2026-12-31") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )
    }
}
// =====================================================
// STATISTICS GRID
// =====================================================

@Composable
private fun StatisticsGrid(stats: HomeStats) {

    Column(
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            StatisticCard(
                title = "المؤسسات",
                value = stats.schools,
                symbol = "▦",
                accent = RoyalBlue,
                modifier = Modifier.weight(1f)
            )

            StatisticCard(
                title = "الأفواج",
                value = stats.groups,
                symbol = "▤",
                accent = Purple,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            StatisticCard(
                title = "التلاميذ",
                value = stats.students,
                symbol = "♙",
                accent = Green,
                modifier = Modifier.weight(1f)
            )

            StatisticCard(
                title = "إجمالي الحصص",
                value = stats.totalLessons,
                symbol = "▣",
                accent = Color(0xFFD39A43),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// =====================================================
// SINGLE STATISTIC CARD
// =====================================================

@Composable
private fun StatisticCard(
    title: String,
    value: Int,
    symbol: String,
    accent: Color,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(39.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol,
                    color = accent,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(9.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    title,
                    color = Muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    value.toString(),
                    color = Navy,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

// =====================================================
// PERIOD ACTIVITY
// =====================================================

@Composable
private fun PeriodActivityCard(stats: HomeStats) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(RoyalBlue.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "◷",
                        color = RoyalBlue,
                        fontSize = 23.sp
                    )
                }

                Spacer(Modifier.width(11.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        "الحصص المنجزة",
                        color = Navy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "خلال الفترة المحددة",
                        color = Muted,
                        fontSize = 10.sp
                    )
                }

                Text(
                    stats.periodLessons.toString(),
                    color = RoyalBlue,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(15.dp))

            Divider(
                color = BorderColor,
                thickness = 1.dp
            )

            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    "التلاميذ الجدد",
                    color = Ink,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    "+ ${stats.newStudents}",
                    color = Green,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

// =====================================================
// ATTENDANCE CARD
// =====================================================

@Composable
private fun AttendanceCard(stats: HomeStats) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(17.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        "نسبة الحضور",
                        color = Navy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "حسب حصص الأفواج الجماعية",
                        color = Muted,
                        fontSize = 10.sp
                    )
                }

                Text(
                    "${stats.attendanceRate}%",
                    color = Green,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(13.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Red.copy(alpha = 0.15f))
            ) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth(
                            stats.attendanceRate.coerceIn(0, 100) / 100f
                        )
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Green,
                                    Color(0xFF65B99A)
                                )
                            )
                        )
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                AttendanceItem(
                    title = "الحاضرون",
                    count = stats.present,
                    color = Green,
                    modifier = Modifier.weight(1f)
                )

                AttendanceItem(
                    title = "الغائبون",
                    count = stats.absent,
                    color = Red,
                    modifier = Modifier.weight(1f)
                )
            }

            if (stats.attendanceTotal == 0) {

                Spacer(Modifier.height(10.dp))

                Text(
                    "لا توجد بيانات حضور مسجلة خلال هذه الفترة.",
                    color = Muted,
                    fontSize = 10.sp
                )
            }
        }
    }
}

// =====================================================
// ATTENDANCE ITEM
// =====================================================

@Composable
private fun AttendanceItem(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )

        Spacer(Modifier.width(7.dp))

        Column {

            Text(
                title,
                color = Muted,
                fontSize = 10.sp
            )

            Text(
                count.toString(),
                color = color,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
// =====================================================
// ERROR MESSAGE
// =====================================================

@Composable
private fun ErrorMessage() {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFF2F0)
        )
    ) {

        Text(
            "تعذر قراءة بعض الإحصائيات. تحقق من قاعدة البيانات.",
            modifier = Modifier.padding(13.dp),
            color = Red,
            fontSize = 11.sp
        )
    }
}

// =====================================================
// FOOTER
// =====================================================

@Composable
private fun FooterCard() {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Navy, DeepBlue)
                )
            )
            .padding(15.dp)
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                "USTADHPRO",
                color = Gold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )

            Spacer(Modifier.height(5.dp))

            Text(
                "كل شيء منظم في مكان واحد",
                color = White,
                fontSize = 11.sp
            )
        }
    }
}

// =====================================================
// BOTTOM NAVIGATION
// =====================================================

@Composable
private fun HomeBottomBar(
    onHomeClick: () -> Unit,
    onIndividualClick: () -> Unit,
    onSettingsClick: () -> Unit
) {

    Surface(
        color = Navy,
        shadowElevation = 12.dp
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(67.dp)
                .padding(horizontal = 9.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {

            NavigationItem(
                symbol = "⌂",
                title = "الرئيسية",
                selected = true,
                onClick = onHomeClick
            )

            NavigationItem(
                symbol = "⌕",
                title = "البحث",
                selected = false,
                onClick = onIndividualClick
            )

            NavigationItem(
                symbol = "⚙",
                title = "الإعدادات",
                selected = false,
                onClick = onSettingsClick
            )
        }
    }
}

// =====================================================
// NAVIGATION ITEM
// =====================================================

@Composable
private fun NavigationItem(
    symbol: String,
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .padding(
                horizontal = 13.dp,
                vertical = 6.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            symbol,
            color = if (selected) Gold else White.copy(alpha = 0.75f),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            title,
            color = if (selected) Gold else White.copy(alpha = 0.75f),
            fontSize = 9.sp,
            fontWeight = if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            }
        )
    }
}

// =====================================================
// SETTINGS DIALOG
// =====================================================

@Composable
private fun SettingsDialog(
    onDismiss: () -> Unit,
    onReports: () -> Unit,
    onExport: () -> Unit,
    onBackup: () -> Unit,
    onSecurity: () -> Unit
) {

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        shape = RoundedCornerShape(24.dp),

        title = {
            Column {

                Text(
                    "إعدادات التطبيق",
                    color = Navy,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    "إدارة التقارير والنسخ الاحتياطي والحماية",
                    color = Muted,
                    fontSize = 10.sp
                )
            }
        },

        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {

                SettingsAction(
                    symbol = "▤",
                    title = "التقارير",
                    description = "عرض التقارير والإحصائيات",
                    onClick = onReports
                )

                SettingsAction(
                    symbol = "⇧",
                    title = "تصدير البيانات",
                    description = "حفظ البيانات في ملفات خارجية",
                    onClick = onExport
                )

                SettingsAction(
                    symbol = "▣",
                    title = "النسخ الاحتياطي",
                    description = "إنشاء نسخة احتياطية أو استعادتها",
                    onClick = onBackup
                )

                SettingsAction(
                    symbol = "◆",
                    title = "الحماية ورمز PIN",
                    description = "إدارة رمز الدخول والحماية",
                    onClick = onSecurity
                )
            }
        },

        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "إغلاق",
                    color = RoyalBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

// =====================================================
// SETTINGS ACTION
// =====================================================

@Composable
private fun SettingsAction(
    symbol: String,
    title: String,
    description: String,
    onClick: () -> Unit
) {

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = Background,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            BorderColor
        )
    ) {

        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RoyalBlue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    symbol,
                    color = RoyalBlue,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(11.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    title,
                    color = Navy,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(3.dp))

                Text(
                    description,
                    color = Muted,
                    fontSize = 9.sp
                )
            }

            Text(
                "‹",
                color = RoyalBlue,
                fontSize = 23.sp
            )
        }
    }
}
