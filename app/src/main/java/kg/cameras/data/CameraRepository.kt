package kg.cameras.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class CameraRepository(private val context: Context) {

    data class LoadResult(val cameras: List<Camera>, val offline: Boolean)

    private val ktCache = File(context.filesDir, "kt_cameras.json")
    private val extraCache = File(context.filesDir, "extra_cameras.json")

    suspend fun load(): LoadResult = coroutineScope {
        val ktDeferred = async { loadKt() }
        val extraDeferred = async { loadExtras() }
        val (kt, offline) = ktDeferred.await()
        val extras = extraDeferred.await()
        val ids = kt.map { it.id }.toSet()
        LoadResult(kt + extras.filter { it.id !in ids }, offline)
    }

    /** Камеры Кыргызтелекома: сеть → сохранённая копия → встроенный список. */
    private suspend fun loadKt(): Pair<List<Camera>, Boolean> {
        try {
            val json = httpGet(KT_CAMERAS_API)
            val cameras = parseKt(json)
            if (cameras.isNotEmpty()) {
                runCatching { ktCache.writeText(json) }
                return cameras to false
            }
        } catch (_: Exception) {
            // перейдём к запасным вариантам
        }
        val cached = runCatching { parseKt(ktCache.readText()) }.getOrNull()
        if (!cached.isNullOrEmpty()) return cached to true
        return parseKt(readAsset("kt_cameras.json")) to true
    }

    /** Дополнительные камеры из JSON в репозитории (можно пополнять без обновления APK). */
    private suspend fun loadExtras(): List<Camera> {
        try {
            val json = httpGet(EXTRA_CAMERAS_URL)
            val cameras = parseExtras(json)
            runCatching { extraCache.writeText(json) }
            return cameras
        } catch (_: Exception) {
        }
        runCatching { return parseExtras(extraCache.readText()) }
        return runCatching { parseExtras(readAsset("extra_cameras.json")) }.getOrDefault(emptyList())
    }

    suspend fun weather(camera: Camera): Weather? {
        val key = camera.weatherKey ?: return null
        return runCatching {
            val o = JSONObject(httpGet("$KT_BASE/gen/cameras/weather?name=${encode(key)}"))
            Weather(
                temperature = o.getDouble("temperature"),
                description = o.optString("description").takeIf { it.isNotBlank() },
                iconUrl = o.optString("icon").takeIf { it.startsWith("http") },
            )
        }.getOrNull()
    }

    private fun parseKt(json: String): List<Camera> {
        val arr = JSONObject(json).getJSONArray("cameras")
        val result = ArrayList<Camera>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val name = o.optString("name").trim()
            val stream = o.optString("stream").trim()
            if (name.isEmpty() || !stream.startsWith("http")) continue
            val streamId = stream.substringAfterLast('/').substringBefore('.')
            val meta = KtCatalog.known[streamId]
            val names = if (meta != null) {
                mapOf("ru" to meta.ru, "ky" to meta.ky, "en" to meta.en)
            } else {
                mapOf("ru" to name)
            }
            result += Camera(
                id = "kt:$streamId",
                names = names,
                region = meta?.region ?: Region.OTHER,
                type = StreamType.HLS,
                url = stream,
                previewUrl = "$KT_BASE/gen/cameras/preview?name=${encode(name)}",
                weatherKey = name,
                sourceName = "Кыргызтелеком",
                sourceUrl = KT_BASE,
                order = o.optInt("order", i),
            )
        }
        return result.sortedBy { it.order }
    }

    private fun parseExtras(json: String): List<Camera> {
        val arr = JSONObject(json).optJSONArray("cameras") ?: return emptyList()
        val result = ArrayList<Camera>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val url = o.optString("url")
            val id = o.optString("id")
            if (id.isBlank() || !url.startsWith("http")) continue
            val namesObj = o.optJSONObject("names")
            val names = buildMap {
                namesObj?.keys()?.forEach { k -> put(k, namesObj.getString(k)) }
            }.ifEmpty { mapOf("ru" to id) }
            val type = if (o.optString("type").equals("image", ignoreCase = true)) StreamType.IMAGE else StreamType.HLS
            result += Camera(
                id = "extra:$id",
                names = names,
                region = Region.fromKey(o.optString("region")),
                type = type,
                url = url,
                previewUrl = o.optString("preview").takeIf { it.startsWith("http") }
                    ?: if (type == StreamType.IMAGE) url else null,
                weatherKey = null,
                sourceName = o.optString("source").ifBlank { "—" },
                sourceUrl = o.optString("sourceUrl"),
                refreshSeconds = o.optInt("refreshSeconds", 60).coerceAtLeast(5),
                order = 1000 + i,
            )
        }
        return result
    }

    private fun readAsset(name: String): String =
        context.assets.open(name).bufferedReader().use { it.readText() }

    companion object {
        const val KT_BASE = "https://online.kt.kg"
        const val KT_CAMERAS_API = "$KT_BASE/gen/cameras"
        const val EXTRA_CAMERAS_URL =
            "https://raw.githubusercontent.com/dr-kubat/kg-cameras/main/cameras/extra_cameras.json"
        const val USER_AGENT = "KgCameras/1.0 (Android)"
        const val REFERER = "https://online.kt.kg/"

        fun encode(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        suspend fun httpGet(url: String): String = withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.setRequestProperty("User-Agent", USER_AGENT)
                conn.setRequestProperty("Referer", REFERER)
                val code = conn.responseCode
                if (code !in 200..299) throw IOException("HTTP $code for $url")
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
