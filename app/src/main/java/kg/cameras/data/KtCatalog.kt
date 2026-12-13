package kg.cameras.data

/**
 * Переводы названий и привязка к регионам для камер Кыргызтелекома.
 * Ключ — идентификатор потока (часть URL: .../live/camera25.m3u8 → "camera25").
 * Если Кыргызтелеком добавит новую камеру, она всё равно появится в приложении
 * с русским названием из API и в разделе «Другие».
 */
object KtCatalog {

    data class Meta(val ru: String, val ky: String, val en: String, val region: Region)

    val known: Map<String, Meta> = mapOf(
        "camera25" to Meta("Бишкек, площадь Ала-Тоо", "Бишкек, Ала-Тоо аянты", "Bishkek, Ala-Too Square", Region.BISHKEK),
        "camera27" to Meta("Площадь Ала-Тоо", "Ала-Тоо аянты", "Ala-Too Square", Region.BISHKEK),
        "camera24" to Meta("Бишкек", "Бишкек", "Bishkek", Region.BISHKEK),
        "camera28" to Meta("Бишкек, панорама", "Бишкек, панорама", "Bishkek panorama", Region.BISHKEK),
        "camera33" to Meta("Бишкек, Совмин", "Бишкек, Совмин", "Bishkek, Sovmin", Region.BISHKEK),
        "camera35" to Meta("Кыргызтелеком, центр (поворотная)", "Кыргызтелеком, борбор (айлануучу)", "Kyrgyztelecom centre (PTZ)", Region.BISHKEK),
        "camera41" to Meta("Ала-Арча", "Ала-Арча", "Ala-Archa", Region.CHUY),
        "camera37" to Meta("Боом", "Боом", "Boom Gorge", Region.CHUY),
        "camera36" to Meta("Бурана", "Бурана", "Burana Tower", Region.CHUY),
        "camera26" to Meta("Воронцовка", "Воронцовка", "Vorontsovka", Region.CHUY),
        "camera42" to Meta("Бостери", "Бостери", "Bosteri", Region.ISSYK_KUL),
        "camera16" to Meta("Балыкчы, пляж Green City", "Балыкчы, Green City пляжы", "Balykchy, Green City beach", Region.ISSYK_KUL),
        "camera39" to Meta("Каркыра (поворотная)", "Каркыра (айлануучу)", "Karkyra (PTZ)", Region.ISSYK_KUL),
        "camera21" to Meta("Тюп", "Түп", "Tyup", Region.ISSYK_KUL),
        "camera12" to Meta("Каракол", "Каракол", "Karakol", Region.ISSYK_KUL),
        "camera19" to Meta("Боконбаево", "Бөкөнбаев", "Bokonbaevo", Region.ISSYK_KUL),
        "camera13" to Meta("Кочкор", "Кочкор", "Kochkor", Region.NARYN),
        "camera14" to Meta("Нарын", "Нарын", "Naryn", Region.NARYN),
        "camera22" to Meta("Талас", "Талас", "Talas", Region.TALAS),
        "camera15" to Meta("Сулайман-Тоо", "Сулайман-Тоо", "Sulaiman-Too", Region.OSH),
        "camera23" to Meta("Ош", "Ош", "Osh", Region.OSH),
        "camera11" to Meta("Арсланбоб", "Арстанбап", "Arslanbob", Region.JALAL_ABAD),
        "camera18" to Meta("Баткен", "Баткен", "Batken", Region.BATKEN),
        "camera30" to Meta("Манас", "Манас", "Manas", Region.OTHER),
    )
}
