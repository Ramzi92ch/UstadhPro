
package com.ustadhpro.app

import android.content.Context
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

// ========================================
// USTADHPRO - MODERN VISUAL IDENTITY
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

// ========================================
// DATABASE STATISTICS
// ========================================

private data class HomeStats(
    val schools: Int = 0,
    val groups: Int = 0,
    val students: Int = 0,
    val lessons: Int = 0
)

private fun readCount(
    db: android.database.sqlite.SQLiteDatabase,
    table: String
): Int {
    return db.rawQuery(
        "SELECT COUNT(*) FROM $table",
        null
    ).use {
        if (it.moveToFirst()) it.getInt(0) else 0
    }
}

private fun loadHomeStats(context: Context): HomeStats {
    val helper = DatabaseHelper(context)

    return try {
        val db = helper.readableDatabase

        HomeStats(
            schools = readCount(db, "schools"),
            groups = readCount(db, "groups_table"),
            students = readCount(db, "students"),
            lessons = readCount(db, "group_sessions") +
                    readCount(db, "individual_sessions")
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

    var searchOpen by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var refreshStats by remember { mutableIntStateOf(0) }

    val stats by produceState(
        initialValue = HomeStats(),
        key1 = refreshStats
    ) {
        value = withContext(Dispatchers.IO) {
            loadHomeStats(context.applicationContext)
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                HomeNavigationBar(
                    searchOpen = searchOpen,
                    onHomeClick = {
                        searchOpen = false
                        refreshStats++
                    },
                    onSearchClick = {
                        searchOpen = true
                    },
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
                verticalArrangement = Arrangement.spacedBy(19.dp)
            ) {

                HomeHeader()

                if (searchOpen) {

                    Text(
                        text = "البحث",
                        color = Navy,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("اسم المؤسسة أو التلميذ...")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = BorderColor,
                            focusedContainerColor = White,
                            unfocusedContainerColor = White
                        )
                    )

                    Text(
                        text = "البحث المباشر لم يُربط بعد.",
                        color = Muted,
                        fontSize = 12.sp
                    )

                } else {

                    DashboardTitle()

                    StatsGrid(stats)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الأقسام الرئيسية",
                            color = Navy,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Spacer(Modifier.weight(1f))

                        Text(
                            text = "إدارة التطبيق",
                            color = Muted,
                            fontSize = 11.sp
                        )
                    }

                    SectionCard(
                        number = "01",
                        symbol = "▦",
                        title = "إدارة المؤسسات",
                        description = "المؤسسات والأفواج والتلاميذ",
                        accent = RoyalBlue,
                        onClick = onGroupsClick
                    )

                    SectionCard(
                        number = "02",
                        symbol = "◇",
                        title = "الإدارة المالية",
                        description = "متابعة المداخيل والمدفوعات",
                        accent = Champagne,
                        onClick = onFinanceClick
                    )

                    SuccessBanner()
                }

                Text(
                    text = "USTADHPRO  •  SMART EDUCATION MANAGEMENT",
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
// BOTTOM NAVIGATION
// ========================================

@Composable
private fun HomeNavigationBar(
    searchOpen: Boolean,
    onHomeClick: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    NavigationBar(
        containerColor = Navy,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            selected = !searchOpen,
            onClick = onHomeClick,
            icon = {
                Text("⌂", fontSize = 25.sp)
            },
            label = {
                Text("الرئيسية")
            },
            colors = homeNavColors()
        )

        NavigationBarItem(
            selected = searchOpen,
            onClick = onSearchClick,
            icon = {
                Text("⌕", fontSize = 27.sp)
            },
            label = {
                Text("البحث")
            },
            colors = homeNavColors()
        )

        NavigationBarItem(
            selected = false,
            onClick = onSettingsClick,
            icon = {
                Text("⚙", fontSize = 22.sp)
            },
            label = {
                Text("Paramètres")
            },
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
                        Color(0xFF101B35),
                        Color(0xFF193768),
                        Color(0xFF326CE5)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Champagne.copy(alpha = 0.45f),
                shape = RoundedCornerShape(27.dp)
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
                    .background(Color.White.copy(alpha = 0.12f))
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
                text = "USTADHPRO",
                color = White,
                fontSize = 29.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )

            Spacer(Modifier.height(7.dp))

            Box(
                modifier = Modifier
                    .width(62.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Champagne)
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "SMART EDUCATION MANAGEMENT",
                color = Color(0xFFE9D8B4),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "إدارة ذكية • تنظيم أفضل • نجاح مستمر",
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
                text = "لوحة التحكم",
                color = Navy,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = "نظرة عامة على نشاطك التعليمي",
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
                text = "✦",
                color = Champagne,
                fontSize = 24.sp
            )
        }
    }
}

// ========================================
// STATISTICS
// ========================================

@Composable
private fun StatsGrid(stats: HomeStats) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "المؤسسات",
                value = stats.schools,
                symbol = "▦",
                accent = RoyalBlue,
                modifier = Modifier.weight(1f)
            )

            StatCard(
                title = "الأفواج",
                value = stats.groups,
                symbol = "♧",
                accent = Color(0xFF279B83),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "التلاميذ",
                value = stats.students,
                symbol = "♙",
                accent = Color(0xFF8562C9),
                modifier = Modifier.weight(1f)
            )

            StatCard(
                title = "الحصص",
                value = stats.lessons,
                symbol = "◷",
                accent = Color(0xFFC49A51),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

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
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    BorderColor,
                    RoundedCornerShape(21.dp)
                )
                .padding(vertical = 15.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Box(
                modifier = Modifier
                    .size(43.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = symbol,
                    color = accent,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = value.toString(),
                color = Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = title,
                color = Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ========================================
// MAIN SECTION CARDS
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
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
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
                        listOf(
                            White,
                            Color(0xFFF8FAFE)
                        )
                    )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(59.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Navy,
                                RoyalBlue
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = symbol,
                    color = Champagne,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = Navy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    text = description,
                    color = Muted,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(9.dp))

                Text(
                    text = "دخول إلى القسم  ‹",
                    color = RoyalBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = number,
                color = accent,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

// ========================================
// FOOTER BANNER
// ========================================

@Composable
private fun SuccessBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Navy,
                        DeepBlue,
                        RoyalBlue
                    )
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
       text = "✦ UstadhPro",
            color = Champagne,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.width(10.dp))

        Text(
            text = "إدارة أسهل لمستقبل أفضل",
            color = White,
            fontSize = 12.sp
        )
    }
}

