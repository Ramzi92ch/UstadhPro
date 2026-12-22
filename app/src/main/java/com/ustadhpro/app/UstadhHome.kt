
package com.ustadhpro.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF071A42)
private val DeepBlue = Color(0xFF092D68)
private val RoyalBlue = Color(0xFF1761B5)
private val Gold = Color(0xFFFFD36B)
private val LightGold = Color(0xFFFFE8AD)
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
                        icon = { Text("⌂", fontSize = 27.sp) },
                        label = { Text("الرئيسية") },
                        colors = premiumNavColors()
                    )

                    NavigationBarItem(
                        selected = searchOpen,
                        onClick = { searchOpen = true },
                        icon = { Text("⌕", fontSize = 28.sp) },
                        label = { Text("البحث") },
                        colors = premiumNavColors()
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = onSecurityClick,
                        icon = { Text("⚙", fontSize = 23.sp) },
                        label = { Text("الإعدادات") },
                        colors = premiumNavColors()
                    )
                }
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                PremiumLogo()

                if (searchOpen) {
                    Text(
                        "البحث المختصر",
                        modifier = Modifier.fillMaxWidth(),
                        color = Ink,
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
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(30.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Navy, DeepBlue, Navy)
                                    )
                                )
                                .padding(horizontal = 25.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("★", color = Gold, fontSize = 17.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "الأقسام الرئيسية",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("★", color = Gold, fontSize = 17.sp)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(390.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PremiumSectionCard(
                            modifier = Modifier.weight(1f),
                            number = "01",
                            title = "إدارة المؤسسات",
                            description = "تنظيم وإدارة المؤسسات التعليمية",
                            kind = 1,
                            onClick = onGroupsClick
                        )

                        PremiumSectionCard(
                            modifier = Modifier.weight(1f),
                            number = "02",
                            title = "الإدارة المالية",
                            description = "متابعة وتنظيم الشؤون المالية",
                            kind = 2,
                            onClick = onFinanceClick
                        )

                        PremiumSectionCard(
                            modifier = Modifier.weight(1f),
                            number = "03",
                            title = "الحماية",
                            description = "حماية التطبيق وإعدادات الأمان",
                            kind = 3,
                            onClick = onSecurityClick
                        )
                    }

                    AcademicDecoration()
                }

                Text(
                    "USTADHPRO  •  SMART EDUCATION MANAGEMENT",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    color = Muted,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun premiumNavColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = Gold,
        selectedTextColor = Gold,
        unselectedIconColor = Color.LightGray,
        unselectedTextColor = Color.LightGray,
        indicatorColor = DeepBlue
    )

@Composable
private fun PremiumLogo() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF06132F),
                        Color(0xFF0B3474),
                        Color(0xFF071A42)
                    )
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // الزخارف الذهبية
            drawLine(
                Gold,
                Offset(0f, h * 0.83f),
                Offset(w, h * 0.83f),
                strokeWidth = 5f
            )

            drawLine(
                LightGold.copy(alpha = 0.7f),
                Offset(0f, h * 0.87f),
                Offset(w, h * 0.87f),
                strokeWidth = 2f
            )

            // الإطار الداخلي
            drawRoundRect(
                color = Gold.copy(alpha = 0.8f),
                topLeft = Offset(7f, 7f),
                size = Size(w - 14f, h - 14f),
                cornerRadius = CornerRadius(28f),
                style = Stroke(width = 2f)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("∑", color = LightGold, fontSize = 30.sp)
            Text("π", color = Color.White, fontSize = 26.sp)
            Text("√", color = LightGold, fontSize = 30.sp)
            Text("∞", color = Color.White, fontSize = 26.sp)
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                "✦  الكتاب والمعرفة  ✦",
                color = LightGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Ustadh",
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Pro",
                    color = Gold,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Text(
                "إدارة ذكية • تنظيم أفضل • نجاح مستمر",
                color = LightGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            "✦",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 15.dp),
            color = Gold,
            fontSize = 18.sp
        )
    }
}

@Composable
private fun PremiumSectionCard(
    modifier: Modifier,
    number: String,
    title: String,
    description: String,
    kind: Int,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 6.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White, Color(0xFFF5F2EA))
                    )
                )
                .padding(horizontal = 5.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(39.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(RoyalBlue, Navy)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        number,
                        color = Gold,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFDCEBFF),
                                Color(0xFFF7F9FF)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                SectionIllustration(kind)
            }

            Spacer(Modifier.height(7.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFFE6A0),
                                Gold,
                                Color(0xFFFFE6A0)
                            )
                        ),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(vertical = 7.dp, horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    title,
                    color = Navy,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }

            Spacer(Modifier.height(7.dp))

            Text(
                description,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                color = Ink,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )

            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(39.dp),
                shape = RoundedCornerShape(25.dp),
                contentPadding = PaddingValues(2.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Navy,
                    contentColor = Color.White
                )
            ) {
                Text(
                    "دخول  ‹",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SectionIllustration(kind: Int) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(5.dp)
    ) {
        val w = size.width
        val h = size.height

        // خلفية مضيئة
        drawCircle(
            color = RoyalBlue.copy(alpha = 0.09f),
            radius = w * 0.43f,
            center = Offset(w / 2, h / 2)
        )

        when (kind) {
            1 -> {
                // مبنى المؤسسة
                val buildingLeft = w * 0.17f
                val buildingTop = h * 0.32f
                val buildingWidth = w * 0.66f
                val buildingHeight = h * 0.42f

                drawRoundRect(
                    color = Color(0xFFB6C8E2),
                    topLeft = Offset(buildingLeft, buildingTop),
                    size = Size(buildingWidth, buildingHeight),
                    cornerRadius = CornerRadius(7f)
                )

                drawRoundRect(
                    color = Color(0xFF174D91),
                    topLeft = Offset(
                        buildingLeft + 5f,
                        buildingTop + 5f
                    ),
                    size = Size(
                        buildingWidth - 10f,
                        buildingHeight - 10f
                    ),
                    cornerRadius = CornerRadius(5f)
                )

                // السقف
                val roof = Path().apply {
                    moveTo(w * 0.10f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.90f, h * 0.34f)
                    close()
                }
                drawPath(roof, Gold)

                // النوافذ
                for (row in 0..1) {
                    for (col in 0..2) {
                        drawRoundRect(
                            color = LightGold,
                            topLeft = Offset(
                                w * (0.25f + col * 0.19f),
                                h * (0.43f + row * 0.13f)
                            ),
                            size = Size(w * 0.10f, h * 0.085f),
                            cornerRadius = CornerRadius(3f)
                        )
                    }
                }

                // الباب
                drawRoundRect(
                    color = Gold,
                    topLeft = Offset(w * 0.43f, h * 0.62f),
                    size = Size(w * 0.14f, h * 0.12f),
                    cornerRadius = CornerRadius(5f)
                )

                drawCircle(
                    color = Navy,
                    radius = 3f,
                    center = Offset(w * 0.54f, h * 0.68f)
                )

                // كتاب أمام المبنى
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.25f, h * 0.79f),
                    size = Size(w * 0.50f, h * 0.08f),
                    cornerRadius = CornerRadius(5f)
                )
                drawLine(
                    RoyalBlue,
                    Offset(w * 0.50f, h * 0.79f),
                    Offset(w * 0.50f, h * 0.87f),
                    strokeWidth = 3f
                )
            }

            2 -> {
                // الآلة الحاسبة
                drawRoundRect(
                    color = Navy,
                    topLeft = Offset(w * 0.12f, h * 0.31f),
                    size = Size(w * 0.43f, h * 0.49f),
                    cornerRadius = CornerRadius(13f)
                )

                drawRoundRect(
                    color = Color(0xFFB9D8E8),
                    topLeft = Offset(w * 0.18f, h * 0.37f),
                    size = Size(w * 0.31f, h * 0.11f),
                    cornerRadius = CornerRadius(5f)
                )

                for (row in 0..2) {
                 for (col in 0..2) {
                        drawRoundRect(
                            color = Color(0xFF83A9D7),
                            topLeft = Offset(
                                w * (0.18f + col * 0.105f),
                                h * (0.54f + row * 0.075f)
                            ),
                            size = Size(w * 0.075f, h * 0.05f),
                            cornerRadius = CornerRadius(3f)
                        )
                    }
                }

                // القطع النقدية
                for (stack in 0..2) {
                    val x = w * (0.65f + stack * 0.10f)
                    val count = stack + 2

                    for (coin in 0 until count) {
                        val y = h * (0.78f - coin * 0.075f)
                        drawOval(
                            color = Color(0xFFB87918),
                            topLeft = Offset(x, y),
                            size = Size(w * 0.16f, h * 0.065f)
                        )
                        drawOval(
                            color = Gold,
                            topLeft = Offset(x, y - 3f),
                            size = Size(w * 0.16f, h * 0.065f),
                            style = Stroke(width = 2f)
                        )
                    }
                }

                // خط بياني
                val graph = Path().apply {
                    moveTo(w * 0.60f, h * 0.30f)
                    lineTo(w * 0.72f, h * 0.20f)
                    lineTo(w * 0.82f, h * 0.25f)
                    lineTo(w * 0.94f, h * 0.10f)
                }
                drawPath(
                    graph,
                    RoyalBlue,
                    style = Stroke(width = 5f)
                )
            }

            3 -> {
                // درع الحماية
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.85f, h * 0.25f)
                    lineTo(w * 0.80f, h * 0.58f)
                    quadraticTo(
                        w * 0.75f,
                        h * 0.78f,
                        w * 0.50f,
                        h * 0.90f
                    )
                    quadraticTo(
                        w * 0.25f,
                        h * 0.78f,
                        w * 0.20f,
                        h * 0.58f
                    )
                    lineTo(w * 0.15f, h * 0.25f)
                    close()
                }

                drawPath(shield, Navy)
                drawPath(
                    shield,
                    Gold,
                    style = Stroke(width = 5f)
                )

                // القفل
                drawRoundRect(
                    color = Gold,
                    topLeft = Offset(w * 0.34f, h * 0.49f),
                    size = Size(w * 0.32f, h * 0.24f),
                    cornerRadius = CornerRadius(9f)
                )

                drawArc(
                    color = LightGold,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.39f, h * 0.30f),
                    size = Size(w * 0.22f, h * 0.27f),
                    style = Stroke(width = 7f)
                )

                drawCircle(
                    color = Navy,
                    radius = w * 0.035f,
                    center = Offset(w * 0.50f, h * 0.59f)
                )

                drawRoundRect(
                    color = Navy,
                    topLeft = Offset(w * 0.485f, h * 0.59f),
                    size = Size(w * 0.03f, h * 0.07f),
                    cornerRadius = CornerRadius(3f)
                    )
            }
        }
    }
}

@Composable
private fun AcademicDecoration() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Navy, DeepBlue, Navy)
                )
            )
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("▤", color = Gold, fontSize = 32.sp)
        Text("✦", color = LightGold, fontSize = 20.sp)
        Text(
            "USTADHPRO",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp
        )
        Text("✦", color = LightGold, fontSize = 20.sp)
        Text("◎", color = Gold, fontSize = 32.sp)
    }
}
