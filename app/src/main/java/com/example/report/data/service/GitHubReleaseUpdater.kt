package com.example.report.data.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import com.example.report.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val publishedAt: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val isUpdateAvailable: Boolean,
) {
    val preferredOpenUrl: String
        get() = apkDownloadUrl.ifBlank { releasePageUrl }

    val formattedSizeMb: String
        get() = if (apkSizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", apkSizeBytes / (1024.0 * 1024.0))
        } else {
            ""
        }
}

sealed interface UpdateCheckResult {
    data class Available(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestTag: String, val release: GitHubReleaseInfo? = null) : UpdateCheckResult
    data class NotConfigured(val messageAr: String) : UpdateCheckResult
    data class Error(val messageAr: String) : UpdateCheckResult
}

/**
 * Checks public GitHub Releases for newer APK versions and opens verified release/download URLs
 * in the system browser (`Intent.ACTION_VIEW`) without `REQUEST_INSTALL_PACKAGES` or dynamic code loading.
 */
object GitHubReleaseUpdater {
    private const val PREFS_NAME = "github_updater_prefs"
    private const val KEY_REPO = "github_repo_override"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_CACHED_TAG = "cached_tag"
    private const val KEY_CACHED_TITLE = "cached_title"
    private const val KEY_CACHED_NOTES = "cached_notes"
    private const val KEY_CACHED_PUBLISHED = "cached_published"
    private const val KEY_CACHED_HTML_URL = "cached_html_url"
    private const val KEY_CACHED_APK_URL = "cached_apk_url"
    private const val KEY_CACHED_APK_SIZE = "cached_apk_size"

    private const val THROTTLE_INTERVAL_MS = 12L * 60L * 60L * 1000L // 12 hours
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000

    private val repoRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val json = Json { ignoreUnknownKeys = true }

    fun getCurrentVersionName(): String = BuildConfig.VERSION_NAME

    fun isValidRepo(raw: String): Boolean = repoRegex.matches(raw.trim())

    fun getConfiguredRepo(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_REPO, "").orEmpty().trim()
        if (isValidRepo(saved)) return saved
        val builtIn = BuildConfig.GITHUB_REPO.trim()
        return if (isValidRepo(builtIn)) builtIn else ""
    }

    fun setConfiguredRepo(context: Context, raw: String): Boolean {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                remove(KEY_REPO)
                remove(KEY_LAST_CHECK_MS)
            }
            return true
        }
        if (!isValidRepo(cleaned)) return false
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_REPO, cleaned)
            remove(KEY_LAST_CHECK_MS) // Allow immediate check after changing repo
        }
        return true
    }

    fun isTrustedGitHubUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://github.com/", ignoreCase = true) ||
            trimmed.startsWith("https://objects.githubusercontent.com/", ignoreCase = true)
    }

    /**
     * Checks `GET https://api.github.com/repos/{owner}/{repo}/releases/latest`.
     * When [force] is `false`, background checks are throttled to once every 12 hours using cached metadata.
     */
    suspend fun checkForUpdate(
        context: Context,
        repoOverride: String? = null,
        force: Boolean = false,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = (repoOverride?.trim().takeUnless { it.isNullOrEmpty() } ?: getConfiguredRepo(context)).trim()
        if (repo.isEmpty()) {
            return@withContext UpdateCheckResult.NotConfigured(
                "أدخل مستودع GitHub بصيغة owner/repo أو أضف GITHUB_REPO في لوحة Secrets."
            )
        }
        if (!isValidRepo(repo)) {
            return@withContext UpdateCheckResult.Error(
                "صيغة المستودع غير صحيحة. استخدم الصيغة: owner/repo"
            )
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nowMs = System.currentTimeMillis()
        if (!force) {
            val lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
            if (lastCheck > 0L && (nowMs - lastCheck) < THROTTLE_INTERVAL_MS) {
                val cached = loadCachedRelease(context)
                return@withContext if (cached != null && cached.isUpdateAvailable) {
                    UpdateCheckResult.Available(cached)
                } else {
                    UpdateCheckResult.UpToDate(
                        currentVersion = BuildConfig.VERSION_NAME,
                        latestTag = cached?.tagName.orEmpty(),
                        release = cached,
                    )
                }
            }
        }

        val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
        val conn = runCatching { URL(apiUrl).openConnection() as HttpURLConnection }.getOrNull()
            ?: return@withContext UpdateCheckResult.Error("تعذر فتح اتصال GitHub Releases.")

        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            conn.setRequestProperty("User-Agent", "REPORT-Android/${BuildConfig.VERSION_NAME}")

            val code = conn.responseCode
            when (code) {
                404 -> {
                    prefs.edit { putLong(KEY_LAST_CHECK_MS, nowMs) }
                    return@withContext UpdateCheckResult.Error(
                        "لم يتم العثور على إصدار منشور في $repo (تأكد أن المستودع عام وبه Release)."
                    )
                }
                403, 429 -> {
                    return@withContext UpdateCheckResult.Error(
                        "تم الوصول إلى حد طلبات GitHub API مؤقتاً. حاول لاحقاً."
                    )
                }
                !in 200..299 -> {
                    return@withContext UpdateCheckResult.Error("فشل التحقق من التحديثات (رمز HTTP $code).")
                }
            }

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = json.parseToJsonElement(body).jsonObject

            val tagName = root["tag_name"]?.jsonPrimitive?.content.orEmpty().trim()
            if (tagName.isEmpty()) {
                return@withContext UpdateCheckResult.Error("لم يحتوي الإصدار على رقم نسخة (tag_name).")
            }
            val title = root["name"]?.jsonPrimitive?.content.orEmpty().ifBlank { tagName }
            val notes = root["body"]?.jsonPrimitive?.content.orEmpty().take(1200)
            val publishedAt = root["published_at"]?.jsonPrimitive?.content.orEmpty().take(10)
            val rawHtmlUrl = root["html_url"]?.jsonPrimitive?.content.orEmpty()
            val htmlUrl = if (isTrustedGitHubUrl(rawHtmlUrl)) rawHtmlUrl else ""

            var apkUrl = ""
            var apkSize = 0L
            val assets = runCatching { root["assets"]?.jsonArray }.getOrNull()
            assets?.forEach { el ->
                val obj = runCatching { el.jsonObject }.getOrNull() ?: return@forEach
                val assetName = obj["name"]?.jsonPrimitive?.content.orEmpty()
                val dlUrl = obj["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
                if (assetName.endsWith(".apk", ignoreCase = true) && isTrustedGitHubUrl(dlUrl) && apkUrl.isEmpty()) {
                    apkUrl = dlUrl
                    apkSize = obj["size"]?.jsonPrimitive?.longOrNull ?: 0L
                }
            }

            val isNewer = isNewerVersion(remoteTag = tagName, currentVersion = BuildConfig.VERSION_NAME)
            val info = GitHubReleaseInfo(
                tagName = tagName,
                title = title,
                notes = notes,
                publishedAt = publishedAt,
                releasePageUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                isUpdateAvailable = isNewer && (apkUrl.isNotEmpty() || htmlUrl.isNotEmpty()),
            )
            saveCachedRelease(context, info, nowMs)

            if (info.isUpdateAvailable) {
                UpdateCheckResult.Available(info)
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = BuildConfig.VERSION_NAME,
                    latestTag = info.tagName,
                    release = info,
                )
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("تعذر الوصول إلى GitHub Releases. تحقق من اتصال الإنترنت.")
        } finally {
            conn.disconnect()
        }
    }

    /** Opens the verified GitHub APK download or release page in the user's browser. */
    fun openReleaseDownload(context: Context, release: GitHubReleaseInfo): Boolean {
        val target = release.preferredOpenUrl
        if (!isTrustedGitHubUrl(target)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun getCachedAvailableUpdate(context: Context): GitHubReleaseInfo? {
        val cached = loadCachedRelease(context) ?: return null
        return if (cached.isUpdateAvailable) cached else null
    }

    private fun saveCachedRelease(context: Context, info: GitHubReleaseInfo, checkedAtMs: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putLong(KEY_LAST_CHECK_MS, checkedAtMs)
            putString(KEY_CACHED_TAG, info.tagName)
            putString(KEY_CACHED_TITLE, info.title)
            putString(KEY_CACHED_NOTES, info.notes)
            putString(KEY_CACHED_PUBLISHED, info.publishedAt)
            putString(KEY_CACHED_HTML_URL, info.releasePageUrl)
            putString(KEY_CACHED_APK_URL, info.apkDownloadUrl)
            putLong(KEY_CACHED_APK_SIZE, info.apkSizeBytes)
        }
    }

    private fun loadCachedRelease(context: Context): GitHubReleaseInfo? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val tag = prefs.getString(KEY_CACHED_TAG, "").orEmpty()
        if (tag.isEmpty()) return null
        val htmlUrl = prefs.getString(KEY_CACHED_HTML_URL, "").orEmpty().takeIf { isTrustedGitHubUrl(it) }.orEmpty()
        val apkUrl = prefs.getString(KEY_CACHED_APK_URL, "").orEmpty().takeIf { isTrustedGitHubUrl(it) }.orEmpty()
        val isNewer = isNewerVersion(tag, BuildConfig.VERSION_NAME)
        return GitHubReleaseInfo(
            tagName = tag,
            title = prefs.getString(KEY_CACHED_TITLE, tag).orEmpty(),
            notes = prefs.getString(KEY_CACHED_NOTES, "").orEmpty(),
            publishedAt = prefs.getString(KEY_CACHED_PUBLISHED, "").orEmpty(),
            releasePageUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = prefs.getLong(KEY_CACHED_APK_SIZE, 0L),
            isUpdateAvailable = isNewer && (apkUrl.isNotEmpty() || htmlUrl.isNotEmpty()),
        )
    }

    /** Compares semantic versions cleanly (e.g. `v1.3.0` > `1.2.0`, strips leading `v` and suffixes). */
    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val r = parseSemver(remoteTag)
        val c = parseSemver(currentVersion)
        val maxLen = maxOf(r.size, c.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    private fun parseSemver(raw: String): List<Int> {
        val core = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return core.split('.')
            .map { part -> part.filter { it.isDigit() }.toIntOrNull() ?: 0 }
            .ifEmpty { listOf(0) }
    }
}
