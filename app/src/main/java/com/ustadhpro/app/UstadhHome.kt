
package com.ustadhpro.app

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Navy = Color(0xFF071A42)
private val DeepBlue = Color(0xFF092D68)
private val RoyalBlue = Color(0xFF1761B5)
private val Gold = Color(0xFFFFD36B)
private val Background = Color(0xFFF0F3FA)
private val Ink = Color(0xFF10264D)
private val Muted = Color(0xFF63728D)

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
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = !searchOpen,
                        onClick = {
                            searchOpen = false
                            refreshStats++
                        },
                        icon = {
                            Image(
                                painterResource(R.drawable.nav_home),
                                contentDescription = null,
                                modifier = Modifier.size(23.dp)
                            )
                        },
                        label = { Text("الرئيسية") },
                        colors = navColors()
                    )

                    NavigationBarItem(
                        selected = searchOpen,
                        onClick = { searchOpen = true },
                        icon = {
                            Image(
                                painterResource(R.drawable.nav_search),
                                contentDescription = null,
                                modifier = Modifier.size(23.dp)
                            )
                        },
                        label = { Text("البحث") },
                        colors = navColors()
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = onSecurityClick,
                        icon = {
                            Image(
                                painterResource(R.drawable.nav_settings),
                                contentDescription = null,
                                modifier = Modifier.size(23.dp)
                            )
                        },
                        label = { Text("الإعدادات") },
                        colors = navColors()
                    )
                }
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {

                HomeHeader()

                if (searchOpen) {
                    Text(
                        "البحث",
                        color = Navy,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("اسم المؤسسة أو التلميذ...")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )

                    Text(
                        "البحث المباشر لم يُربط بعد.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                } else {

                    Text(
                        "لوحة التحكم",
                        modifier = Modifier.fillMaxWidth(),
                        color = Navy,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        "نظرة عامة على نشاطك التعليمي",
                        modifier = Modifier.fillMaxWidth(),
                        color = Muted,
                        fontSize = 13.sp
                    )

                    StatsGrid(stats)

                    Text(
                        "إدارة التطبيق",
                        modifier = Modifier.fillMaxWidth(),
                        color = Navy,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    SectionCard(
                        number = "01",
                        title = "إدارة المؤسسات",
                        description = "المؤسسات والأفواج والتلاميذ",
                        image = R.drawable.section_institutions,
                        onClick = onGroupsClick
                    )

                    SectionCard(
                        number = "02",
                        title = "الإدارة المالية",
                        description = "متابعة المداخيل والمدفوعات",
                        image = R.drawable.section_finance,
                        onClick = onFinanceClick
                    )

                    SectionCard(
                        number = "03",
                        title = "الحماية",
                        description = "إعدادات الأمان وحماية التطبيق",
                        image = R.drawable.section_security,
                        onClick = onSecurityClick
                    )

                    SuccessBanner()
                }

                Text(
                    "USTADHPRO • SMART EDUCATION MANAGEMENT",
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
private fun navColors() =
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
                Brush.verticalGradient(
                    listOf(Navy, DeepBlue, RoyalBlue)
                )
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ustadhpro_logo),
                contentDescription = "UstadhPro",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(105.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "إدارة ذكية • تنظيم أفضل • نجاح مستمر",
                color = Gold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatsGrid(stats: HomeStats) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                "المؤسسات",
                stats.schools,
                "🏫",
                Modifier.weight(1f)
            )
            StatCard(
                "الأفواج",
                stats.groups,
                "👥",
                Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                "التلاميذ",
                stats.students,
                "🎓",
                Modifier.weight(1f)
            )
            StatCard(
                "الحصص",
                stats.lessons,
                "📚",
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
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(symbol, fontSize = 25.sp)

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
    title: String,
    description: String,
    image: Int,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White, Color(0xFFF1F5FC))
                    )
                )
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    number,
                    color = Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Navy, RoyalBlue)
                            )
                        )
                        .padding(horizontal = 13.dp, vertical = 6.dp)
                )

                Text(
                    title,
                    color = Navy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text("✦", color = Gold, fontSize = 22.sp)
            }

            Spacer(Modifier.height(10.dp))

            Image(
                painter = painterResource(image),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(17.dp)),
                contentScale = ContentScale.Fit
            )

            Spacer(Modifier.height(8.dp))

            Text(
                description,
                color = Ink,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(45.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Navy
                )
            ) {
                Text(
                    "دخول إلى القسم  ‹",
                    fontWeight = FontWeight.Bold
                )
            }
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
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            "✦  UstadhPro",
            color = Gold,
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
