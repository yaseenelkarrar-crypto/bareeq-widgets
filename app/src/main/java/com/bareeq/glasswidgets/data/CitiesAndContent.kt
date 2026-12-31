package com.bareeq.glasswidgets.data

data class CityInfo(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val lat: Double,
    val lon: Double,
    val timeZoneId: String
)

data class AzkarItem(
    val id: Int,
    val category: String,
    val text: String,
    val reference: String,
    val targetCount: Int = 1
)

data class WallpaperItem(
    val id: String,
    val titleAr: String,
    val category: String,
    val c1: Int,
    val c2: Int,
    val c3: Int,
    val accent: Int,
    val pattern: String // aurora, geometric, crescent, waves, nebula, marble, prism
)

object CitiesAndContent {
    val CITIES = listOf(
        CityInfo("cairo", "القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        CityInfo("alex", "الإسكندرية", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        CityInfo("giza", "الجيزة", "مصر", 30.0131, 31.2089, "Africa/Cairo"),
        CityInfo("mansoura", "المنصورة", "مصر", 31.0409, 31.3785, "Africa/Cairo"),
        CityInfo("aswan", "أسوان", "مصر", 24.0889, 32.8998, "Africa/Cairo"),
        CityInfo("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        CityInfo("jeddah", "جدة", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        CityInfo("makkah", "مكة المكرمة", "السعودية", 21.3891, 39.8579, "Asia/Riyadh"),
        CityInfo("madinah", "المدينة المنورة", "السعودية", 24.5247, 39.5692, "Asia/Riyadh"),
        CityInfo("dubai", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        CityInfo("doha", "الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        CityInfo("kuwait", "الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        CityInfo("amman", "عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        CityInfo("baghdad", "بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        CityInfo("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca")
    )

    fun cityById(id: String): CityInfo = CITIES.firstOrNull { it.id == id } ?: CITIES.first()

    val TASBEEH_PHRASES = listOf(
        "سبحان الله",
        "الحمد لله",
        "الله أكبر",
        "لا إله إلا الله",
        "أستغفر الله العظيم",
        "سبحان الله وبحمده",
        "اللهم صلِّ على محمد"
    )

    val AZKAR_LIST = listOf(
        AzkarItem(1, "آية اليوم", "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾", "سورة الرعد • ٢٨", 1),
        AzkarItem(2, "آية اليوم", "﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾", "سورة الشرح • ٥-٦", 1),
        AzkarItem(3, "الصباح", "اللَّهُمَّ بِكَ أَصْبَحْنَا وَبِكَ أَمْسَيْنَا وَبِكَ نَحْيَا وَبِكَ نَمُوتُ وَإِلَيْكَ النُّشُورُ.", "أذكار الصباح", 1),
        AzkarItem(4, "الصباح", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.", "أذكار الصباح", 3),
        AzkarItem(5, "الصباح", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", "أذكار الصباح والمساء", 3),
        AzkarItem(6, "المساء", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.", "أذكار المساء", 1),
        AzkarItem(7, "المساء", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ.", "أذكار الصباح والمساء", 1),
        AzkarItem(8, "بعد الصلاة", "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.", "أذكار بعد الصلاة", 3),
        AzkarItem(9, "بعد الصلاة", "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.", "أذكار بعد الصلاة", 1),
        AzkarItem(10, "آية اليوم", "﴿وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ﴾", "سورة الطلاق • ٣", 1),
        AzkarItem(11, "حديث شريف", "«أَحَبُّ الْكَلَامِ إِلَى اللَّهِ أَرْبَعٌ: سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ»", "صحيح مسلم", 1),
        AzkarItem(12, "دعاء", "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا.", "دعاء نبوي", 1),
        AzkarItem(13, "حديث شريف", "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ»", "متفق عليه", 3),
        AzkarItem(14, "آية اليوم", "﴿رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ﴾", "سورة البقرة • ٢٠١", 1)
    )

    val WALLPAPERS = listOf(
        WallpaperItem("emerald_aurora", "فجر الزمرد", "زجاج سائل", 0xFF041112.toInt(), 0xFF0A3A36.toInt(), 0xFF061B29.toInt(), 0xFF34D399.toInt(), "aurora"),
        WallpaperItem("golden_cairo", "شفق القاهرة الذهبي", "إسلامي فاخر", 0xFF0B0D17.toInt(), 0xFF281B18.toInt(), 0xFF5A371B.toInt(), 0xFFF5C86B.toInt(), "crescent"),
        WallpaperItem("andalusian_geo", "زخرفة أندلسية", "إسلامي فاخر", 0xFF06131E.toInt(), 0xFF0D2838.toInt(), 0xFF082026.toInt(), 0xFFF5C86B.toInt(), "geometric"),
        WallpaperItem("liquid_sapphire", "زجاج سائل أزرق", "زجاج سائل", 0xFF04091B.toInt(), 0xFF0B2A63.toInt(), 0xFF0B4F75.toInt(), 0xFF38BDF8.toInt(), "waves"),
        WallpaperItem("obsidian_prism", "أوبسيديان نيون", "ليلي عميق", 0xFF05060C.toInt(), 0xFF151829.toInt(), 0xFF090B14.toInt(), 0xFFA78BFA.toInt(), "prism"),
        WallpaperItem("velvet_amethyst", "سحر البنفسج", "زجاج سائل", 0xFF0D061B.toInt(), 0xFF2E1255.toInt(), 0xFF132248.toInt(), 0xFFC084FC.toInt(), "aurora"),
        WallpaperItem("emerald_marble", "رخام زمردي وذهب", "إسلامي فاخر", 0xFF03100E.toInt(), 0xFF0B2D26.toInt(), 0xFF071A1C.toInt(), 0xFFE6BA65.toInt(), "marble"),
        WallpaperItem("amber_waves", "أمواج الكهرمان", "زجاج سائل", 0xFF160B06.toInt(), 0xFF47200F.toInt(), 0xFF1D1020.toInt(), 0xFFFBBF24.toInt(), "waves"),
        WallpaperItem("starlit_nebula", "ليل السماء المرصّع", "طبيعة وفضاء", 0xFF030510.toInt(), 0xFF12183A.toInt(), 0xFF0A2A3B.toInt(), 0xFF7DD3FC.toInt(), "nebula"),
        WallpaperItem("rose_quartz", "وردي غسق هادئ", "طبيعة وفضاء", 0xFF180A19.toInt(), 0xFF4B1D3B.toInt(), 0xFF1F163B.toInt(), 0xFFFB7185.toInt(), "aurora"),
        WallpaperItem("arctic_flow", "تدرّج القطب الشمالي", "طبيعة وفضاء", 0xFF04121D.toInt(), 0xFF0E3D52.toInt(), 0xFF0A4D4A.toInt(), 0xFF2DD4BF.toInt(), "waves"),
        WallpaperItem("midnight_dome", "هلال منتصف الليل", "إسلامي فاخر", 0xFF040814.toInt(), 0xFF0E1D3D.toInt(), 0xFF172546.toInt(), 0xFFF5C86B.toInt(), "crescent")
    )

    fun wallpaperById(id: String): WallpaperItem = WALLPAPERS.firstOrNull { it.id == id } ?: WALLPAPERS.first()
}
