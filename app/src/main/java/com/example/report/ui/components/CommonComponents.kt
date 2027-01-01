package com.example.report.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.report.R
import com.example.report.data.model.Employee
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.WorkType
import com.example.report.data.service.PdfService
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily
import java.io.File
import java.util.Locale

private fun resolveHeaderAnimation(title: String): HeaderAnimationType {
    val t = title.lowercase(Locale.ROOT)
    return when {
        t.contains("lubricat") || t.contains("تشحيم") -> HeaderAnimationType.LUBRICATION
        t.contains("daily") || t.contains("report") && !t.contains("رئيسية") -> HeaderAnimationType.DAILY_REPORTS
        t.contains("vibration") || t.contains("اهتزاز") -> HeaderAnimationType.VIBRATION
        t.contains("insulat") || t.contains("عزل") -> HeaderAnimationType.INSULATION
        t.contains("thermal") || t.contains("حراري") -> HeaderAnimationType.THERMAL
        t.contains("map of motor") || t.contains("خارطة") -> HeaderAnimationType.MOTOR_MAP
        t.contains("flow") || t.contains("مخططات") -> HeaderAnimationType.FLOW
        t.contains("schedule") || t.contains("جدول") -> HeaderAnimationType.SCHEDULE
        t.contains("history") || t.contains("سجل") -> HeaderAnimationType.EQUIPMENT_HISTORY
        t.contains("evaluat") || t.contains("تقييم") -> HeaderAnimationType.EVALUATION
        t.contains("attend") || t.contains("حضور") -> HeaderAnimationType.ATTENDANCE
        t.contains("master") || t.contains("backup") || t.contains("بيانات") -> HeaderAnimationType.MASTER_DATA
        t.contains("تواصل") || t.contains("contact") -> HeaderAnimationType.CONTACT_TREE
        else -> HeaderAnimationType.HOME
    }
}

@Composable
fun BrandedTopBar(
    title: String,
    subtitle: String? = null,
    showLogo: Boolean = true,
    showHeroArt: Boolean = true,
    headerAnimation: HeaderAnimationType? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_industrial_1798318831704)
    } else {
        null
    }
    val resolvedAnim = headerAnimation ?: resolveHeaderAnimation(title)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(AppColors.PrimaryDeep, AppColors.Primary, Color(0xFF0E2A4A)),
                ),
            ),
    ) {
        if (showHeroArt) {
            AsyncImage(
                model = R.drawable.img_hero_industrial_1798318831704,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.16f),
            )
            // Expressive animated vector scene tailored to each screen
            ScreenHeaderAnimation(
                type = resolvedAnim,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                AppColors.PrimaryDeep.copy(alpha = 0.72f),
                                AppColors.PrimaryDeep.copy(alpha = 0.28f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showLogo) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .border(1.dp, AppColors.AccentBright.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.report_logo),
                            contentDescription = "REPORT Logo",
                            modifier = Modifier.size(34.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = AppColors.HeaderSub,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    actions()
                    val openDeveloper = LocalOpenDeveloperProfile.current
                    if (openDeveloper != null) {
                        IconButton(
                            onClick = openDeveloper,
                            modifier = Modifier.testTag("open_developer_profile_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, AppColors.AccentGold, CircleShape)
                                    .background(AppColors.PrimaryDeep),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.developer_ahmed_nabil),
                                    contentDescription = "بيانات مطور البرنامج",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape),
                                )
                            }
                        }
                    }
                }
            }

            if (bottomContent != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    content = bottomContent,
                )
            }

            // Crisp amber precision accent hairline along bottom of header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                AppColors.AccentBright,
                                AppColors.Accent.copy(alpha = 0.35f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
    }
}

@Composable
fun TopBarExportActions(
    onExportPdf: () -> Unit,
    onShareWhatsApp: () -> Unit,
    enabled: Boolean = true,
    pdfTestTag: String = "export_pdf_button",
    whatsappTestTag: String = "share_whatsapp_button",
) {
    val waInteraction = remember { MutableInteractionSource() }
    val pdfInteraction = remember { MutableInteractionSource() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onShareWhatsApp,
            enabled = enabled,
            interactionSource = waInteraction,
            modifier = Modifier
                .interactivePress(waInteraction, pressedScale = 0.9f)
                .testTag(whatsappTestTag),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.WhatsApp.copy(alpha = if (enabled) 0.88f else 0.28f))
                    .border(1.dp, Color.White.copy(alpha = if (enabled) 0.3f else 0.1f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Share PDF via WhatsApp",
                    tint = if (enabled) Color.White else Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        IconButton(
            onClick = onExportPdf,
            enabled = enabled,
            interactionSource = pdfInteraction,
            modifier = Modifier
                .interactivePress(pdfInteraction, pressedScale = 0.9f)
                .testTag(pdfTestTag),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = if (enabled) 0.16f else 0.06f))
                    .border(1.dp, Color.White.copy(alpha = if (enabled) 0.25f else 0.1f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = "Export PDF / Share",
                    tint = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    stripeColor: Color? = null,
    borderColor: Color = AppColors.Border,
    containerColor: Color = AppColors.Surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val animBorder by animateColorAsState(borderColor, tween(240), label = "card_border")
    val animContainer by animateColorAsState(containerColor, tween(240), label = "card_container")
    val animStripe by animateColorAsState(stripeColor ?: Color.Transparent, tween(240), label = "card_stripe")
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = animContainer,
        border = BorderStroke(1.dp, animBorder),
        shadowElevation = 1.dp,
    ) {
        if (stripeColor != null) {
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                Box(
                    modifier = Modifier
                        .width(4.5.dp)
                        .fillMaxHeight()
                        .background(animStripe),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    content = content,
                )
            }
        } else {
            Column(content = content)
        }
    }
}

@Composable
fun FormSectionHeader(
    step: String,
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AppColors.Primary)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(
                text = step,
                fontFamily = MonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.AccentGold,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppColors.Primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Reusable on-demand animated accordion panel designed to reduce screen clutter.
 * Displays a crisp header with icon, title, live summary subtitle, optional completion
 * badge, and spring-animated expand/collapse transition. Supports auto-collapse when
 * controlled by a single active-panel key in the parent screen.
 */
@Composable
fun AccordionSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    step: String? = null,
    accentColor: Color = AppColors.Primary,
    badgeText: String? = null,
    isComplete: Boolean = false,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "accordion_chevron",
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) accentColor.copy(alpha = 0.55f) else AppColors.Border,
        animationSpec = tween(220),
        label = "accordion_border",
    )
    val headerBg by animateColorAsState(
        targetValue = if (expanded) accentColor.copy(alpha = 0.06f) else AppColors.Surface,
        animationSpec = tween(220),
        label = "accordion_header_bg",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Surface,
        border = BorderStroke(if (expanded) 1.3.dp else 1.dp, borderColor),
        shadowElevation = if (expanded) 2.5.dp else 0.75.dp,
    ) {
        Column {
            // Tappable header row (>= 56.dp height for effortless touch precision)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (expanded) accentColor else accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (expanded) Color.White else accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!step.isNullOrBlank()) {
                            Text(
                                text = step,
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(accentColor.copy(alpha = 0.12f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (expanded) AppColors.PrimaryDeep else AppColors.TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isComplete) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "مكتمل",
                                tint = AppColors.SuccessText,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = if (expanded) accentColor.copy(alpha = 0.9f) else AppColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!badgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = badgeText,
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "إخفاء $title" else "عرض $title",
                    tint = if (expanded) accentColor else AppColors.TextMuted,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronAngle),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.82f, stiffness = 360f)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = accentColor.copy(alpha = 0.16f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

@Composable
fun TagChip(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppColors.Primary,
    containerColor: Color = color.copy(alpha = 0.09f),
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(containerColor)
            .border(1.dp, color.copy(alpha = 0.22f), RoundedCornerShape(7.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontFamily = MonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CircularGauge(
    progress: Float,
    label: String,
    centerText: String,
    modifier: Modifier = Modifier,
    color: Color = AppColors.Primary,
    trackColor: Color = AppColors.BorderSubtle,
    labelColor: Color = AppColors.TextMuted,
    centerTextColor: Color = AppColors.TextDark,
    ringSize: Dp = 62.dp,
    strokeWidth: Dp = 6.dp,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "gauge_progress",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(ringSize)) {
                val stroke = strokeWidth.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Text(
                text = centerText,
                fontFamily = DisplayFontFamily,
                fontSize = (ringSize.value * 0.24f).sp,
                fontWeight = FontWeight.Bold,
                color = centerTextColor,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun WorkTypeBadge(
    workType: WorkType,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(workType.color.copy(alpha = 0.11f))
            .border(1.dp, workType.color.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
            .padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 5.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = workType.icon,
            contentDescription = workType.labelEn,
            tint = workType.color,
            modifier = Modifier.size(if (compact) 12.5.dp else 15.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (compact) workType.shortEn else workType.labelEn,
            fontSize = if (compact) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = workType.color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = AppColors.Primary,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
        shadowElevation = 0.5.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(color.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = AppColors.TextMuted,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                fontFamily = DisplayFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    showIllustration: Boolean = true,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_maintenance_1798318830935)
    } else {
        null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showIllustration) {
                AsyncImage(
                    model = R.drawable.img_empty_maintenance_1798318830935,
                    contentDescription = title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(14.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AppColors.PrimarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextDark,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = AppColors.TextMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipmentPickerSheet(
    equipmentList: List<EquipmentItem>,
    highlightedTags: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onSelect: (EquipmentItem) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var filterReported by remember { mutableStateOf(false) }

    val filtered = remember(equipmentList, query, filterReported, highlightedTags) {
        val q = query.trim().lowercase(Locale.ROOT)
        equipmentList.filter { item ->
            if (filterReported && !highlightedTags.contains(item.tag.lowercase(Locale.ROOT))) {
                false
            } else if (q.isEmpty()) {
                true
            } else {
                item.tag.lowercase(Locale.ROOT).contains(q) ||
                    item.description.lowercase(Locale.ROOT).contains(q) ||
                    item.make.lowercase(Locale.ROOT).contains(q) ||
                    item.bearingDe.lowercase(Locale.ROOT).contains(q) ||
                    item.serialNumber.lowercase(Locale.ROOT).contains(q) ||
                    item.sapCode.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppColors.Surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Select Equipment Tag",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.PrimaryDeep,
                    )
                    TagChip(text = "${filtered.size} tags")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("equipment_picker_search"),
                    placeholder = { Text("Search by Tag (e.g. 1111AF1.M01) or Name...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search", tint = AppColors.Primary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.SurfaceMuted,
                        unfocusedContainerColor = AppColors.SurfaceMuted,
                        unfocusedBorderColor = AppColors.Border,
                    ),
                )
                if (highlightedTags.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FilterChip(
                        selected = filterReported,
                        onClick = { filterReported = !filterReported },
                        label = { Text("Has reports (${highlightedTags.size})", fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.AccentSoft,
                            selectedLabelColor = AppColors.WarningText,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = AppColors.BorderSubtle)
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("No matching equipment found.", color = AppColors.TextMuted)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.tag }) { item ->
                        val hasRep = highlightedTags.contains(item.tag.lowercase(Locale.ROOT))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item) }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TagChip(text = item.tag)
                                    if (hasRep) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "● Logged",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.Accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(AppColors.AccentSoft)
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.description,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.quickSpecSummary.isNotBlank()) {
                                    Text(
                                        text = item.quickSpecSummary,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.5.sp,
                                        color = AppColors.TextMuted,
                                    )
                                }
                                val idMeta = listOfNotNull(
                                    item.serialNumber.takeIf { it.isNotBlank() }?.let { "S/N: $it" },
                                    item.sapCode.takeIf { it.isNotBlank() }?.let { "SAP: $it" },
                                ).joinToString(" • ")
                                if (idMeta.isNotBlank()) {
                                    Text(
                                        text = idMeta,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.PrimaryLight,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = AppColors.TextMuted,
                            )
                        }
                        HorizontalDivider(color = AppColors.BorderSubtle)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeePickerSheet(
    employees: List<Employee>,
    onDismiss: () -> Unit,
    onSelect: (Employee) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filtered = remember(employees, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        employees.filter { emp ->
            q.isEmpty() ||
                emp.codeNo.lowercase(Locale.ROOT).contains(q) ||
                emp.sapNo.lowercase(Locale.ROOT).contains(q) ||
                emp.name.lowercase(Locale.ROOT).contains(q) ||
                emp.jobTitle.lowercase(Locale.ROOT).contains(q) ||
                emp.area.lowercase(Locale.ROOT).contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppColors.Surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Select Employee",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.PrimaryDeep,
                    )
                    TagChip(text = "${filtered.size} staff")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_picker_search"),
                    placeholder = { Text("Search by Code, SAP No., Name or Area...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search", tint = AppColors.Primary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.SurfaceMuted,
                        unfocusedContainerColor = AppColors.SurfaceMuted,
                        unfocusedBorderColor = AppColors.Border,
                    ),
                )
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = AppColors.BorderSubtle)
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.codeNo }) { emp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(emp) }
                            .padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppColors.PrimarySoft)
                                .border(1.dp, AppColors.Primary.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emp.codeNo,
                                fontFamily = MonoFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.Primary,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = emp.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = AppColors.TextDark,
                            )
                            val sub = listOfNotNull(
                                emp.jobTitle.takeIf { it.isNotBlank() },
                                emp.sapNo.takeIf { it.isNotBlank() }?.let { "SAP: $it" },
                                emp.area.takeIf { it.isNotBlank() },
                            ).joinToString(" • ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    fontSize = 11.5.sp,
                                    color = AppColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = AppColors.TextMuted,
                        )
                    }
                    HorizontalDivider(color = AppColors.BorderSubtle)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfActionsSheet(
    pdfFile: File,
    title: String,
    shareMessage: String,
    pdfService: PdfService,
    onDismiss: () -> Unit,
    onNoViewer: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppColors.SurfaceMuted)
                    .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFDC2626).copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PictureAsPdf,
                        contentDescription = "PDF",
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextDark,
                    )
                    Text(
                        text = pdfFile.name,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = AppColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            val waSheetInteraction = remember { MutableInteractionSource() }
            val shareSheetInteraction = remember { MutableInteractionSource() }
            val openSheetInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    onDismiss()
                    pdfService.sharePdfToWhatsApp(pdfFile, shareMessage)
                },
                interactionSource = waSheetInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .interactivePress(waSheetInteraction)
                    .testTag("pdf_share_whatsapp_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.WhatsApp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Send PDF via WhatsApp", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            OutlinedButton(
                onClick = {
                    onDismiss()
                    pdfService.shareFileGeneric(pdfFile, "application/pdf", shareMessage, title)
                },
                interactionSource = shareSheetInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .interactivePress(shareSheetInteraction)
                    .testTag("pdf_share_generic_button"),
                border = BorderStroke(1.dp, AppColors.Primary),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                Spacer(Modifier.width(8.dp))
                Text("Share PDF (Email / Drive / Other)", color = AppColors.Primary, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = {
                    onDismiss()
                    if (!pdfService.openPdf(pdfFile)) {
                        onNoViewer()
                    }
                },
                interactionSource = openSheetInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .interactivePress(openSheetInteraction)
                    .testTag("pdf_open_button"),
            ) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open / Preview PDF", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
