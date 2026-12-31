package com.example.report.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

fun createTempNameplatePhotoUri(context: Context): Uri {
    return Uri.EMPTY
}

@Composable
fun NameplateSourceDialog(
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onDismiss: () -> Unit,
) {
    // تمت إزالة ميزة Nameplate Scan نهائياً من نسخة APK
}

@Composable
fun NameplateScanBanner(
    scanState: Any? = null,
    onTakePhoto: () -> Unit = {},
    onPickGallery: () -> Unit = {},
    onRetry: (Uri) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // تمت إزالة ميزة Nameplate Scan نهائياً من نسخة APK
}
