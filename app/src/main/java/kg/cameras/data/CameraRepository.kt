package kg.cameras.data

import android.content.Context
import android.text.Html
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
        val elcatDeferred = async { loadElcat() }
        val extraDeferred = async { loadExtras() }
        val (kt, ktOffline) = ktDeferred.await()
        val (elcat, elcatOffline) = elcatDeferred.await()
        val extras = extraDeferred.await()
        val main = kt + elcat
        val ids = main.map { it.id }.toSet()
        LoadResult(main + extras.filter { it.id !in ids }, ktOffline && elcatOffline)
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

    /** Камеры ElCat: разбираем страницу kg.camera, при ошибке — встроенный каталог. */
    private suspend fun loadElcat(): Pair<List<Camera>, Boolean> {
        try {
            val html = httpGet(ELCAT_PAGE, referer = ELCAT_REFERER)
            val cameras = parseElcat(html)
            if (cameras.isNotEmpty()) return cameras to false
        } catch (_: Exception) {
        }
        val fallback = ElcatCatalog.known.keys.mapIndexed { i, key ->
            elcatCamera(key, "$ELCAT_STREAMS/$key/index.m3u8", null, i)
        }
        return fallback to true
    }

    private fun parseElcat(html: String): List<Camera> {
        val tagRe = Regex("""<a\s[^>]*class="video-grid-item[^"]*"[^>]*>""")
        val attrRe = Regex("""data-([a-z]+)="([^"]*)"""")
        val titleRe = Regex("""class="video-title"[^>]*>([^<]*)<""")
        val result = ArrayList<Camera>()
        val seen = HashSet<String>()
        for ((i, m) in tagRe.findAll(html).withIndex()) {
            val attrs = attrRe.findAll(m.value).associate { it.groupValues[1] to it.groupValues[2] }
            val key = attrs["name"] ?: continue
            val src = attrs["src"] ?: continue
            if (!src.startsWith("https://") || attrs["alive"] == "0" || !seen.add(key)) continue
            val title = titleRe.find(html, m.range.last)?.groupValues?.get(1)
                ?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim() }
                ?.takeIf { it.isNotEmpty() }
            result += elcatCamera(key, src, title, i)
        }
        return result
    }

    private fun elcatCamera(key: String, src: String, ruTitle: String?, index: Int): Camera {
        val meta = ElcatCatalog.known[key]
        val names = if (meta != null) mapOf("ru" to meta.ru, "ky" to meta.ky, "en" to meta.en)
        else mapOf("ru" to (ruTitle ?: key))
        return Camera(
            id = "elcat:$key",
            names = names,
            region = meta?.region ?: Region.OTHER,
            type = StreamType.HLS,
            url = src,
            previewUrl = "$ELCAT_SITE/camera/${encode(key)}/preview.jpg",
            weatherKey = null,
            sourceName = "ElCat",
            sourceUrl = ELCAT_SITE,
            order = 500 + index,
            referer = ELCAT_REFERER,
        )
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
                referer = REFERER,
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
                referer = o.optString("referer").takeIf { it.startsWith("http") },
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
        const val ELCAT_SITE = "https://kg.camera"
        const val ELCAT_PAGE = "$ELCAT_SITE/ru"
        const val ELCAT_STREAMS = "https://webcam.elcat.kg"
        const val ELCAT_REFERER = "https://kg.camera/"
        const val USER_AGENT = "KgCameras/1.0 (Android)"
        const val REFERER = "https://online.kt.kg/"

        fun encode(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        suspend fun httpGet(url: String, referer: String = REFERER): String = withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.setRequestProperty("User-Agent", USER_AGENT)
                conn.setRequestProperty("Referer", referer)
                val code = conn.responseCode
                if (code !in 200..299) throw IOException("HTTP $code for $url")
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
