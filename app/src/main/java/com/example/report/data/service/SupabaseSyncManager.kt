package com.example.report.data.service

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import com.example.report.BuildConfig
import com.example.report.data.db.AppDatabase
import com.example.report.data.repository.MaintenanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RemoteSnapshotInfo(
    val workspaceId: String,
    val backupVersion: Int,
    val appVersion: String,
    val hasZipArchive: Boolean,
    val recordSummary: String,
    val updatedAt: String,
)

data class LocalSyncMeta(
    val workspaceId: String,
    val lastSyncAt: String,
    val lastSyncSummary: String,
)

sealed interface SupabaseSyncResult {
    data class Success(val messageAr: String, val updatedAt: String = "", val summary: String = "") : SupabaseSyncResult
    data class Error(val messageAr: String) : SupabaseSyncResult
}

/**
 * Cloud backup & restore synchronization via Supabase (PostgREST + private Storage bucket).
 *
 * Security & privacy constraints:
 * - Zero Google services.
 * - Reads `SUPABASE_URL` and `SUPABASE_ANON_KEY` strictly from `BuildConfig` (configured via
 *   AI Studio Secrets panel / `.env`). Never hardcoded, never logged, never collected in UI inputs.
 * - Enforces HTTPS-only base URL and strict workspace ID allow-list validation.
 */
object SupabaseSyncManager {
    private const val PREFS_NAME = "supabase_sync_prefs"
    private const val KEY_WORKSPACE_ID = "workspace_id"
    private const val KEY_LAST_SYNC_AT = "last_sync_at"
    private const val KEY_LAST_SYNC_SUMMARY = "last_sync_summary"
    private const val DEFAULT_WORKSPACE = "plant-main"

    private const val TABLE_NAME = "app_sync_snapshots"
    private const val STORAGE_BUCKET = "report-backups"
    private const val MAX_JSON_FALLBACK_BYTES = 2_500_000
    private const val MAX_DOWNLOAD_BYTES = 80L * 1024L * 1024L

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000

    private val workspaceRegex = Regex("^[A-Za-z0-9_-]{3,48}$")
    private val json = Json { ignoreUnknownKeys = true }

    private fun sanitizedBaseUrl(): String? {
        val raw = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        if (raw.isEmpty() || !raw.startsWith("https://", ignoreCase = true)) return null
        val url = runCatching { URL(raw) }.getOrNull() ?: return null
        if (!url.protocol.equals("https", ignoreCase = true) || url.host.isNullOrBlank()) return null
        return "${url.protocol.lowercase(Locale.ROOT)}://${url.host}" +
            (if (url.port != -1) ":${url.port}" else "") +
            url.path.trimEnd('/')
    }

    private fun anonKey(): String = BuildConfig.SUPABASE_ANON_KEY.trim()

    fun isConfigured(): Boolean = sanitizedBaseUrl() != null && anonKey().isNotEmpty()

    fun isValidWorkspaceId(raw: String): Boolean = workspaceRegex.matches(raw.trim())

    fun getWorkspaceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_WORKSPACE_ID, DEFAULT_WORKSPACE).orEmpty().trim()
        return if (isValidWorkspaceId(saved)) saved else DEFAULT_WORKSPACE
    }

    fun setWorkspaceId(context: Context, raw: String): Boolean {
        val cleaned = raw.trim()
        if (!isValidWorkspaceId(cleaned)) return false
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_WORKSPACE_ID, cleaned)
        }
        return true
    }

    fun getLastSyncMeta(context: Context): LocalSyncMeta {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return LocalSyncMeta(
            workspaceId = getWorkspaceId(context),
            lastSyncAt = prefs.getString(KEY_LAST_SYNC_AT, "").orEmpty(),
            lastSyncSummary = prefs.getString(KEY_LAST_SYNC_SUMMARY, "").orEmpty(),
        )
    }

    private fun saveLastSyncMeta(context: Context, timestamp: String, summary: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_LAST_SYNC_AT, timestamp)
            putString(KEY_LAST_SYNC_SUMMARY, summary)
        }
    }

    private fun nowDisplayStamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

    private fun nowIsoUtc(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())

    private fun applyAuthHeaders(conn: HttpURLConnection, key: String) {
        conn.setRequestProperty("apikey", key)
        conn.setRequestProperty("Authorization", "Bearer $key")
        conn.setRequestProperty("User-Agent", "REPORT-Android/${BuildConfig.VERSION_NAME}")
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = READ_TIMEOUT_MS
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

    /**
     * Packages all Room tables, attachments, contact photos, and Flow pins into a full ZIP
     * via [FullZipBackupManager], uploads it to Supabase Storage, and upserts snapshot metadata.
     */
    suspend fun pushBackup(
        context: Context,
        db: AppDatabase,
    ): SupabaseSyncResult = withContext(Dispatchers.IO) {
        val baseUrl = sanitizedBaseUrl()
            ?: return@withContext SupabaseSyncResult.Error(
                "لم يتم إعداد SUPABASE_URL (HTTPS) بعد في لوحة Secrets."
            )
        val key = anonKey()
        if (key.isEmpty()) {
            return@withContext SupabaseSyncResult.Error(
                "لم يتم إعداد SUPABASE_ANON_KEY بعد في لوحة Secrets."
            )
        }
        val workspace = getWorkspaceId(context)
        if (!isValidWorkspaceId(workspace)) {
            return@withContext SupabaseSyncResult.Error(
                "معرّف مساحة العمل غير صالح (استخدم 3 إلى 48 حرفاً إنجليزياً أو أرقاماً أو - _)."
            )
        }

        var tempZip: File? = null
        try {
            tempZip = FullZipBackupManager.createBackupZipFile(context, db)
            val recordSummary = FullZipBackupManager.buildQuickSummaryText(db)
            val extractedJson = FullZipBackupManager.extractBackupJsonFromZip(tempZip) ?: "{}"

            // 1. Upload full ZIP archive to Supabase private Storage bucket
            val encodedWs = urlEncode(workspace)
            val storageUrl = "$baseUrl/storage/v1/object/$STORAGE_BUCKET/$encodedWs/latest_backup.zip"
            val zipUploaded = uploadZipArchive(storageUrl, key, tempZip)

            val jsonBytesSize = extractedJson.toByteArray(Charsets.UTF_8).size
            val payloadToStore = when {
                !zipUploaded -> extractedJson
                jsonBytesSize <= MAX_JSON_FALLBACK_BYTES -> extractedJson
                else -> "{}"
            }

            if (!zipUploaded && jsonBytesSize > MAX_JSON_FALLBACK_BYTES * 2) {
                return@withContext SupabaseSyncResult.Error(
                    "تعذر رفع ملف ZIP إلى Supabase Storage وحجم البيانات كبير جداً للحفظ المباشر."
                )
            }

            // 2. Upsert snapshot metadata row via PostgREST
            val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(60)
            val nowIso = nowIsoUtc()
            val bodyJson = buildJsonObject {
                put("workspace_id", workspace)
                put("backup_version", 3)
                put("app_version", BuildConfig.VERSION_NAME)
                put("device_label", deviceLabel)
                put("has_zip_archive", zipUploaded)
                put("payload_json", payloadToStore)
                put("record_summary", recordSummary)
                put("updated_at", nowIso)
            }.toString()

            val restUrl = "$baseUrl/rest/v1/$TABLE_NAME?on_conflict=workspace_id"
            val conn = (URL(restUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                applyAuthHeaders(this, key)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
            }
            try {
                BufferedOutputStream(conn.outputStream).use { out ->
                    out.write(bodyJson.toByteArray(Charsets.UTF_8))
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext SupabaseSyncResult.Error(httpErrorArabic(code, "رفع البيانات"))
                }
            } finally {
                conn.disconnect()
            }

            val stamp = nowDisplayStamp()
            val modeNote = if (zipUploaded) "ZIP كامل مع الصور" else "لقطة بيانات JSON"
            val finalSummary = "$recordSummary ($modeNote)"
            saveLastSyncMeta(context, stamp, finalSummary)

            SupabaseSyncResult.Success(
                messageAr = "تمت المزامنة والرفع إلى Supabase بنجاح ($modeNote).",
                updatedAt = stamp,
                summary = finalSummary,
            )
        } catch (_: Exception) {
            SupabaseSyncResult.Error("تعذر الاتصال بـ Supabase. تحقق من الإنترنت وإعدادات المشروع.")
        } finally {
            runCatching { tempZip?.delete() }
        }
    }

    /** Queries remote snapshot metadata without restoring local data. */
    suspend fun fetchRemoteStatus(context: Context): RemoteSnapshotInfo? = withContext(Dispatchers.IO) {
        val baseUrl = sanitizedBaseUrl() ?: return@withContext null
        val key = anonKey()
        if (key.isEmpty()) return@withContext null
        val workspace = getWorkspaceId(context)
        if (!isValidWorkspaceId(workspace)) return@withContext null

        val encodedWs = urlEncode(workspace)
        val url = "$baseUrl/rest/v1/$TABLE_NAME?workspace_id=eq.$encodedWs" +
            "&select=workspace_id,backup_version,app_version,has_zip_archive,record_summary,updated_at&limit=1"
        val conn = runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull() ?: return@withContext null
        try {
            conn.requestMethod = "GET"
            applyAuthHeaders(conn, key)
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode !in 200..299) return@withContext null
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = json.parseToJsonElement(text).jsonArray
            val row = arr.firstOrNull()?.jsonObject ?: return@withContext null
            RemoteSnapshotInfo(
                workspaceId = row["workspace_id"]?.jsonPrimitive?.content ?: workspace,
                backupVersion = row["backup_version"]?.jsonPrimitive?.intOrNull ?: 3,
                appVersion = row["app_version"]?.jsonPrimitive?.content.orEmpty(),
                hasZipArchive = row["has_zip_archive"]?.jsonPrimitive?.booleanOrNull ?: false,
                recordSummary = row["record_summary"]?.jsonPrimitive?.content.orEmpty(),
                updatedAt = row["updated_at"]?.jsonPrimitive?.content.orEmpty(),
            )
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Pulls the latest cloud snapshot from Supabase for the active workspace ID and restores
     * all tables, photos, Flow pins, and 7:45 AM reminders (preferring ZIP, falling back to JSON).
     */
    suspend fun pullLatestBackup(
        context: Context,
        db: AppDatabase,
        repository: MaintenanceRepository,
    ): SupabaseSyncResult = withContext(Dispatchers.IO) {
        val baseUrl = sanitizedBaseUrl()
            ?: return@withContext SupabaseSyncResult.Error(
                "لم يتم إعداد SUPABASE_URL (HTTPS) بعد في لوحة Secrets."
            )
        val key = anonKey()
        if (key.isEmpty()) {
            return@withContext SupabaseSyncResult.Error(
                "لم يتم إعداد SUPABASE_ANON_KEY بعد في لوحة Secrets."
            )
        }
        val workspace = getWorkspaceId(context)
        if (!isValidWorkspaceId(workspace)) {
            return@withContext SupabaseSyncResult.Error("معرّف مساحة العمل غير صالح.")
        }

        val encodedWs = urlEncode(workspace)
        val queryUrl = "$baseUrl/rest/v1/$TABLE_NAME?workspace_id=eq.$encodedWs" +
            "&select=workspace_id,backup_version,app_version,has_zip_archive,payload_json,record_summary,updated_at&limit=1"

        var row: JsonObject? = null
        val metaConn = (URL(queryUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            applyAuthHeaders(this, key)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = metaConn.responseCode
            if (code !in 200..299) {
                return@withContext SupabaseSyncResult.Error(httpErrorArabic(code, "جلب بيانات المزامنة"))
            }
            val rawText = metaConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            row = json.parseToJsonElement(rawText).jsonArray.firstOrNull()?.jsonObject
        } catch (_: Exception) {
            return@withContext SupabaseSyncResult.Error("تعذر الاتصال بـ Supabase أثناء جلب النسخة.")
        } finally {
            metaConn.disconnect()
        }

        if (row == null) {
            return@withContext SupabaseSyncResult.Error(
                "لا توجد نسخة مرفوعة بعد لمعرّف مساحة العمل \"$workspace\"."
            )
        }

        val hasZip = row["has_zip_archive"]?.jsonPrimitive?.booleanOrNull ?: false
        val payloadJson = row["payload_json"]?.jsonPrimitive?.content.orEmpty()

        var tempZip: File? = null
        try {
            val summary = if (hasZip) {
                val storageUrl = "$baseUrl/storage/v1/object/$STORAGE_BUCKET/$encodedWs/latest_backup.zip"
                val downloaded = downloadZipArchive(context, storageUrl, key)
                if (downloaded != null) {
                    tempZip = downloaded
                    FullZipBackupManager.restoreFromZipFile(context, db, repository, downloaded)
                } else if (payloadJson.length > 10 && payloadJson != "{}") {
                    FullZipBackupManager.restoreFromJsonSnapshot(context, db, repository, payloadJson)
                } else {
                    return@withContext SupabaseSyncResult.Error("تعذر تنزيل أرشيف ZIP من Supabase Storage.")
                }
            } else if (payloadJson.length > 10 && payloadJson != "{}") {
                FullZipBackupManager.restoreFromJsonSnapshot(context, db, repository, payloadJson)
            } else {
                return@withContext SupabaseSyncResult.Error("النسخة السحابية فارغة ولا تحتوي على بيانات.")
            }

            val stamp = nowDisplayStamp()
            val textSummary = summary.toArabicSummary()
            saveLastSyncMeta(context, stamp, textSummary)

            SupabaseSyncResult.Success(
                messageAr = textSummary,
                updatedAt = stamp,
                summary = textSummary,
            )
        } catch (_: Exception) {
            SupabaseSyncResult.Error("فشلت استعادة البيانات السحابية. تأكد من سلامة النسخة على Supabase.")
        } finally {
            runCatching { tempZip?.delete() }
        }
    }

    private fun uploadZipArchive(storageUrl: String, key: String, file: File): Boolean {
        val conn = runCatching { URL(storageUrl).openConnection() as HttpURLConnection }.getOrNull() ?: return false
        return try {
            conn.requestMethod = "PUT"
            conn.doOutput = true
            conn.setFixedLengthStreamingMode(file.length())
            applyAuthHeaders(conn, key)
            conn.setRequestProperty("Content-Type", "application/zip")
            conn.setRequestProperty("x-upsert", "true")
            file.inputStream().use { input ->
                BufferedOutputStream(conn.outputStream).use { out -> input.copyTo(out) }
            }
            conn.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadZipArchive(context: Context, storageUrl: String, key: String): File? {
        val conn = runCatching { URL(storageUrl).openConnection() as HttpURLConnection }.getOrNull() ?: return null
        val outDir = File(context.cacheDir, "supabase_sync").apply { mkdirs() }
        val outFile = File(outDir, "remote_latest.zip")
        return try {
            conn.requestMethod = "GET"
            applyAuthHeaders(conn, key)
            if (conn.responseCode !in 200..299) return null
            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(outFile).use { fos ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MAX_DOWNLOAD_BYTES) {
                            runCatching { outFile.delete() }
                            return null
                        }
                        fos.write(buffer, 0, read)
                    }
                }
            }
            if (outFile.exists() && outFile.length() > 4L) outFile else null
        } catch (_: Exception) {
            runCatching { outFile.delete() }
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun httpErrorArabic(code: Int, action: String): String = when (code) {
        401, 403 -> "رفض Supabase الصلاحية أثناء $action (رمز $code). راجع سياسات RLS والمفتاح."
        404 -> "الجدول أو المجلد غير موجود في Supabase (رمز 404). نفّذ ملف supabase_schema.sql أولاً."
        429 -> "تم تجاوز حد الطلبات مؤقتاً (رمز 429). حاول بعد قليل."
        else -> "فشل $action في Supabase (رمز HTTP $code)."
    }
}
