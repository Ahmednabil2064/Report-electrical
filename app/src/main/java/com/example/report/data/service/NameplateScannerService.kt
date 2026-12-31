package com.example.report.data.service

import android.graphics.Bitmap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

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
