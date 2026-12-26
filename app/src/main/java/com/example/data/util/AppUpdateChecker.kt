package com.example.data.util

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class AppUpdateStatus {
    object Idle : AppUpdateStatus()
    object Checking : AppUpdateStatus()
    data class UpToDate(val currentVersion: String) : AppUpdateStatus()
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseTitle: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val releasePageUrl: String
    ) : AppUpdateStatus()
    data class CheckFailed(
        val currentVersion: String,
        val message: String
    ) : AppUpdateStatus()
}

object AppUpdateChecker {

    const val REPO_OWNER = "learnwithtechshourya-code"
    const val REPO_NAME = "My-new-app"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val ALL_RELEASES_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=1"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    suspend fun checkForUpdates(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): AppUpdateStatus = withContext(Dispatchers.IO) {
        try {
            val releaseJson = fetchLatestReleaseJson()
                ?: return@withContext AppUpdateStatus.UpToDate(currentVersion)

            val rawTag = releaseJson.optString("tag_name", "").trim()
            val releaseTitle = releaseJson.optString("name", "").trim()
            val versionCandidate = when {
                extractNumericVersionParts(rawTag).isNotEmpty() -> rawTag
                extractNumericVersionParts(releaseTitle).isNotEmpty() -> releaseTitle
                else -> rawTag
            }
            if (versionCandidate.isBlank() || !isNewerVersion(versionCandidate, currentVersion)) {
                return@withContext AppUpdateStatus.UpToDate(normalizeDisplayVersion(currentVersion))
            }

            val releasePageUrl = releaseJson.optString("html_url", RELEASES_PAGE_URL)
                .ifBlank { RELEASES_PAGE_URL }
            val resolvedTitle = releaseTitle.ifBlank { "WinISO Hub $versionCandidate" }
            val releaseNotes = releaseJson.optString("body", "").trim()
            val downloadUrl = pickAndroidAssetUrl(releaseJson.optJSONArray("assets")) ?: releasePageUrl

            AppUpdateStatus.UpdateAvailable(
                currentVersion = normalizeDisplayVersion(currentVersion),
                latestVersion = normalizeDisplayVersion(versionCandidate),
                releaseTitle = resolvedTitle,
                releaseNotes = releaseNotes,
                downloadUrl = downloadUrl,
                releasePageUrl = releasePageUrl
            )
        } catch (e: Exception) {
            AppUpdateStatus.CheckFailed(
                currentVersion = normalizeDisplayVersion(currentVersion),
                message = e.localizedMessage ?: "Unable to check GitHub Releases."
            )
        }
    }

    private fun fetchLatestReleaseJson(): JSONObject? {
        val latest = executeJsonGet(LATEST_RELEASE_API)
        if (latest != null && latest.startsWith("{")) {
            val obj = JSONObject(latest)
            if (obj.has("tag_name")) return obj
        }

        val all = executeJsonGet(ALL_RELEASES_API)
        if (all != null && all.startsWith("[")) {
            val arr = JSONArray(all)
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                if (!item.optBoolean("draft", false) && item.optString("tag_name").isNotBlank()) {
                    return item
                }
            }
        }
        return null
    }

    private fun executeJsonGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "WinISOHub-Android/${BuildConfig.VERSION_NAME}")
            .build()
        return client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string()?.trim() else null
        }
    }

    private fun pickAndroidAssetUrl(assets: JSONArray?): String? {
        if (assets == null) return null
        var aabUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").lowercase()
            val url = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() } ?: continue
            if (name.endsWith(".apk")) return url
            if (name.endsWith(".aab") && aabUrl == null) aabUrl = url
        }
        return aabUrl
    }

    fun normalizeDisplayVersion(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
    }

    fun extractNumericVersionParts(version: String): List<Int> {
        val match = Regex("""\d+(?:\.\d+)*""").find(version.trim()) ?: return emptyList()
        return match.value.split(".").mapNotNull { it.toIntOrNull() }
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = extractNumericVersionParts(remoteTag)
        val currentParts = extractNumericVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
