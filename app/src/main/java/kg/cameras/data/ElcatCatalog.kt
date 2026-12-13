package kg.cameras.data

/**
 * Камеры ElCat (сайт kg.camera, потоки на webcam.elcat.kg).
 * Ключ — имя камеры из адреса потока: webcam.elcat.kg/<имя>/index.m3u8.
 * Список на сайте загружается при каждом обновлении; этот каталог даёт переводы,
 * регионы и запасной список на случай, если kg.camera недоступен.
 */
object ElcatCatalog {

    data class Meta(val ru: String, val ky: String, val en: String, val region: Region)

    val known: LinkedHashMap<String, Meta> = linkedMapOf(
        "Bishkek_Ala-Too_Square" to Meta("Бишкек, площадь Ала-Тоо", "Бишкек шаары, Ала-Тоо аянты", "Bishkek, Ala-Too Square", Region.BISHKEK),
        "Panorama" to Meta("Бишкек, перекрёсток Чуй — Фучика", "Бишкек, Чүй — Фучика кесилиши", "Bishkek, Chui Ave / Fuchik St", Region.BISHKEK),
        "Too-Ashu_Tunnel_North" to Meta("Тоннель Тоо-Ашуу, северный въезд", "Төө-Ашуу туннели, түндүк кире бериши", "Too-Ashu Tunnel, north entrance", Region.CHUY),
        "Too-Ashu_Tunnel_South_25_11_2019" to Meta("Тоннель Тоо-Ашуу, южный въезд", "Төө-Ашуу туннели, түштүк кире бериши", "Too-Ashu Tunnel, south entrance", Region.CHUY),
        "Suusamyr" to Meta("Суусамыр, АЗС «Газпромнефть»", "Суусамыр, «Газпромнефть» МКС", "Suusamyr, Gazpromneft station", Region.CHUY),
        "AlaArchaPark" to Meta("Природный парк Ала-Арча", "«Ала-Арча» жаратылыш паркы", "Ala-Archa Natural Park", Region.CHUY),
        "Kemin" to Meta("Трасса Бишкек — Балыкчы, 101 км", "Бишкек — Балыкчы жолу, 101-км", "Bishkek–Balykchy road, km 101", Region.CHUY),
        "Karakol_LyzhBaza_cam1" to Meta("Горнолыжная база Каракол", "Каракол тоо лыжа базасы", "Karakol Ski Base", Region.ISSYK_KUL),
        "Karakol_Vezd_25_11_2019" to Meta("Въезд в Каракол", "Каракол шаарына кире бериш", "Entrance to Karakol", Region.ISSYK_KUL),
        "Balykchi" to Meta("Въезд в Балыкчы", "Балыкчы шаарына кире бериш", "Entrance to Balykchy", Region.ISSYK_KUL),
        "Cholpon-Ata_Center_07_03_2022" to Meta("Чолпон-Ата, центр", "Чолпон-Ата шаары, борбор", "Cholpon-Ata, centre", Region.ISSYK_KUL),
        "KarVen_4_Seasons" to Meta("KarVen 4 Seasons, Иссык-Куль", "KarVen 4 Seasons, Ысык-Көл", "KarVen Four Seasons, Issyk-Kul", Region.ISSYK_KUL),
        "Naryn" to Meta("Нарын, центральная площадь", "Нарын шаары, борбордук аянт", "Naryn, central square", Region.NARYN),
        "Talas-Center" to Meta("Талас, центр", "Талас шаары, борбор", "Talas, centre", Region.TALAS),
        "Osh-Sulaiman-Too" to Meta("Ош, гора Сулайман-Тоо", "Ош шаары, Сулайман-Тоо", "Osh, Sulaiman-Too mountain", Region.OSH),
        "Jalalbad_Meria" to Meta("Манас (Джалал-Абад), мэрия", "Манас шаары, мэрия", "Manas (Jalal-Abad), town hall", Region.JALAL_ABAD),
        "Jalalbad_Administration" to Meta("Манас (Джалал-Абад), новое здание администрации", "Манас шаары, администрациянын жаңы имараты", "Manas (Jalal-Abad), new administration building", Region.JALAL_ABAD),
        "sulukta" to Meta("Баткен", "Баткен шаары", "Batken", Region.BATKEN),
        "Kyzyl-Kiya" to Meta("Кызыл-Кия", "Кызыл-Кыя шаары", "Kyzyl-Kiya", Region.BATKEN),
        "Kadamjay" to Meta("Кадамжай", "Кадамжай шаары", "Kadamjay", Region.BATKEN),
        "Razzakov-Center" to Meta("Раззаков, центр", "Раззаков шаары, борбор", "Razzakov, centre", Region.BATKEN),
    )
}
