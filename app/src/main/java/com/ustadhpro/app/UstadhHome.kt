
package com.ustadhpro.app

import android.content.Context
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

private val Navy = Color(0xFF07152F)
private val DeepBlue = Color(0xFF102C59)
private val RoyalBlue = Color(0xFF2466C5)
private val Gold = Color(0xFFE8B94F)
private val LightGold = Color(0xFFFFE7A8)
private val Background = Color(0xFFF4F6FB)
private val Ink = Color(0xFF182B4B)
private val Muted = Color(0xFF7B879B)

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
    return db.rawQuery("SELECT COUNT(*) FROM $table", null).use {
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
                NavigationBar(
                    containerColor = Navy,
                    tonalElevation = 10.dp
                ) {
                    NavigationBarItem(
                        selected = !searchOpen,
                        onClick = {
                            searchOpen = false
                            refreshStats++
                        },
                        icon = {
                            Text("⌂", fontSize = 25.sp)
                        },
                        label = { Text("الرئيسية") },
                        colors = homeNavColors()
                    )

                    NavigationBarItem(
                        selected = searchOpen,
                        onClick = { searchOpen = true },
                        icon = {
                            Text("⌕", fontSize = 27.sp)
                        },
                        label = { Text("البحث") },
                        colors = homeNavColors()
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = onSecurityClick,
                        icon = {
                            Text("⚙", fontSize = 22.sp)
                        },
                        label = { Text("الإعدادات") },
                        colors = homeNavColors()
                    )
                }
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(17.dp)
            ) {

                HomeHeader()

                if (searchOpen) {
                    Text(
                        "البحث",
                        color = Navy,
                        fontSize = 22.sp,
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
                        shape = RoundedCornerShape(16.dp)
                    )

                    Text(
                        "البحث المباشر لم يُربط بعد.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                } else {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "لوحة التحكم",
                                color = Navy,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "نظرة عامة على نشاطك التعليمي",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(43.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, LightGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "✦",
                                color = Gold,
                                fontSize = 23.sp
                            )
                        }
                    }

                    StatsGrid(stats)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "الأقسام الرئيسية",
                            color = Navy,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "إدارة التطبيق",
                            color = Muted,
                            fontSize = 11.sp
                        )
                    }

                    SectionCard(
                        number = "01",
                        symbol = "▦",
                        title = "إدارة المؤسسات",
                        description = "المؤسسات والأفواج والتلاميذ",
                        onClick = onGroupsClick
                    )

                    SectionCard(
                        number = "02",
                        symbol = "◇",
                        title = "الإدارة المالية",
                        description = "متابعة المداخيل والمدفوعات",
                        onClick = onFinanceClick
                    )

                    SectionCard(
                        number = "03",
                        symbol = "♙",
                        title = "الحماية",
                        description = "إعدادات الأمان وحماية التطبيق",
                        onClick = onSecurityClick
                    )

                    SuccessBanner()
                }

                Text(
                    "USTADHPRO  •  SMART EDUCATION MANAGEMENT",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    color = Muted,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun homeNavColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = Gold,
        selectedTextColor = Gold,
        unselectedIconColor = Color.LightGray,
        unselectedTextColor = Color.LightGray,
        indicatorColor = DeepBlue
    )

@Composable
private fun HomeHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(25.dp))
            .background(
                Brush.linearGradient(
                    listOf(Navy, DeepBlue, RoyalBlue)
                )
            )
            .border(
                1.dp,
                Gold.copy(alpha = 0.55f),
                RoundedCornerShape(25.dp)
            )
            .padding(vertical = 25.dp, horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "USTADHPRO",
                color = Color.White,
                fontSize = 29.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .width(75.dp)
                    .height(2.dp)
                    .background(Gold, CircleShape)
            )

            Spacer(Modifier.height(10.dp))

            Text(
                "SMART EDUCATION MANAGEMENT",
                color = LightGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(9.dp))

            Text(
                "إدارة ذكية • تنظيم أفضل • نجاح مستمر",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun StatsGrid(stats: HomeStats) {
    Column(
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(11.dp)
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
                Color(0xFF269B83),
                Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            StatCard(
                "التلاميذ",
                stats.students,
                "♙",
                Color(0xFF8057C8),
                Modifier.weight(1f)
            )
            StatCard(
                "الحصص",
                stats.lessons,
                "◷",
                Color(0xFFD49B32),
                Modifier.weight(1f)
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
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol,
                    color = accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(7.dp))

            Text(
                value.toString(),
                color = Navy,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                title,
                color = Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SectionCard(
    number: String,
    symbol: String,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.White, Color(0xFFF3F6FC))
                    )
                )
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(59.dp)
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
                    color = LightGold,
                    fontSize = 30.sp,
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
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(4.dp))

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
                color = Gold,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun SuccessBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Navy, RoyalBlue)
                )
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            "✦  UstadhPro",
            color = LightGold,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.width(10.dp))

        Text(
            "إدارة أسهل لمستقبل أفضل",
            color = Color.White,
            fontSize = 12.sp
        )
    }
}
