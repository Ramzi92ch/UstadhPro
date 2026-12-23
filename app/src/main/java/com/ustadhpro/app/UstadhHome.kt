
package com.ustadhpro.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.Canvas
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
import java.util.Calendar
import java.util.Date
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
// DASHBOARD MODELS
// ========================================

private data class DistributionItem(
    val label: String,
    val count: Int
)

private data class MonthActivity(
    val label: String,
    val count: Int
)

private data class RecentActivity(
    val title: String,
    val detail: String,
    val date: String
)

private data class HomeStats(
    val schools: Int = 0,
    val groups: Int = 0,
    val students: Int = 0,

    // All-time total
    val lessons: Int = 0,

    // Selected period
    val periodLessons: Int = 0,
    val newStudents: Int = 0,
    val present: Int = 0,
    val absent: Int = 0,

    val levelDistribution: List<DistributionItem> = emptyList(),
    val schoolDistribution: List<DistributionItem> = emptyList(),
    val monthlyActivity: List<MonthActivity> = emptyList(),
    val recentActivities: List<RecentActivity> = emptyList()
) {
    val attendanceTotal: Int
        get() = present + absent

    val attendanceRate: Int
        get() = if (attendanceTotal == 0) 0
        else (present * 100) / attendanceTotal
}

// ========================================
// DATABASE HELPERS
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

private fun readDistribution(
    db: SQLiteDatabase,
    sql: String
): List<DistributionItem> {

    val result = mutableListOf<DistributionItem>()

    db.rawQuery(sql, null).use { cursor ->
        while (cursor.moveToNext()) {
            result.add(
                DistributionItem(
                    label = cursor.getString(0) ?: "غير محدد",
                    count = cursor.getInt(1)
                )
            )
        }
    }

    return result
}

private fun readMonthlyActivity(
    db: SQLiteDatabase
): List<MonthActivity> {

    val result = mutableListOf<MonthActivity>()
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_MONTH, 1)

    val monthFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    val labelFormat = SimpleDateFormat("MM/yy", Locale.US)

    repeat(6) {
        val start = monthFormat.format(calendar.time)

        val startDate = "$start-01"

        val endCalendar = calendar.clone() as Calendar
        endCalendar.add(Calendar.MONTH, 1)
        endCalendar.add(Calendar.DAY_OF_MONTH, -1)

        val endDate = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).format(endCalendar.time)

        val count = scalar(
            db,
            """
            SELECT
                (SELECT COUNT(*) FROM group_sessions
                 WHERE session_date BETWEEN ? AND ?)
                +
                (SELECT COUNT(*) FROM individual_sessions
                 WHERE session_date BETWEEN ? AND ?)
            """.trimIndent(),
            arrayOf(startDate, endDate, startDate, endDate)
        )

        result.add(
            MonthActivity(
                label = labelFormat.format(calendar.time),
                count = count
            )
        )

        calendar.add(Calendar.MONTH, -1)
    }

    return result.reversed()
}

private fun readRecentActivities(
    db: SQLiteDatabase
): List<RecentActivity> {

    val result = mutableListOf<RecentActivity>()

    val sql = """
        SELECT title, detail, created_at
        FROM (
            SELECT
                'إضافة مؤسسة' AS title,
                name AS detail,
                created_at
            FROM schools

            UNION ALL

            SELECT
                'إضافة فوج' AS title,
                group_name AS detail,
                created_at
            FROM groups_table

            UNION ALL

            SELECT
                'تسجيل تلميذ' AS title,
                name AS detail,
                created_at
            FROM students

            UNION ALL

            SELECT
                'حصة جماعية' AS title,
                group_name AS detail,
                created_at
            FROM group_sessions
            INNER JOIN groups_table
                ON groups_table.id = group_sessions.group_id

            UNION ALL

            SELECT
                'حصة فردية' AS title,
                name AS detail,
                individual_sessions.created_at
            FROM individual_sessions
            INNER JOIN students
                ON students.id = individual_sessions.student_id
        )
        ORDER BY created_at DESC
        LIMIT 8
    """.trimIndent()

    db.rawQuery(sql, null).use { cursor ->
        while (cursor.moveToNext()) {
            result.add(
                RecentActivity(
                    title = cursor.getString(0) ?: "",
                    detail = cursor.getString(1) ?: "",
                    date = cursor.getString(2) ?: ""
                )
            )
        }
    }

    return result
}

// ========================================
// LOAD DASHBOARD DATA
// ========================================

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

        // All lessons since first use
        val totalLessons = scalar(
            db,
            """
            SELECT
                (SELECT COUNT(*) FROM group_sessions)
                +
                (SELECT COUNT(*) FROM individual_sessions)
            """.trimIndent()
        )

        // Lessons in selected period
        val periodLessons = scalar(
            db,
            """
            SELECT
                (SELECT COUNT(*) FROM group_sessions
                 WHERE session_date BETWEEN ? AND ?)
                +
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

        val levelDistribution = readDistribution(
            db,
            """
            SELECT
                CASE
                    WHEN level IS NULL OR TRIM(level) = ''
                    THEN 'غير محدد'
                    ELSE level
                END AS level_name,
                COUNT(*) AS total
            FROM students
            GROUP BY level_name
            ORDER BY total DESC
            LIMIT 8
            """.trimIndent()
        )

        val schoolDistribution = readDistribution(
            db,
            """
            SELECT
                schools.name,
                COUNT(students.id) AS total
            FROM schools
            LEFT JOIN students
                ON students.school_id = schools.id
            GROUP BY schools.id, schools.name
            ORDER BY total DESC
            LIMIT 8
            """.trimIndent()
        )

        val monthlyActivity = readMonthlyActivity(db)
        val recentActivities = readRecentActivities(db)

        HomeStats(
            schools = schools,
            groups = groups,
            students = students,
            lessons = totalLessons,
            periodLessons = periodLessons,
            newStudents = newStudents,
            present = present,
            absent = absent,
            levelDistribution = levelDistribution,
            schoolDistribution = schoolDistribution,
            monthlyActivity = monthlyActivity,
            recentActivities = recentActivities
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

    var customStart by remember { mutableStateOf("") }
    var customEnd by remember { mutableStateOf("") }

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
                            text = "أدخل تاريخين بصيغة yyyy-MM-dd وتأكد من ترتيب التاريخين.",
                            color = Color(0xFFC34D4D),
                            fontSize = 11.sp
                        )
                    }
                }

                SectionHeading("الإجماليات منذ بداية الاستخدام")

                StatsGrid(stats)

                SectionHeading("النشاط خلال الفترة المحددة")

                ActivityCards(stats)

                SectionHeading("تطور النشاط خلال آخر 6 أشهر")

                MonthlyActivityCard(stats.monthlyActivity)

                SectionHeading("توزيع التلاميذ حسب المستوى")

                DistributionCard(
                    title = "التوزيع حسب المستوى الدراسي",
                    items = stats.levelDistribution,
                    accent = RoyalBlue
                )

                SectionHeading("توزيع التلاميذ حسب المؤسسة")

                DistributionCard(
                    title = "عدد التلاميذ في كل مؤسسة",
                    items = stats.schoolDistribution,
                    accent = Green
                )

                SectionHeading("آخر النشاطات")

                RecentActivitiesCard(stats.recentActivities)

                SectionHeading("الأقسام الرئيسية")

                SectionCard(
                    number = "01",
                    symbol = "▦",
                    title = "إدارة المؤسسات",
                    description = "إدارة المؤسسات والأفواج والتلاميذ",
                    accent = RoyalBlue,
                    onClick = onGroupsClick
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
// SECTION HEADING
// ========================================

@Composable
private fun SectionHeading(title: String) {
    Text(
        text = title,
        color = Navy,
        fontSize = 17.sp,
        fontWeight = FontWeight.ExtraBold
    )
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
                "إجمالي الحصص",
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
                "الحصص المنجزة",
                stats.periodLessons,
                "◷",
                RoyalBlue,
                Modifier.weight(1f)
            )

            StatCard(
                "تسجيلات جديدة",
                stats.newStudents,
                "+",
                Green,
                Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                "الحضور",
                stats.present,
                "✓",
                RoyalBlue,
                Modifier.weight(1f)
            )

            StatCard(
                "الغياب",
                stats.absent,
                "−",
                Orange,
                Modifier.weight(1f)
            )
        }

        StatCard(
            "نسبة الحضور %",
            stats.attendanceRate,
            "%",
            Purple,
            Modifier.fillMaxWidth()
        )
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
// MONTHLY ACTIVITY CHART
// ========================================

@Composable
private fun MonthlyActivityCard(
    items: List<MonthActivity>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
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
                    RoundedCornerShape(22.dp)
                )
                .padding(15.dp)
        ) {
            Text(
                "عدد الحصص المسجلة شهرياً",
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(18.dp))

            if (items.isEmpty()) {
                EmptyDashboardMessage("لا توجد بيانات كافية لعرض الرسم البياني")
            } else {

                val maxValue = (items.maxOfOrNull { it.count } ?: 0)
                    .coerceAtLeast(1)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    items.forEach { item ->

                        val fraction =
                            item.count.toFloat() / maxValue.toFloat()

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                item.count.toString(),
                                color = Ink,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(5.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.65f)
                                    .height(
                                        (fraction * 90f)
                                            .coerceAtLeast(5f)
                                            .dp
                                    )
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 8.dp,
                                            topEnd = 8.dp
                                        )
                                    )
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                RoyalBlue,
                                                Navy
                                            )
                                        )
                                    )
                            )

                            Spacer(Modifier.height(7.dp))

                            Text(
                                item.label,
                                color = Muted,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

// ========================================
// STUDENT DISTRIBUTION
// ========================================

@Composable
private fun DistributionCard(
    title: String,
    items: List<DistributionItem>,
    accent: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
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
                    RoundedCornerShape(22.dp)
                )
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Text(
                title,
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            if (items.isEmpty()) {
                EmptyDashboardMessage("لا توجد بيانات مسجلة حالياً")
            } else {

                val maxValue = (items.maxOfOrNull { it.count } ?: 0)
                    .coerceAtLeast(1)

                items.forEach { item ->

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                item.label,
                                modifier = Modifier.weight(1f),
                                color = Ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                item.count.toString(),
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(Background)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(
                                        item.count.toFloat() /
                                            maxValue.toFloat()
                                    )
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                accent.copy(alpha = 0.65f),
                                                accent
                                            )
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

// ========================================
// RECENT ACTIVITIES
// ========================================

@Composable
private fun RecentActivitiesCard(
    items: List<RecentActivity>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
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
                    RoundedCornerShape(22.dp)
                )
                .padding(15.dp)
        ) {
            if (items.isEmpty()) {
                EmptyDashboardMessage("لا توجد نشاطات مسجلة حالياً")
            } else {
                items.forEachIndexed { index, activity ->

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SoftBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "•",
                                color = RoyalBlue,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Spacer(Modifier.width(11.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                activity.title,
                                color = Navy,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                activity.detail,
                                color = Muted,
                                fontSize = 11.sp
                            )

                            Text(
                                activity.date,
                                color = Muted,
                                fontSize = 9.sp
                            )
                        }
                    }

                    if (index != items.lastIndex) {
                        HorizontalDivider(
                            color = BorderColor,
                            thickness = 1.dp
                        )
                    }
                }
            }
        }
    }
}

// ========================================
// EMPTY STATE
// ========================================

@Composable
private fun EmptyDashboardMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            message,
            color = Muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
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
