package com.example.report.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.example.report.data.service.NameplateScanState
import com.example.report.ui.theme.AppColors
import java.io.File

fun createTempNameplatePhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "nameplate_scans").apply { mkdirs() }
    val photoFile = File(dir, "plate_${System.currentTimeMillis()}.jpg")
    val authority = "${context.packageName}.maintfileprovider"
    return FileProvider.getUriForFile(context, authority, photoFile)
}

@Composable
fun NameplateSourceDialog(
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.CameraAlt,
                contentDescription = null,
                tint = AppColors.Primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Scan Motor Nameplate",
                fontWeight = FontWeight.Bold,
                color = AppColors.TextDark,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Take a sharp, well-lit photo of the motor nameplate or pick an existing image. Key ratings will fill the form automatically for your review.",
                    fontSize = 13.sp,
                    color = AppColors.TextMuted,
                    lineHeight = 18.sp,
                )
                Button(
                    onClick = onTakePhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("nameplate_take_photo_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Take Photo with Camera", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("nameplate_pick_gallery_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AppColors.Border),
                ) {
                    Icon(
                        Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Choose from Gallery", color = AppColors.Primary, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun NameplateScanBanner(
    scanState: NameplateScanState,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onRetry: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = when (scanState) {
            is NameplateScanState.Idle -> AppColors.PrimarySoft
            is NameplateScanState.Scanning -> AppColors.SurfaceTint
            is NameplateScanState.Success -> AppColors.SuccessBg
            is NameplateScanState.Error -> AppColors.ErrorBg
        },
        animationSpec = tween(260),
        label = "nameplate_banner_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = when (scanState) {
            is NameplateScanState.Idle -> AppColors.Primary.copy(alpha = 0.22f)
            is NameplateScanState.Scanning -> AppColors.InfoBlue.copy(alpha = 0.35f)
            is NameplateScanState.Success -> AppColors.SuccessText.copy(alpha = 0.35f)
            is NameplateScanState.Error -> AppColors.ErrorText.copy(alpha = 0.35f)
        },
        animationSpec = tween(260),
        label = "nameplate_banner_border",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedContent(
                targetState = scanState,
                label = "nameplate_scan_state",
            ) { state ->
                when (state) {
                    is NameplateScanState.Idle -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = AppColors.Primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Fill from Motor Nameplate",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.Primary,
                                    )
                                    Text(
                                        text = "Camera or gallery photo extracts kW, V, A, RPM, Frame, S/N & bearings",
                                        fontSize = 10.5.sp,
                                        color = AppColors.TextMuted,
                                        lineHeight = 14.sp,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onTakePhoto,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dialog_scan_camera_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Camera", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onPickGallery,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dialog_scan_gallery_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.35f)),
                                ) {
                                    Icon(
                                        Icons.Outlined.PhotoLibrary,
                                        contentDescription = null,
                                        tint = AppColors.Primary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gallery", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Primary)
                                }
                            }
                        }
                    }

                    is NameplateScanState.Scanning -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                NameplateThumbnail(uri = state.previewUri)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = AppColors.InfoBlue,
                                        )
                                        Text(
                                            text = "Reading nameplate...",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.InfoBlue,
                                        )
                                    }
                                    Text(
                                        text = "Extracting motor ratings & bearing codes",
                                        fontSize = 10.5.sp,
                                        color = AppColors.TextMuted,
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = AppColors.InfoBlue,
                                trackColor = Color.White.copy(alpha = 0.65f),
                            )
                        }
                    }

                    is NameplateScanState.Success -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NameplateThumbnail(uri = state.previewUri)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = AppColors.SuccessText,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "${state.data.filledCount()} fields filled",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.SuccessText,
                                    )
                                }
                                Text(
                                    text = "Review all specs & add Tag/SAP before saving.",
                                    fontSize = 10.5.sp,
                                    color = AppColors.TextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = onTakePhoto,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dialog_rescan_camera_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AppColors.SuccessText.copy(alpha = 0.4f)),
                            ) {
                                Icon(
                                    Icons.Outlined.CameraAlt,
                                    contentDescription = "Retake nameplate photo",
                                    tint = AppColors.SuccessText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    is NameplateScanState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (state.previewUri != null) {
                                    NameplateThumbnail(uri = state.previewUri)
                                } else {
                                    Icon(
                                        Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = AppColors.ErrorText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Could not read nameplate",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.ErrorText,
                                    )
                                    Text(
                                        text = state.message,
                                        fontSize = 11.sp,
                                        color = AppColors.TextDark,
                                        lineHeight = 14.sp,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (state.previewUri != null) {
                                    Button(
                                        onClick = { onRetry(state.previewUri) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("dialog_scan_retry_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorText),
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onTakePhoto,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AppColors.ErrorText.copy(alpha = 0.4f)),
                                ) {
                                    Icon(
                                        Icons.Outlined.CameraAlt,
                                        contentDescription = null,
                                        tint = AppColors.ErrorText,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Retake", fontSize = 12.sp, color = AppColors.ErrorText, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NameplateThumbnail(uri: Uri) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = uri,
            contentDescription = "Captured motor nameplate preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(10.dp)),
        )
    }
}
