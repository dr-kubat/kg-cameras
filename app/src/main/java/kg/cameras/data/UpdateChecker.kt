package kg.cameras.data

import kg.cameras.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Проверка обновлений через релиз "latest" на GitHub.
 * GitHub Actions пишет в описание релиза строку "versionCode: N".
 */
object UpdateChecker {

    data class UpdateInfo(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        val pageUrl: String,
    ) {
        val isNewer: Boolean get() = versionCode > BuildConfig.VERSION_CODE
    }

    val repoUrl: String get() = "https://github.com/${BuildConfig.GITHUB_REPO}"
    val releasesUrl: String get() = "$repoUrl/releases/latest"

    suspend fun check(): UpdateInfo = withContext(Dispatchers.IO) {
        val api = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/tags/latest"
        val conn = URL(api).openConnection() as HttpURLConnection
        val json = try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", CameraRepository.USER_AGENT)
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }

        val body = json.optString("body")
        val code = Regex("""versionCode:\s*(\d+)""").find(body)?.groupValues?.get(1)?.toIntOrNull()
            ?: throw IOException("versionCode not found")
        val name = Regex("""\d+\.\d+\.\d+""").find(json.optString("name"))?.value ?: "1.0.$code"

        var apk: String? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) {
                    apk = a.optString("browser_download_url")
                    break
                }
            }
        }
        val page = json.optString("html_url").ifBlank { releasesUrl }
        UpdateInfo(code, name, apk ?: page, page)
    }
}
