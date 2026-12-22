
package com.ustadhpro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection

private val Navy = Color(0xFF101B35)
private val RoyalBlue = Color(0xFF2455A4)
private val Gold = Color(0xFFD6B568)
private val PageBg = Color(0xFFF3F5FA)

@Composable
fun UstadhHome(
    onGroupsClick: () -> Unit = {},
    onStudentsClick: () -> Unit = {},
    onFinanceClick: () -> Unit = {}
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = PageBg,
            bottomBar = {
                NavigationBar(containerColor = Navy) {
                    NavigationBarItem(
                        selected = true,
                        onClick = {},
                        icon = { Icon(Icons.Default.School, null) },
                        label = { Text("الرئيسية") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold,
                            selectedTextColor = Gold,
                            unselectedIconColor = Color.LightGray,
                            unselectedTextColor = Color.LightGray,
                            indicatorColor = RoyalBlue
                        )
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onGroupsClick,
                        icon = { Icon(Icons.Default.Groups, null) },
                        label = { Text("الأفواج") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onStudentsClick,
                        icon = { Icon(Icons.Default.Person, null) },
                        label = { Text("التلاميذ") }
                    )
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Header()

                Text(
                    "لوحة التحكم",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                Text(
                    "إدارة تعليمية ومالية في مكان واحد",
                    fontSize = 13.sp,
                    color = Color.Gray
                )

                FeatureCard(
                    title = "الأفواج الجماعية",
                    subtitle = "إدارة المؤسسات والأفواج والحصص",
                    icon = { Icon(Icons.Default.Groups, null, tint = Gold, modifier = Modifier.size(30.dp)) },
                    onClick = onGroupsClick
                )

                FeatureCard(
                    title = "الدروس الفردية",
                    subtitle = "قائمة التلاميذ ومتابعة الحصص",
                    icon = { Icon(Icons.Default.Person, null, tint = Gold, modifier = Modifier.size(30.dp)) },
                    onClick = onStudentsClick
                )

                FeatureCard(
                    title = "الإدارة المالية",
                    subtitle = "التقارير والإحصائيات والمداخيل",
                    icon = { Icon(Icons.Default.AccountBalance, null, tint = Gold, modifier = Modifier.size(30.dp)) },
                    onClick = onFinanceClick
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    "USTADHPRO  •  طريقك نحو تنظيم أفضل",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(Navy, RoyalBlue)),
                RoundedCornerShape(24.dp)
            )
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("مرحباً بك في", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            Text("UstadhPro", color = Gold, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text("فضاؤك الذكي لإدارة التعليم", color = Color.White, fontSize = 12.sp)
        }
        Icon(
            Icons.Default.School,
            contentDescription = null,
            tint = Gold,
            modifier = Modifier.size(52.dp)
        )
    }
}

@Composable
private fun FeatureCard(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(Navy, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Navy, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(5.dp))
                Text(subtitle, color = Color.Gray, fontSize = 12.sp)
            }
            Text("‹", color = Gold, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
    }
}
