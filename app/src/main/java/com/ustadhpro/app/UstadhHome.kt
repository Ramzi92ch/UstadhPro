Kotlin

package com.ustadhpro.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import java.util.Date
import java.util.Calendar
import java.util.Locale

// ========================================
// COLORS
// ========================================

private val Navy = Color(0xFF101B35)
private val DeepBlue = Color(0xFF172B50)
private val RoyalBlue = Color(0xFF326CE5)
private val SoftBlue = Color(0xFFEAF1FF)
private val Champagne = Color(0xFFD9B978)
private val Background = Color(0xFFF5F7FB)
private val White = Color(0xFFFFFFFF)
private val Ink = Color(0xFF202D45)
private val Muted = Color(0xFF8993A5)
private val BorderColor = Color(0xFFE9EDF4)
private val Green = Color(0xFF279B83)
private val Purple = Color(0xFF8562C9)
private val Orange = Color(0xFFC49A51)

// ========================================
// PERIOD FILTER
// ========================================

private enum class DashboardPeriod(val label: String) {
    MONTH("هذا الشهر"),
    YEAR("هذه السنة"),
    ALL("منذ بداية الاستخدام"),
    CUSTOM("فترة مخصصة")
}

private data class DateRange(
    val start: String,
    val end: String
)

private fun todayString(): String {
    return SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.US
    ).format(Date())
}

private fun getDateRange(
    period: DashboardPeriod,
    customStart: String,
    customEnd: String
): DateRange {

    val calendar = Calendar.getInstance()
    val today = todayString()

    return when (period) {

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

// ========================================
// DASHBOARD DATA
// ========================================

private data class HomeStats(
    val schools: Int = 0,
    val groups: Int = 0,
    val students: Int = 0,
    val lessons: Int = 0,
    val newStudents: Int = 0,
    val present: Int = 0,
    val absent: Int = 0
) {
    val attendanceTotal: Int
        get() = present + absent

    val attendanceRate: Int
        get() = if (attendanceTotal == 0) 0
        else (present * 100) / attendanceTotal
}

// ========================================
// DATABASE
// ========================================

private fun scalar(
    db: SQLiteDatabase,
    sql: String,
    args: Array<String> = emptyArray()
): Int {

    return db.rawQuery(sql, args).use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(0)
        else 0
    }
}

private fun loadHomeStats(
    context: Context,
    range: DateRange
): HomeStats {

    val helper = DatabaseHelper(context)

    return try {

        val db = helper.readableDatabase

        val schools = scalar(
            db,
            "SELECT COUNT(*) FROM schools"
        )

        val groups = scalar(
            db,
            "SELECT COUNT(*) FROM groups_table"
        )

        val students = scalar(
            db,
            "SELECT COUNT(*) FROM students"
        )

        val groupLessons = scalar(
            db,
            """
            SELECT COUNT(*)
            FROM group_sessions
            WHERE session_date BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(range.start, range.end)
        )

        val individualLessons = scalar(
            db,
            """
            SELECT COUNT(*)
            FROM individual_sessions
            WHERE session_date BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(range.start, range.end)
        )

        val newStudents = scalar(
            db,
            """
            SELECT COUNT(*)
            FROM students
            WHERE substr(created_at, 1, 10) BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(range.start, range.end)
        )

        val present = scalar(
            db,
            """
            SELECT COALESCE(SUM(present_count), 0)
            FROM group_sessions
            WHERE session_date BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(range.start, range.end)
        )

        val absent = scalar(
            db,
            """
            SELECT COALESCE(SUM(absent_count), 0)
            FROM group_sessions
            WHERE session_date BETWEEN ? AND ?
            """.trimIndent(),
            arrayOf(range.start, range.end)
        )

        HomeStats(
            schools = schools,
            groups = groups,
            students = students,
            lessons = groupLessons + individualLessons,
            newStudents = newStudents,
            present = present,
            absent = absent
        )

    } catch (e: Exception) {
        HomeStats()
    } finally {
        helper.close()
    }
}

// ========================================
// MAIN HOME SCREEN
// ========================================

@Composable
fun UstadhHome(
    onGroupsClick: () -> Unit = {},
    onStudentsClick: () -> Unit = {},
    onFinanceClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onBackupClick: () -> Unit = {},
    onSecurityClick: () -> Unit = {}
) {

    val context = LocalContext.current

    var selectedPeriod by remember {
        mutableStateOf(DashboardPeriod.MONTH)
    }

    var customStart by remember {
        mutableStateOf("")
    }

    var customEnd by remember {
        mutableStateOf("")
    }

    var refreshKey by remember {
        mutableIntStateOf(0)
    }

    val dateRange = remember(
        selectedPeriod,
        customStart,
        customEnd
    ) {
        getDateRange(
            selectedPeriod,
            customStart,
            customEnd
        )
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
                HomeNavigationBar(
                    onHomeClick = { refreshKey++ },
                    onSettingsClick = onSecurityClick
                )
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = 17.dp,
                        vertical = 15.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {

                HomeHeader()

                DashboardTitle()

                PeriodFilter(
                    selectedPeriod = selectedPeriod,
                    onPeriodChange = {
                        selectedPeriod = it
                    }
                )

                if (selectedPeriod == DashboardPeriod.CUSTOM) {

                    CustomDateFields(
                        start = customStart,
                        end = customEnd,
                        onStartChange = { customStart = it },
                        onEndChange = { customEnd = it }
                    )

                    if (!validRange) {
                        Text(
                            text = "أدخل تاريخين صحيحين بصيغة yyyy-MM-dd وتأكد من ترتيبهما.",
                            color = Color(0xFFC34D4D),
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    "الإجماليات الحالية",
                    color = Navy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                StatsGrid(stats)

                Text(
                    "النشاط خلال الفترة المحددة",
                    color = Navy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                ActivityCards(stats)

                Text(
                    "الأقسام الرئيسية",
                    color = Navy,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                SectionCard(
                    number = "01",
                    symbol = "▦",
                    title = "إدارة المؤسسات",
                    description = "إدارة المؤسسات والأفواج والتلاميذ",
                    accent = RoyalBlue,
                    onClick = onGroupsClick
                )

                SectionCard(
                    number = "02",
                    symbol = "♙",
                    title = "الحصص الفردية",
                    description = "إدارة التلاميذ والحصص الفردية",
                    accent = Purple,
                    onClick = onStudentsClick
                )

                SectionCard(
                    number = "03",
                    symbol = "⇧",
                    title = "تصدير البيانات",
                    description = "تصدير بيانات التطبيق",
                    accent = Green,
                    onClick = onExportClick
                )

                SectionCard(
                    number = "04",
                    symbol = "◈",
                    title = "النسخ الاحتياطي",
                    description = "حفظ نسخة احتياطية من البيانات",
                    accent = Orange,
                    onClick = onBackupClick
                )

                SuccessBanner()

                Text(
                    "USTADHPRO • SMART EDUCATION MANAGEMENT",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    color = Muted,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

// ========================================
// PERIOD FILTER
// ========================================

@Composable
private fun PeriodFilter(
    selectedPeriod: DashboardPeriod,
    onPeriodChange: (DashboardPeriod) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            "الفترة الزمنية",
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = White,
                    contentColor = Navy
                )
            ) {
                Text(
                    selectedPeriod.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start,
                    fontWeight = FontWeight.Bold
                )

                Text("⌄", fontSize = 20.sp)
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
                                color = if (period == selectedPeriod)
                                    RoyalBlue else Ink
                            )
                        },
                        onClick = {
                            onPeriodChange(period)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

// ========================================
// CUSTOM DATE FIELDS
// ========================================

@Composable
private fun CustomDateFields(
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

// ========================================
// HEADER
// ========================================

@Composable
private fun HomeHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(27.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Navy,
                        Color(0xFF193768),
                        RoyalBlue
                    )
                )
            )
            .border(
                1.dp,
                Champagne.copy(alpha = 0.45f),
                RoundedCornerShape(27.dp)
            )
            .padding(
                horizontal = 20.dp,
                vertical = 25.dp
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(White.copy(alpha = 0.12f))
                    .border(
                        1.dp,
                        Champagne.copy(alpha = 0.7f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "U",
                    color = Champagne,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "USTADHPRO",
                color = White,
                fontSize = 29.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )

            Spacer(Modifier.height(7.dp))

            Box(
                Modifier
                    .width(62.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Champagne)
            )

            Spacer(Modifier.height(10.dp))

            Text(
                "SMART EDUCATION MANAGEMENT",
                color = Color(0xFFE9D8B4),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                "إدارة ذكية • تنظيم أفضل • نجاح مستمر",
                color = White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ========================================
// DASHBOARD TITLE
// ========================================

@Composable
private fun DashboardTitle() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "لوحة التحكم التعليمية",
                color = Navy,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                "متابعة شاملة لنشاطك التعليمي",
                color = Muted,
                fontSize = 12.sp
            )
        }

        Box(
            modifier = Modifier
                .size(45.dp)
                .clip(CircleShape)
                .background(White)
                .border(
                    1.dp,
                    Champagne.copy(alpha = 0.65f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "✦",
                color = Champagne,
                fontSize = 24.sp
            )
        }
    }
}

// ========================================
// TOTAL STATISTICS
// ========================================

@Composable
private fun StatsGrid(stats: HomeStats) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                "المؤسسات",
                stats.schools,
                "▦",
                RoyalBlue,
                Modifier.weight(1f)
            )

            StatCard(
                "الأفواج",
                stats.groups,
                "♧",
                Green,
                Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                "التلاميذ",
                stats.students,
                "♙",
                Purple,
                Modifier.weight(1f)
            )

            StatCard(
                "الحصص",
                stats.lessons,
                "◷",
                Orange,
                Modifier.weight(1f)
            )
        }
    }
}

// ========================================
// PERIOD ACTIVITY
// ========================================

@Composable
private fun ActivityCards(stats: HomeStats) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                "تسجيلات جديدة",
                stats.newStudents,
                "+",
                Green,
                Modifier.weight(1f)
            )

            StatCard(
                "الحضور",
                stats.present,
                "✓",
                RoyalBlue,
                Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                "الغياب",
                stats.absent,
                "−",
                Orange,
                Modifier.weight(1f)
            )

            StatCard(
                "نسبة الحضور",
                stats.attendanceRate,
                "%",
                Purple,
                Modifier.weight(1f)
            )
        }
    }
}

// ========================================
// STAT CARD
// ========================================

@Composable
private fun StatCard(
    title: String,
    value: Int,
    symbol: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    BorderColor,
                    RoundedCornerShape(21.dp)
                )
                .padding(
                    vertical = 15.dp,
                    horizontal = 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol,
                    color = accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                value.toString(),
                color = Ink,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                title,
                color = Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ========================================
// SECTION CARD
// ========================================

@Composable
private fun SectionCard(
    number: String,
    symbol: String,
    title: String,
    description: String,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(
            containerColor = White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    BorderColor,
                    RoundedCornerShape(23.dp)
                )
                .background(
                    Brush.horizontalGradient(
                        listOf(White, Color(0xFFF8FAFE))
                    )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(55.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Navy, RoyalBlue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol,
                    color = Champagne,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    title,
                    color = Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    description,
                    color = Muted,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "دخول إلى القسم  ‹",
                    color = RoyalBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                number,
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

// ========================================
// BOTTOM NAVIGATION
// ========================================

@Composable
private fun HomeNavigationBar(
    onHomeClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    NavigationBar(
        containerColor = Navy,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            selected = true,
            onClick = onHomeClick,
            icon = { Text("⌂", fontSize = 25.sp) },
            label = { Text("الرئيسية") },
            colors = homeNavColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = { Text("⌕", fontSize = 27.sp) },
            label = { Text("البحث") },
            colors = homeNavColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = onSettingsClick,
            icon = { Text("⚙", fontSize = 22.sp) },
            label = { Text("الإعدادات") },
            colors = homeNavColors()
        )
    }
}

@Composable
private fun homeNavColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = Champagne,
        selectedTextColor = Champagne,
        unselectedIconColor = Color(0xFFB7C2D6),
        unselectedTextColor = Color(0xFFB7C2D6),
        indicatorColor = DeepBlue
    )
    
// ========================================
// FOOTER
// ========================================

@Composable
private fun SuccessBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Navy, DeepBlue, RoyalBlue)
                )
            )
            .padding(
                horizontal = 15.dp,
                vertical = 17.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            "✦ UstadhPro",
            color = Champagne,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.width(10.dp))

        Text(
            "إدارة أسهل لمستقبل أفضل",
            color = White,
            fontSize = 12.sp
        )
    }
}
