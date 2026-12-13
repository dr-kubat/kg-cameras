package kg.cameras.data

import androidx.annotation.StringRes
import kg.cameras.R

/** Тип источника: живой HLS-поток или периодически обновляемый снимок (JPEG/PNG). */
enum class StreamType { HLS, IMAGE }

enum class Region(val key: String, @StringRes val title: Int) {
    BISHKEK("bishkek", R.string.region_bishkek),
    CHUY("chuy", R.string.region_chuy),
    ISSYK_KUL("issyk_kul", R.string.region_issyk_kul),
    NARYN("naryn", R.string.region_naryn),
    TALAS("talas", R.string.region_talas),
    OSH("osh", R.string.region_osh),
    JALAL_ABAD("jalal_abad", R.string.region_jalal_abad),
    BATKEN("batken", R.string.region_batken),
    OTHER("other", R.string.region_other);

    companion object {
        fun fromKey(key: String?): Region = entries.firstOrNull { it.key == key } ?: OTHER
    }
}

data class Camera(
    /** Уникальный идентификатор, например "kt:camera25". */
    val id: String,
    /** Название по языкам: "ru", "ky", "en". */
    val names: Map<String, String>,
    val region: Region,
    val type: StreamType,
    val url: String,
    val previewUrl: String?,
    /** Ключ для запроса погоды у API Кыргызтелекома (оригинальное имя камеры). */
    val weatherKey: String?,
    val sourceName: String,
    val sourceUrl: String,
    val refreshSeconds: Int = 60,
    val order: Int = 0,
    /** Заголовок Referer для запросов к потоку и превью. */
    val referer: String? = null,
) {
    fun displayName(lang: String): String =
        names[lang] ?: names["ru"] ?: names["en"] ?: names.values.firstOrNull() ?: id
}

data class Weather(
    val temperature: Double,
    val description: String?,
    val iconUrl: String?,
)
