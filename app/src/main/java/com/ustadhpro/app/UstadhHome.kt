
package com.ustadhpro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF101A32)
private val Blue = Color(0xFF28599C)
private val Gold = Color(0xFFE2BD70)
private val Background = Color(0xFFF3F5FA)
private val Muted = Color(0xFF8490A5)

@Composable
fun UstadhHome(
    onGroupsClick: () -> Unit = {},
    onStudentsClick: () -> Unit = {},
    onFinanceClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onBackupClick: () -> Unit = {},
    onSecurityClick: () -> Unit = {}
) {
    var searchOpen by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(
                    containerColor = Navy
                ) {
                    NavigationBarItem(
                        selected = !searchOpen,
                        onClick = { searchOpen = false },
                        icon = { Text("⌂", fontSize = 25.sp) },
                        label = { Text("الرئيسية") },
                        colors = homeNavColors()
                    )

                    NavigationBarItem(
                        selected = searchOpen,
                        onClick = { searchOpen = true },
                        icon = { Text("⌕", fontSize = 27.sp) },
                        label = { Text("البحث") },
                        colors = homeNavColors()
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = onSecurityClick,
                        icon = { Text("⚙", fontSize = 22.sp) },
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
                    .padding(horizontal = 17.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(19.dp)
            ) {

                PremiumHeader()

                if (searchOpen) {
                    Text(
                        "البحث المختصر",
                        color = Navy,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("اكتب اسم المؤسسة أو التلميذ...")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp)
                    )

                    Text(
                        "سيتم ربط البحث بالبيانات عند برمجة الأقسام.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                } else {

                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "مرحباً بك في UstadhPro",
                            color = Navy,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            "فضاؤك الخاص لإدارة نشاطك التعليمي",
                            color = Muted,
                            fontSize = 13.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "الأقسام الرئيسية",
                            color = Navy,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.weight(1f))

                        Text(
                            "03 أقسام",
                            color = Blue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    PremiumCard(
                        number = "01",
                        symbol = "▦",
                        title = "إدارة المؤسسات",
                        description = "تنظيم وإدارة المؤسسات التعليمية",
                        onClick = onGroupsClick
                    )

                    PremiumCard(
                        number = "02",
                        symbol = "◆",
                        title = "الإدارة المالية",
                        description = "متابعة وتنظيم الشؤون المالية",
                        onClick = onFinanceClick
                    )

                    PremiumCard(
                        number = "03",
                        symbol = "♙",
                        title = "الحماية",
                        description = "حماية التطبيق وإعدادات الأمان",
                        onClick = onSecurityClick
                    )
                }

                Spacer(Modifier.height(5.dp))

                Text(
                    "USTADHPRO  •  SMART EDUCATION MANAGEMENT",
                    modifier = Modifier.fillMaxWidth(),
                    color = Muted,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = 1.sp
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
        indicatorColor = Blue
    )

@Composable
private fun PremiumHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF0D172D),
                        Color(0xFF173766),
                        Color(0xFF28599C)
                    )
                ),
                RoundedCornerShape(27.dp)
            )
            .padding(horizontal = 21.dp, vertical = 23.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "✦  فضاء الأستاذ  ✦",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                "UstadhPro",
                color = Gold,
                fontSize = 35.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )

            Text(
                "إدارة ذكية  •  تنظيم أفضل  •  نجاح مستمر",
                color = Color.White,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .background(
                        Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(30.dp)
                    )
                    .padding(horizontal = 17.dp, vertical = 7.dp)
            ) {
                Text(
                    "✧  PREMIUM EDUCATION EXPERIENCE  ✧",
                    color = Gold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "∑       π       √       ∞",
                color = Gold.copy(alpha = 0.75f),
                fontSize = 17.sp,
                letterSpacing = 5.sp
            )
        }
    }
}

@Composable
private fun PremiumCard(
    number: String,
    symbol: String,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 5.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(61.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Navy, Blue)
                        ),
                        RoundedCornerShape(19.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol,
                    color = Gold,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    title,
                    color = Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    description,
                    color = Muted,
                    fontSize = 11.sp
                )

                Box(
                    modifier = Modifier
                        .width(43.dp)
                        .height(3.dp)
                        .background(
                            Gold,
                            RoundedCornerShape(5.dp)
                        )
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    number,
                    color = Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    "‹",
                    color = Blue,
                    fontSize = 29.sp
                )
            }
        }
    }
}
