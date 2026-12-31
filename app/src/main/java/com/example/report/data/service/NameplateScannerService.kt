package com.example.report.data.service

import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * حالة مسح لوحة البيانات عند تعطيل Firebase.
 */
sealed class NameplateScanState {
    data object Idle : NameplateScanState()
    data class Loading(
        val previewUri: Uri? = null,
        val message: String? = null
    ) : NameplateScanState()
    data class Success(
        val data: String = "",
        val previewUri: Uri? = null,
        val message: String? = null
    ) : NameplateScanState()
    data class Error(
        val message: String = "خدمة المسح الذكي معطلة في هذا الإصدار.",
        val previewUri: Uri? = null,
        val data: String? = null
    ) : NameplateScanState()
}

/**
 * نسخة بديلة معطّلة لـ Firebase AI لتجاوز أخطاء الترجمة عند تعطيل خدمات Google.
 */
class NameplateScannerService {

    suspend fun scanNameplate(image: Bitmap): Result<String> {
        return Result.failure(
            IllegalStateException("خدمة المسح الذكي عبر Firebase معطلة في هذا الإصدار.")
        )
    }

    fun scanNameplateStream(image: Bitmap): Flow<String> {
        return flowOf("خدمة المسح الذكي عبر Firebase معطلة حالياً.")
    }
}
