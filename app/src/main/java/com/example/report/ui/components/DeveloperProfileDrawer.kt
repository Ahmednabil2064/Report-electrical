package com.example.report.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.R
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.CairoFontFamily
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

val LocalOpenDeveloperProfile = staticCompositionLocalOf<(() -> Unit)?> { null }

private const val DEVELOPER_NAME = "Ahmed Nabil Mohammed"
private const val DEVELOPER_ROLE = "Electrical Maintenance Engineer"
private const val DEVELOPER_DEPT = "Electrical Department"
private const val DEVELOPER_PHONE = "775591505"

/**
 * Professional slide-in side panel showcasing the application developer's profile,
 * portrait photo, engineering role, department, and quick contact actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperProfileDrawer(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1800)
            copiedFeedback = false
        }
    }

    BackHandler(enabled = visible) {
        onDismiss()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Dimmed backdrop scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(200)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        // Slide-in side panel aligned to end
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(300, easing = FastOutSlowInEasing),
            ) + fadeIn(tween(220)),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(230, easing = FastOutSlowInEasing),
            ) + fadeOut(tween(180)),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.86f)
                    .widthIn(max = 350.dp)
                    .testTag("developer_profile_drawer"),
                color = AppColors.Background,
                shadowElevation = 18.dp,
                shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding(),
                ) {
                    // Hero Section — Industrial Navy Gradient + Circuit Wave Artwork
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        AppColors.PrimaryDeep,
                                        AppColors.Primary,
                                        Color(0xFF1A3A63),
                                    ),
                                ),
                            ),
                    ) {
                        // Subtle decorative circuit trace & sine wave
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            // Fine diagonal circuit grid lines
                            val lineColor = Color.White.copy(alpha = 0.05f)
                            for (i in 0..5) {
                                val y = h * (0.14f + i * 0.15f)
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }
                            // Golden subtle sine wave across mid-bottom
                            val wavePath = Path()
                            val amp = 10.dp.toPx()
                            val baseY = h * 0.86f
                            for (i in 0..48) {
                                val t = i / 48f
                                val x = w * t
                                val y = baseY + sin(t * 2f * PI.toFloat() * 2.5f) * amp
                                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                            }
                            drawPath(
                                path = wavePath,
                                color = AppColors.AccentBright.copy(alpha = 0.24f),
                                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                            )
                            // Accent circuit node dots
                            drawCircle(AppColors.AccentGold.copy(alpha = 0.35f), 4.dp.toPx(), Offset(w * 0.14f, h * 0.22f))
                            drawCircle(AppColors.AccentBright.copy(alpha = 0.3f), 3.dp.toPx(), Offset(w * 0.86f, h * 0.3f))
                            drawLine(
                                color = AppColors.AccentGold.copy(alpha = 0.16f),
                                start = Offset(w * 0.14f, h * 0.22f),
                                end = Offset(w * 0.3f, h * 0.22f),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Top row: badge + close button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Engineering,
                                        contentDescription = null,
                                        tint = AppColors.AccentGold,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "مطور البرنامج • Developer",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("close_developer_profile_button"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "إغلاق نافذة المطور",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Portrait avatar with double gold halo + verified badge
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(134.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, AppColors.AccentGold.copy(alpha = 0.45f), CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(120.dp)
                                        .clip(CircleShape)
                                        .border(3.dp, AppColors.AccentBright, CircleShape)
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(AppColors.Surface),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.developer_ahmed_nabil),
                                        contentDescription = DEVELOPER_NAME,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 6.dp, bottom = 6.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(AppColors.WhatsApp)
                                        .border(2.dp, AppColors.PrimaryDeep, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Outlined.Verified,
                                        contentDescription = "Verified Engineer",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = DEVELOPER_NAME,
                                fontFamily = DisplayFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(6.dp))

                            // Role pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(AppColors.AccentBright.copy(alpha = 0.2f))
                                    .border(1.dp, AppColors.AccentBright.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = DEVELOPER_ROLE,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.AccentGold,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            // Department pill
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White.copy(alpha = 0.11f))
                                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Bolt,
                                    contentDescription = null,
                                    tint = AppColors.AccentGold,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = DEVELOPER_DEPT,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.94f),
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                        }

                        // Amber precision hairline bottom edge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(AppColors.AccentBright, AppColors.AccentGold, AppColors.Accent),
                                    ),
                                ),
                        )
                    }

                    // Body Content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Direct Contact Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Border),
                            shadowElevation = 1.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(AppColors.PrimarySoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.PhoneInTalk,
                                            contentDescription = null,
                                            tint = AppColors.Primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "رمز اتصال",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.TextMuted,
                                        )
                                        Text(
                                            text = DEVELOPER_PHONE,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.PrimaryDeep,
                                            letterSpacing = 1.2.sp,
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Developer Contact", DEVELOPER_PHONE))
                                            copiedFeedback = true
                                            Toast.makeText(context, "تم نسخ رمز الاتصال: $DEVELOPER_PHONE", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (copiedFeedback) AppColors.SuccessBg else AppColors.PrimarySoft,
                                        border = BorderStroke(
                                            1.dp,
                                            if (copiedFeedback) AppColors.WhatsApp else AppColors.Border,
                                        ),
                                        modifier = Modifier.testTag("dev_copy_phone_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (copiedFeedback) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                                contentDescription = "نسخ رمز الاتصال",
                                                tint = if (copiedFeedback) AppColors.WhatsApp else AppColors.Primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (copiedFeedback) "تم النسخ" else "نسخ",
                                                fontFamily = CairoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (copiedFeedback) AppColors.WhatsApp else AppColors.Primary,
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$DEVELOPER_PHONE"))
                                            runCatching { context.startActivity(dialIntent) }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dev_call_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    ) {
                                        Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "اتصال",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$DEVELOPER_PHONE"))
                                            runCatching { context.startActivity(waIntent) }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dev_whatsapp_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.WhatsApp),
                                    ) {
                                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "واتساب",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }
                        }

                        // Department & Engineer Summary Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AppColors.AccentSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.Factory,
                                            contentDescription = null,
                                            tint = AppColors.Accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "REPORT • v1.2.0",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.PrimaryDeep,
                                        )
                                        Text(
                                            text = "National Cement Company (NCC)",
                                            fontSize = 11.sp,
                                            color = AppColors.TextMuted,
                                        )
                                    }
                                }

                                HorizontalDivider(color = AppColors.BorderSubtle)

                                Text(
                                    text = "تم تصميم وتطوير هذا النظام لإدارة تقارير الصيانة الكهربائية، فحص الاهتزازات ثلاثية المحاور، اختبارات العزل، التشحيم، ومتابعة جداول الصيانة الوقائية بدقة وكفاءة.",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp,
                                    color = AppColors.TextSecondary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(
                                        "Daily Log",
                                        "ISO 20816-3",
                                        "V / H / A Tri-Axial",
                                        "Insulation",
                                        "Lubrication",
                                        "PM Schedule",
                                        "PDF Reports",
                                    ).forEach { badge ->
                                        TagChip(text = badge, color = AppColors.Primary)
                                    }
                                }
                            }
                        }

                        // Dismiss footer button
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dev_drawer_done_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Text(
                                text = "إغلاق • Close",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryDeep,
                            )
                        }
                    }
                }
            }
        }
    }
}
