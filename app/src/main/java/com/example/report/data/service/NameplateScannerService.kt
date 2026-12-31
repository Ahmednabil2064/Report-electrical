package com.example.report.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "NameplateScanner"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIMENSION_PX = 1600

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ExtractedNameplate(
    val tag: String = "",
    val description: String = "",
    val make: String = "",
    val type: String = "",
    val serialNumber: String = "",
    val frame: String = "",
    val kw: String = "",
    val voltage: String = "",
    val amps: String = "",
    val rpm: String = "",
    val bearingDe: String = "",
    val bearingNde: String = "",
    val greaseType: String = "",
    val notes: String = "",
) {
    fun filledCount(): Int = listOf(
        tag, description, make, type, serialNumber, frame,
        kw, voltage, amps, rpm, bearingDe, bearingNde, greaseType, notes,
    ).count { it.isNotBlank() }
}

sealed interface NameplateScanState {
    data object Idle : NameplateScanState
    data class Scanning(val previewUri: Uri) : NameplateScanState
    data class Success(val previewUri: Uri, val data: ExtractedNameplate) : NameplateScanState
    data class Error(val previewUri: Uri?, val message: String) : NameplateScanState
}

class NameplateScannerService(private val context: Context) {

    private val nameplateSchema = Schema.obj(
        properties = mapOf(
            "tag" to Schema.string(description = "Equipment tag number or plant ID printed on plate or sticker, empty if absent"),
            "description" to Schema.string(description = "Concise motor description (e.g. '3-Phase Induction Motor'), empty if absent"),
            "make" to Schema.string(description = "Manufacturer / brand (e.g. ABB, Siemens, WEG, SEW), empty if absent"),
            "type" to Schema.string(description = "Motor model / type code (e.g. M3BP 225SMB 4), empty if absent"),
            "serialNumber" to Schema.string(description = "Serial number (S/N, No., Fabr. Nr.), empty if absent"),
            "frame" to Schema.string(description = "Frame size (e.g. 225M, 315S, 160L), empty if absent"),
            "kw" to Schema.string(description = "Rated power in kW as numeric value (e.g. 45 or 7.5). Convert HP to kW only if kW is missing. Empty if absent"),
            "voltage" to Schema.string(description = "Rated voltage in Volts (e.g. 400 or 380/660 or 400D/690Y), empty if absent"),
            "amps" to Schema.string(description = "Rated current in Amps (e.g. 82 or 14.5/8.4), empty if absent"),
            "rpm" to Schema.string(description = "Rated speed in RPM (e.g. 1480 or 2960), empty if absent"),
            "bearingDe" to Schema.string(description = "Drive End (DE / front) bearing code (e.g. 6313-2Z/C3), empty if absent"),
            "bearingNde" to Schema.string(description = "Non-Drive End (NDE / rear) bearing code (e.g. 6312-2Z/C3), empty if absent"),
            "greaseType" to Schema.string(description = "Specified grease type or lubrication spec if printed, empty if absent"),
            "notes" to Schema.string(description = "Other key nameplate ratings in one short line (e.g. Hz, IP, Ins. Cl., cos phi, Duty S1, Weight), empty if absent"),
        ),
        optionalProperties = listOf(
            "tag", "description", "make", "type", "serialNumber", "frame",
            "kw", "voltage", "amps", "rpm", "bearingDe", "bearingNde", "greaseType", "notes",
        ),
    )

    private val systemPrompt = content {
        text(
            "You are an expert industrial electrical engineer reading electric motor nameplates from field photos. " +
                "Extract only clearly visible values from the nameplate. " +
                "If a 50Hz/60Hz dual rating is shown, prefer the 50Hz line unless only 60Hz is listed (mention 60Hz in notes). " +
                "Strip unit suffixes from kw (e.g. '45' not '45 kW'), rpm (e.g. '1480' not '1480 rpm'), amps (e.g. '82'), and voltage (e.g. '400' or '400/690'). " +
                "Return empty strings for any unreadable or missing fields. Never guess or fabricate serial numbers or bearings."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = nameplateSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun scanNameplate(imageUri: Uri): ExtractedNameplate {
        val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(imageUri) }
        try {
            val prompt = content {
                image(bitmap)
                text(
                    "Read this electric motor nameplate image and extract all visible technical specifications into the JSON schema."
                )
            }
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                throw IllegalStateException("AI returned an empty response. Try a clearer, well-lit photo of the nameplate.")
            }
            return parseNameplateJson(jsonString)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Nameplate scan timed out after fallback attempt", e)
            throw IllegalStateException("Scan timed out. Check your connection and try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Nameplate scan failed", e)
            throw e
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun parseNameplateJson(rawJson: String): ExtractedNameplate {
        val json = JSONObject(rawJson)
        fun field(name: String): String =
            if (json.isNull(name)) "" else json.optString(name, "").trim()
        return ExtractedNameplate(
            tag = field("tag"),
            description = field("description"),
            make = field("make"),
            type = field("type"),
            serialNumber = field("serialNumber"),
            frame = field("frame"),
            kw = field("kw"),
            voltage = field("voltage"),
            amps = field("amps"),
            rpm = field("rpm"),
            bearingDe = field("bearingDe"),
            bearingNde = field("bearingNde"),
            greaseType = field("greaseType"),
            notes = field("notes"),
        )
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: throw IllegalArgumentException("Could not open the selected image.")

        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) {
            throw IllegalArgumentException("The selected file is not a valid image.")
        }

        var sampleSize = 1
        while (max(srcW / sampleSize, srcH / sampleSize) > MAX_IMAGE_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalArgumentException("Failed to decode the motor nameplate image.")

        val rotated = applyExifRotation(uri, decoded)
        val maxSide = max(rotated.width, rotated.height)
        if (maxSide <= MAX_IMAGE_DIMENSION_PX) {
            return rotated
        }
        val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxSide.toFloat()
        val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
        if (scaled !== rotated) {
            rotated.recycle()
        }
        return scaled
    }

    private fun applyExifRotation(uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) {
            bitmap.recycle()
        }
        return rotated
    }
}
