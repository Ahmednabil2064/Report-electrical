package com.example.report.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale

@Serializable
data class FlowPageInfo(
    val page: Int,
    val sheetCode: String,
    val title: String,
    val titleAr: String = "",
)

@Serializable
data class FlowDocument(
    val id: String,
    val title: String,
    val subtitle: String,
    val assetPath: String,
    val pageCount: Int,
    val pages: List<FlowPageInfo> = emptyList(),
)

@Serializable
data class FlowTagLocation(
    val docId: String,
    val page: Int,
    val x: Float? = null,
    val y: Float? = null,
) {
    val hasPin: Boolean get() = x != null && y != null
}

@Serializable
data class FlowTagEntry(
    val tag: String,
    val inDb: Boolean = false,
    val locations: List<FlowTagLocation> = emptyList(),
)

@Serializable
data class FlowIndex(
    val documents: List<FlowDocument> = emptyList(),
    val tags: List<FlowTagEntry> = emptyList(),
)

data class FlowSearchResult(
    val tagEntry: FlowTagEntry,
    val location: FlowTagLocation,
    val document: FlowDocument,
    val pageInfo: FlowPageInfo?,
    val description: String,
)

data class FlowPinPoint(val x: Float, val y: Float)

/**
 * Loads the offline Flow Sheet index & PDF assets and renders pages sharply via
 * Android's built-in PdfRenderer with zero external or Google services.
 */
object FlowIndexService {
    private const val INDEX_ASSET = "flow/flow_index.json"
    private const val PREFS_NAME = "flow_custom_pins"
    private val json = Json { ignoreUnknownKeys = true }
    private val renderMutex = Mutex()

    @Volatile
    private var cachedIndex: FlowIndex? = null

    suspend fun loadIndex(context: Context): FlowIndex = withContext(Dispatchers.IO) {
        cachedIndex?.let { return@withContext it }
        val raw = context.assets.open(INDEX_ASSET).bufferedReader().use { it.readText() }
        val parsed = json.decodeFromString<FlowIndex>(raw)
        cachedIndex = parsed
        parsed
    }

    suspend fun ensurePdfFile(context: Context, doc: FlowDocument): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "flow_pdfs").apply { mkdirs() }
        val out = File(dir, "${doc.id}.pdf")
        if (!out.exists() || out.length() == 0L) {
            context.assets.open(doc.assetPath).use { input ->
                out.outputStream().use { output -> input.copyTo(output) }
            }
        }
        out
    }

    /**
     * Renders a single 1-indexed PDF page into a crisp white-backed ARGB_8888 Bitmap.
     * Protected by [renderMutex] because PdfRenderer allows only one open page at a time.
     */
    suspend fun renderPage(
        pdfFile: File,
        pageNumber: Int,
        targetLongSidePx: Int = 1800,
    ): Bitmap? = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            var page: PdfRenderer.Page? = null
            try {
                pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                val pageIndex = (pageNumber - 1).coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                page = renderer.openPage(pageIndex)
                val pw = page.width.coerceAtLeast(1)
                val ph = page.height.coerceAtLeast(1)
                val maxDim = maxOf(pw, ph).toFloat()
                val scale = (targetLongSidePx.toFloat() / maxDim).coerceIn(0.6f, 3.2f)
                val outW = (pw * scale).toInt().coerceAtLeast(1)
                val outH = (ph * scale).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            } catch (_: Throwable) {
                null
            } finally {
                try { page?.close() } catch (_: Exception) {}
                try { renderer?.close() } catch (_: Exception) {}
                try { pfd?.close() } catch (_: Exception) {}
            }
        }
    }

    private fun pinKey(docId: String, page: Int, tag: String): String =
        "${docId}_${page}_${tag.trim().uppercase(Locale.ROOT)}"

    fun loadAllCustomPins(context: Context): Map<String, FlowPinPoint> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val result = mutableMapOf<String, FlowPinPoint>()
        prefs.all.forEach { (key, value) ->
            val raw = value as? String ?: return@forEach
            val parts = raw.split(",")
            if (parts.size == 2) {
                val x = parts[0].toFloatOrNull()
                val y = parts[1].toFloatOrNull()
                if (x != null && y != null) {
                    result[key] = FlowPinPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
                }
            }
        }
        return result
    }

    fun saveCustomPin(context: Context, docId: String, page: Int, tag: String, x: Float, y: Float) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = pinKey(docId, page, tag)
        prefs.edit { putString(key, "${x.coerceIn(0f, 1f)},${y.coerceIn(0f, 1f)}") }
    }

    fun clearCustomPin(context: Context, docId: String, page: Int, tag: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { remove(pinKey(docId, page, tag)) }
    }

    fun resolvePin(
        docId: String,
        page: Int,
        tag: String,
        location: FlowTagLocation,
        customPins: Map<String, FlowPinPoint>,
    ): FlowPinPoint? {
        customPins[pinKey(docId, page, tag)]?.let { return it }
        return if (location.x != null && location.y != null) {
            FlowPinPoint(location.x, location.y)
        } else {
            null
        }
    }

    /** Strips trailing `.M01` / `.M02` consumer suffix to also match base equipment tags. */
    fun baseTagOf(tag: String): String {
        val idx = tag.uppercase(Locale.ROOT).indexOf(".M0")
        return if (idx > 0) tag.substring(0, idx) else tag
    }
}
