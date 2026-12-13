package com.example.solitaire.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface ReleaseCheckResult {
    data object Unconfigured : ReleaseCheckResult
    data object Checking : ReleaseCheckResult
    data class UpToDate(
        val latestVersion: String,
        val releasePageUrl: String,
    ) : ReleaseCheckResult

    data class UpdateAvailable(
        val latestVersion: String,
        val releaseTitle: String,
        val releaseNotes: String,
        val releasePageUrl: String,
        val apkDownloadUrl: String?,
    ) : ReleaseCheckResult

    data class Error(val message: String) : ReleaseCheckResult
}

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val body: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
)

object GitHubReleaseChecker {

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000

    /**
     * Normalizes inputs such as "owner/repo", "https://github.com/owner/repo",
     * or "https://github.com/owner/repo/releases" into "owner/repo".
     * Returns null when the input cannot form a valid GitHub repository slug.
     */
    fun normalizeRepoSlug(rawInput: String): String? {
        var cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return null

        cleaned = cleaned
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
        if (cleaned.startsWith("github.com/", ignoreCase = true)) {
            cleaned = cleaned.substringAfter("/")
        }
        cleaned = cleaned.trim('/')
        if (cleaned.endsWith(".git", ignoreCase = true)) {
            cleaned = cleaned.dropLast(4)
        }

        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null

        val owner = parts[0].trim()
        val repo = parts[1].trim()
        val validSegment = Regex("^[A-Za-z0-9_.-]+$")
        if (!validSegment.matches(owner) || !validSegment.matches(repo)) return null

        return "$owner/$repo"
    }

    fun releasesPageUrl(repoSlug: String): String =
        "https://github.com/$repoSlug/releases"

    suspend fun fetchLatestRelease(
        repoInput: String,
        currentVersionName: String,
        currentVersionCode: Int,
    ): ReleaseCheckResult = withContext(Dispatchers.IO) {
        val slug = normalizeRepoSlug(repoInput)
            ?: return@withContext ReleaseCheckResult.Error(
                "Enter a valid repository like owner/repo or a GitHub repository URL."
            )

        val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "SA-Solitaire-Android/$currentVersionName")
            }

            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val release = parseReleaseJson(body, slug)
                        ?: return@withContext ReleaseCheckResult.Error("Could not read release details from GitHub.")

                    if (isNewerRelease(release, currentVersionName, currentVersionCode)) {
                        ReleaseCheckResult.UpdateAvailable(
                            latestVersion = release.tagName.ifBlank { release.title.ifBlank { "Latest" } },
                            releaseTitle = release.title.ifBlank { release.tagName },
                            releaseNotes = release.body,
                            releasePageUrl = release.htmlUrl,
                            apkDownloadUrl = release.apkDownloadUrl,
                        )
                    } else {
                        ReleaseCheckResult.UpToDate(
                            latestVersion = release.tagName.ifBlank { currentVersionName },
                            releasePageUrl = release.htmlUrl,
                        )
                    }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    ReleaseCheckResult.Error(
                        "No published GitHub Releases found for $slug yet."
                    )
                }
                403, 429 -> {
                    ReleaseCheckResult.Error(
                        "GitHub rate limit reached. Try again shortly or open Releases directly."
                    )
                }
                else -> {
                    ReleaseCheckResult.Error("GitHub returned status $code.")
                }
            }
        } catch (_: IOException) {
            ReleaseCheckResult.Error("Unable to reach GitHub. Check your internet connection.")
        } catch (_: Exception) {
            ReleaseCheckResult.Error("Failed to check GitHub Releases.")
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parseReleaseJson(jsonText: String, repoSlug: String): GitHubReleaseInfo? {
        val obj = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        if (obj.optBoolean("draft", false)) return null

        val tagName = obj.optString("tag_name", "").trim()
        val title = obj.optString("name", "").trim()
        val body = obj.optString("body", "").trim()
        val htmlUrl = obj.optString("html_url", "").trim().ifEmpty { releasesPageUrl(repoSlug) }

        var apkUrl: String? = null
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "").trim()
                if (assetName.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotEmpty()) {
                    apkUrl = downloadUrl
                    break
                }
            }
        }

        return GitHubReleaseInfo(
            tagName = tagName,
            title = title,
            body = body,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
        )
    }

    internal fun isNewerRelease(
        release: GitHubReleaseInfo,
        currentVersionName: String,
        currentVersionCode: Int,
    ): Boolean {
        val remoteSegments = extractNumericSegments(release.tagName)
            ?: extractNumericSegments(release.title)
        val localSegments = extractNumericSegments(currentVersionName)

        if (remoteSegments != null && localSegments != null) {
            val cmp = compareSegments(remoteSegments, localSegments)
            if (cmp != 0) return cmp > 0
        }

        val remoteBuildCode = extractExplicitBuildCode(release.body)
            ?: extractExplicitBuildCode(release.title)
        if (remoteBuildCode != null) {
            return remoteBuildCode > currentVersionCode
        }

        return false
    }

    private fun extractNumericSegments(raw: String): List<Int>? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val match = Regex("""(\d+(?:\.\d+)*)""").find(trimmed) ?: return null
        val parts = match.groupValues[1].split('.').mapNotNull { it.toIntOrNull() }
        return parts.takeIf { it.isNotEmpty() }
    }

    private fun compareSegments(a: List<Int>, b: List<Int>): Int {
        val count = maxOf(a.size, b.size)
        for (i in 0 until count) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    private fun extractExplicitBuildCode(text: String): Int? {
        if (text.isBlank()) return null
        val match = Regex("""(?i)(?:versionCode|version_code|build)\s*[:=#]?\s*(\d+)""").find(text)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }
}
