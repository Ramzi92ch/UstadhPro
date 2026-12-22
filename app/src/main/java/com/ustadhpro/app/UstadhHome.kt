
package com.ustadhpro.app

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF071A42)
private val DeepBlue = Color(0xFF092D68)
private val RoyalBlue = Color(0xFF1761B5)
private val Gold = Color(0xFFFFD36B)
private val Background = Color(0xFFF0F3FA)
private val Ink = Color(0xFF10264D)
private val Muted = Color(0xFF63728D)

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
                    containerColor = Navy,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = !searchOpen,
                        onClick = { searchOpen = false },
                        icon = { Text("⌂", fontSize = 26.sp) },
                        label = { Text("الرئيسية") },
                        colors = navColors()
                    )

                    NavigationBarItem(
                        selected = searchOpen,
                        onClick = { searchOpen = true },
                        icon = { Text("⌕", fontSize = 27.sp) },
                        label = { Text("البحث") },
                        colors = navColors()
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = onSecurityClick,
                        icon = { Text("⚙", fontSize = 23.sp) },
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                HomeHeader()

                if (searchOpen) {
                    Text(
                        "البحث المختصر",
                        modifier = Modifier.fillMaxWidth(),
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
                        "سيتم ربط البحث ببيانات التطبيق عند تطوير وظيفة البحث.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                } else {

                    Text(
                        "مرحباً بك في UstadhPro",
                        modifier = Modifier.fillMaxWidth(),
                        color = Navy,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        "فضاؤك الخاص لإدارة نشاطك التعليمي",
                        modifier = Modifier.fillMaxWidth(),
                        color = Ink,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )

                    SectionCard(
                        number = "01",
                        title = "إدارة المؤسسات",
                        description = "تنظيم وإدارة المؤسسات التعليمية",
                        image = R.drawable.ustadhpro_institutions,
                        onClick = onGroupsClick
                    )

                    SectionCard(
                        number = "02",
                        title = "الإدارة المالية",
                        description = "متابعة وتنظيم الشؤون المالية",
                        image = R.drawable.ustadhpro_finance,
                        onClick = onFinanceClick
                    )

                    SectionCard(
                        number = "03",
                        title = "الحماية",
                        description = "حماية التطبيق وإعدادات الأمان",
                        image = R.drawable.ustadhpro_security,
                        onClick = onSecurityClick
                    )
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
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Navy, DeepBlue, RoyalBlue)
                )
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(
                    id = R.drawable.ustadhpro_logo
                ),
                contentDescription = "شعار UstadhPro",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp),
                contentScale = ContentScale.Fit
            )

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
        elevation = CardDefaults.cardElevation(
            defaultElevation = 7.dp
        )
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
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Navy, RoyalBlue)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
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
                painter = painterResource(id = image),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(17.dp)),
                contentScale = ContentScale.Fit
            )

            Spacer(Modifier.height(10.dp))

            Text(
                description,
                modifier = Modifier.fillMaxWidth(),
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Navy,
                    contentColor = Color.White
                )
            ) {
                Text(
                    "دخول إلى القسم  ‹",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
