
package com.ustadhpro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
private val Gold = Color(0xFFD8B66A)
private val Background = Color(0xFFF2F4F9)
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
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = Navy) {
                    NavigationBarItem(
                        selected = true,
                        onClick = {},
                        icon = { Text("⌂", fontSize = 23.sp) },
                        label = { Text("الرئيسية") },
                        colors = navColors()
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onGroupsClick,
                        icon = { Text("▦", fontSize = 23.sp) },
                        label = { Text("الأفواج") },
                        colors = navColors()
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onStudentsClick,
                        icon = { Text("♙", fontSize = 23.sp) },
                        label = { Text("التلاميذ") },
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
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                PremiumHeader()

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        "لوحة التحكم",
                        color = Navy,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "كل أدواتك التعليمية والإدارية في مكان واحد",
                        color = Muted,
                        fontSize = 13.sp
                    )
                }

                Text(
                    "الأقسام الرئيسية",
                    color = Navy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                PremiumCard(
                    "01", "▦", "الأفواج الجماعية",
                    "المؤسسات، الأفواج، الحصص والحضور",
                    onGroupsClick
                )

                PremiumCard(
                    "02", "♙", "الدروس الفردية",
                    "التلاميذ، الحصص والمتابعة",
                    onStudentsClick
                )

                PremiumCard(
                    "03", "◆", "الإدارة المالية",
                    "المداخيل، المدفوعات والتقارير",
                    onFinanceClick
                )

                PremiumCard(
                    "04", "⇩", "تصدير البيانات",
                    "تصدير بيانات المؤسسات والتلاميذ والحصص",
                    onExportClick
                )

                PremiumCard(
                    "05", "▣", "النسخ الاحتياطي",
                    "حفظ البيانات واسترجاع النسخ السابقة",
                    onBackupClick
                )

                PremiumCard(
                    "06", "♙", "إعدادات الحماية",
                    "إدارة رمز الدخول وحماية التطبيق",
                    onSecurityClick
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "USTADHPRO • SMART EDUCATION MANAGEMENT",
                    modifier = Modifier.fillMaxWidth(),
                    color = Muted,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))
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
                        Color(0xFF101A32),
                        Color(0xFF183B70),
                        Color(0xFF28599C)
                    )
                ),
                RoundedCornerShape(26.dp)
            )
            .padding(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "مساحة الأستاذ",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp
            )
            Text(
                "UstadhPro",
                color = Gold,
                fontSize = 31.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Text(
                "إدارة ذكية . تنظيم أفضل . نجاح مستمر",
                color = Color.White,
                fontSize = 12.sp
            )
            Box(
                modifier = Modifier
                    .background(
                        Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(30.dp)
                    )
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(
                    "PREMIUM EDUCATION EXPERIENCE",
                    color = Gold,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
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
            defaultElevation = 4.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(
                        Brush.linearGradient(listOf(Navy, Blue)),
                        RoundedCornerShape(18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol,
                    color = Gold,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    title,
                    color = Navy,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    description,
                    color = Muted,
                    fontSize = 11.sp
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    number,
                    color = Gold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("‹", color = Blue, fontSize = 27.sp)
            }
        }
    }
}
