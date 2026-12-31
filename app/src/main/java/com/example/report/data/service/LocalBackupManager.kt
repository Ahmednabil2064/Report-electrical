package com.example.report.data.service

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import com.example.report.data.repository.MaintenanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "LocalBackupManager"
private const val PREFS_NAME = "report_local_backup_prefs"
private const val KEY_AUTO_ENABLED = "auto_backup_enabled"
private const val KEY_TREE_URI = "custom_tree_uri"
private const val KEY_LAST_AT = "last_backup_at"
private const val KEY_LAST_LOCATION = "last_backup_location"
private const val KEY_LAST_SIZE = "last_backup_size_bytes"
private const val KEY_LAST_ERROR = "last_backup_error"

const val BACKUP_DIR_NAME = "REPORT_Electrical_Backups"
const val AUTO_BACKUP_FILE_NAME = "REPORT_AutoBackup.json"

data class LocalBackupStatus(
    val autoEnabled: Boolean = true,
    val lastBackupAt: String = "",
    val lastLocation: String = "",
    val lastSizeBytes: Long = 0L,
    val customFolderUri: String = "",
    val lastError: String = "",
)

data class BackupWriteResult(
    val success: Boolean,
    val location: String,
    val sizeBytes: Long = 0L,
    val error: String = "",
)

class LocalBackupManager(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getStatus(): LocalBackupStatus = LocalBackupStatus(
        autoEnabled = prefs.getBoolean(KEY_AUTO_ENABLED, true),
        lastBackupAt = prefs.getString(KEY_LAST_AT, "").orEmpty(),
        lastLocation = prefs.getString(KEY_LAST_LOCATION, "").orEmpty(),
        lastSizeBytes = prefs.getLong(KEY_LAST_SIZE, 0L),
        customFolderUri = prefs.getString(KEY_TREE_URI, "").orEmpty(),
        lastError = prefs.getString(KEY_LAST_ERROR, "").orEmpty(),
    )

    fun setAutoEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ENABLED, enabled).apply()
    }

    fun setCustomFolderUri(uri: Uri?) {
        prefs.edit().putString(KEY_TREE_URI, uri?.toString().orEmpty()).apply()
    }

    suspend fun writeBackupToDevice(rawJson: String, fileName: String = AUTO_BACKUP_FILE_NAME): BackupWriteResult =
        withContext(Dispatchers.IO) {
            val bytes = rawJson.toByteArray(Charsets.UTF_8)
            val customUriStr = prefs.getString(KEY_TREE_URI, "").orEmpty()

            // 1. If user chose a custom persistent folder via SAF, write there first (survives uninstall).
            if (customUriStr.isNotBlank()) {
                val safResult = writeToSafTree(Uri.parse(customUriStr), fileName, bytes)
                if (safResult.success) {
                    recordSuccess(safResult.location, bytes.size.toLong())
                    return@withContext safResult
                }
                Log.w(TAG, "SAF backup failed (${safResult.error}); falling back to Downloads.")
            }

            // 2. Android 10+ (API 29+): Write to public Downloads/REPORT_Electrical_Backups via zero-permission MediaStore.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val msResult = writeToDownloadsMediaStore(fileName, bytes)
                if (msResult.success) {
                    recordSuccess(msResult.location, bytes.size.toLong())
                    return@withContext msResult
                }
                recordError(msResult.error)
                return@withContext msResult
            }

            // 3. Android 7–9 (API 24–28): Fallback to app external files directory (no WRITE_EXTERNAL_STORAGE needed).
            val fallbackResult = writeToAppExternalBackup(fileName, bytes)
            if (fallbackResult.success) {
                recordSuccess(fallbackResult.location, bytes.size.toLong())
            } else {
                recordError(fallbackResult.error)
            }
            fallbackResult
        }

    suspend fun writeBackupToUri(targetUri: Uri, rawJson: String): BackupWriteResult =
        withContext(Dispatchers.IO) {
            try {
                val bytes = rawJson.toByteArray(Charsets.UTF_8)
                context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: return@withContext BackupWriteResult(false, "", error = "Cannot open selected file.")
                val loc = targetUri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Selected file" } ?: "Selected file"
                recordSuccess(loc, bytes.size.toLong())
                BackupWriteResult(true, loc, bytes.size.toLong())
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Write failed"
                recordError(msg)
                BackupWriteResult(false, "", error = msg)
            }
        }

    suspend fun tryReadLatestDeviceBackup(): String? = withContext(Dispatchers.IO) {
        val customUriStr = prefs.getString(KEY_TREE_URI, "").orEmpty()
        if (customUriStr.isNotBlank()) {
            readFromSafTree(Uri.parse(customUriStr), AUTO_BACKUP_FILE_NAME)?.let { return@withContext it }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            readFromDownloadsMediaStore(AUTO_BACKUP_FILE_NAME)?.let { return@withContext it }
        }
        val extFile = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "$BACKUP_DIR_NAME/$AUTO_BACKUP_FILE_NAME")
        if (extFile.exists() && extFile.length() > 0) {
            return@withContext runCatching { extFile.readText(Charsets.UTF_8) }.getOrNull()
        }
        null
    }

    private fun writeToSafTree(treeUri: Uri, fileName: String, bytes: ByteArray): BackupWriteResult {
        return try {
            val resolver = context.contentResolver
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val existingUri = findChildDocument(treeUri, fileName)
            val targetUri = existingUri ?: DocumentsContract.createDocument(
                resolver,
                parentDocUri,
                "application/json",
                fileName,
            ) ?: return BackupWriteResult(false, "", error = "Could not create backup file in chosen folder.")
            resolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: return BackupWriteResult(false, "", error = "Could not open backup stream in chosen folder.")
            val folderLabel = treeDocId.substringAfter(':').ifBlank { "Chosen Folder" }
            BackupWriteResult(true, "$folderLabel/$fileName", bytes.size.toLong())
        } catch (e: Exception) {
            BackupWriteResult(false, "", error = e.localizedMessage ?: "SAF folder write failed")
        }
    }

    private fun readFromSafTree(treeUri: Uri, fileName: String): String? {
        return runCatching {
            val docUri = findChildDocument(treeUri, fileName) ?: return null
            context.contentResolver.openInputStream(docUri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
    }

    private fun findChildDocument(treeUri: Uri, targetName: String): Uri? {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        resolver.query(
            childrenUri,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                if (name == targetName) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                }
            }
        }
        return null
    }

    private fun writeToDownloadsMediaStore(fileName: String, bytes: ByteArray): BackupWriteResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return BackupWriteResult(false, "", error = "MediaStore Downloads requires Android 10+.")
        }
        return try {
            val resolver = context.contentResolver
            val relPath = "${Environment.DIRECTORY_DOWNLOADS}/$BACKUP_DIR_NAME/"
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI

            // Try to overwrite our existing file cleanly if we own it; otherwise delete/recreate.
            val existingUri = findDownloadsBackupUri(fileName)
            var targetUri: Uri? = null
            if (existingUri != null) {
                val overwrote = runCatching {
                    resolver.openOutputStream(existingUri, "wt")?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } != null
                }.getOrDefault(false)
                if (overwrote) {
                    targetUri = existingUri
                } else {
                    runCatching { resolver.delete(existingUri, null, null) }
                }
            }

            if (targetUri == null) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.RELATIVE_PATH, relPath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val inserted = resolver.insert(collection, values)
                    ?: return BackupWriteResult(false, "", error = "Could not create file in Downloads/$BACKUP_DIR_NAME.")
                resolver.openOutputStream(inserted, "wt")?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: run {
                    resolver.delete(inserted, null, null)
                    return BackupWriteResult(false, "", error = "Could not write to Downloads/$BACKUP_DIR_NAME.")
                }
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(inserted, done, null, null)
            }

            BackupWriteResult(true, "Downloads/$BACKUP_DIR_NAME/$fileName", bytes.size.toLong())
        } catch (e: Exception) {
            BackupWriteResult(false, "", error = e.localizedMessage ?: "Downloads backup failed")
        }
    }

    private fun readFromDownloadsMediaStore(fileName: String): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val uri = findDownloadsBackupUri(fileName) ?: return null
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
    }

    private fun findDownloadsBackupUri(fileName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val relPath = "${Environment.DIRECTORY_DOWNLOADS}/$BACKUP_DIR_NAME/"
        val selection = "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} = ?"
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.Downloads._ID),
            selection,
            arrayOf(fileName, relPath),
            "${MediaStore.Downloads.DATE_MODIFIED} DESC",
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(0)
                return Uri.withAppendedPath(collection, id.toString())
            }
        }
        return null
    }

    private fun writeToAppExternalBackup(fileName: String, bytes: ByteArray): BackupWriteResult {
        return try {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), BACKUP_DIR_NAME).apply { mkdirs() }
            val out = File(dir, fileName)
            out.writeBytes(bytes)
            BackupWriteResult(true, "Documents/$BACKUP_DIR_NAME/$fileName", bytes.size.toLong())
        } catch (e: Exception) {
            BackupWriteResult(false, "", error = e.localizedMessage ?: "Local backup failed")
        }
    }

    private fun recordSuccess(location: String, sizeBytes: Long) {
        prefs.edit()
            .putString(KEY_LAST_AT, MaintenanceRepository.nowShort())
            .putString(KEY_LAST_LOCATION, location)
            .putLong(KEY_LAST_SIZE, sizeBytes)
            .putString(KEY_LAST_ERROR, "")
            .apply()
    }

    private fun recordError(error: String) {
        prefs.edit().putString(KEY_LAST_ERROR, error).apply()
    }
}
