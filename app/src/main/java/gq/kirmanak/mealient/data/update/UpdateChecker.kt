package gq.kirmanak.mealient.data.update

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import gq.kirmanak.mealient.logging.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

/**
 * Looks up the latest release of this fork on GitHub and reports it when it is
 * newer than the installed version.
 */
class UpdateChecker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logger: Logger,
) {

    // Not BuildConfig.VERSION_NAME: that constant is inlined and an incremental
    // build may keep the value of the previous version.
    private val installedVersion: String
        get() = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    suspend fun checkForUpdate(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    logger.w { "checkForUpdate: HTTP ${connection.responseCode}" }
                    return@runCatching null
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                logger.d { "checkForUpdate: installed $installedVersion, got ${body.length} chars" }
                parseRelease(body, installedVersion)
            } finally {
                connection.disconnect()
            }
        }.onFailure {
            logger.w(it) { "checkForUpdate: failed" }
        }.getOrNull()
    }

    companion object {
        private const val REPOSITORY = "flockinger/Mealient"
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/$REPOSITORY/releases/latest"
        private const val TIMEOUT_MS = 10_000

        internal fun parseRelease(json: String, installedVersion: String): UpdateInfo? {
            val release = JSONObject(json)
            if (release.optBoolean("draft") || release.optBoolean("prerelease")) return null
            val latestVersion = release.getString("tag_name").removePrefix("v")
            if (!isNewer(latestVersion, installedVersion)) return null
            val assets = release.optJSONArray("assets")
            var apkUrl: String? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.getString("name").endsWith(".apk")) {
                        apkUrl = asset.getString("browser_download_url")
                        break
                    }
                }
            }
            return UpdateInfo(
                version = latestVersion,
                installedVersion = installedVersion,
                downloadUrl = apkUrl ?: release.getString("html_url"),
            )
        }

        /** Compares the numeric part, e.g. "0.4.13-mealie3" > "0.4.12-mealie3". */
        internal fun isNewer(candidate: String, installed: String): Boolean {
            val a = numericParts(candidate) ?: return false
            val b = numericParts(installed) ?: return false
            for (i in 0 until maxOf(a.size, b.size)) {
                val x = a.getOrElse(i) { 0 }
                val y = b.getOrElse(i) { 0 }
                if (x != y) return x > y
            }
            return false
        }

        private fun numericParts(version: String): List<Int>? =
            Regex("""^v?(\d+(?:\.\d+)*)""").find(version)
                ?.groupValues?.get(1)?.split('.')?.map { it.toInt() }
    }
}

data class UpdateInfo(
    val version: String,
    val installedVersion: String,
    val downloadUrl: String,
)
