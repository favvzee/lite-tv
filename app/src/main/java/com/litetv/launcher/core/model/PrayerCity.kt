package com.litetv.launcher.core.model

enum class PrayerCity(
    val id: String,
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneOffsetHours: Double
) {
    AMBON("ambon", "Ambon", -3.6954, 128.1814, 9.0),
    BALIKPAPAN("balikpapan", "Balikpapan", -1.2379, 116.8529, 8.0),
    BANDA_ACEH("banda_aceh", "Banda Aceh", 5.5483, 95.3238, 7.0),
    BANDAR_LAMPUNG("bandar_lampung", "Bandar Lampung", -5.4292, 105.2610, 7.0),
    BANDUNG("bandung", "Bandung", -6.9175, 107.6191, 7.0),
    BANJARMASIN("banjarmasin", "Banjarmasin", -3.3194, 114.5908, 8.0),
    BATAM("batam", "Batam", 1.0456, 104.0305, 7.0),
    BENGKULU("bengkulu", "Bengkulu", -3.7928, 102.2608, 7.0),
    BOGOR("bogor", "Bogor", -6.5971, 106.8060, 7.0),
    CIREBON("cirebon", "Cirebon", -6.7320, 108.5523, 7.0),
    DENPASAR("denpasar", "Denpasar", -8.6705, 115.2126, 8.0),
    GORONTALO("gorontalo", "Gorontalo", 0.5435, 123.0568, 8.0),
    JAKARTA("jakarta", "Jakarta", -6.2088, 106.8456, 7.0),
    JAMBI("jambi", "Jambi", -1.6101, 103.6131, 7.0),
    JAYAPURA("jayapura", "Jayapura", -2.5916, 140.6690, 9.0),
    KENDARI("kendari", "Kendari", -3.9778, 122.5151, 8.0),
    KUPANG("kupang", "Kupang", -10.1772, 123.6070, 8.0),
    MAKASSAR("makassar", "Makassar", -5.1477, 119.4327, 8.0),
    MALANG("malang", "Malang", -7.9666, 112.6326, 7.0),
    MANADO("manado", "Manado", 1.4748, 124.8421, 8.0),
    MATARAM("mataram", "Mataram", -8.5833, 116.1167, 8.0),
    MEDAN("medan", "Medan", 3.5952, 98.6722, 7.0),
    PADANG("padang", "Padang", -0.9471, 100.4172, 7.0),
    PALANGKARAYA("palangkaraya", "Palangkaraya", -2.2136, 113.9108, 7.0),
    PALEMBANG("palembang", "Palembang", -2.9761, 104.7754, 7.0),
    PALU("palu", "Palu", -0.8917, 119.8707, 8.0),
    PEKANBARU("pekanbaru", "Pekanbaru", 0.5071, 101.4478, 7.0),
    PONTIANAK("pontianak", "Pontianak", -0.0263, 109.3425, 7.0),
    SAMARINDA("samarinda", "Samarinda", -0.5022, 117.1536, 8.0),
    SEMARANG("semarang", "Semarang", -6.9667, 110.4167, 7.0),
    SERANG("serang", "Serang", -6.1104, 106.1640, 7.0),
    SOLO("solo", "Solo (Surakarta)", -7.5755, 110.8243, 7.0),
    SORONG("sorong", "Sorong", -0.8762, 131.2558, 9.0),
    SURABAYA("surabaya", "Surabaya", -7.2575, 112.7521, 7.0),
    TANGERANG("tangerang", "Tangerang", -6.1783, 106.6319, 7.0),
    TASIKMALAYA("tasikmalaya", "Tasikmalaya", -7.3506, 108.2172, 7.0),
    TERNATE("ternate", "Ternate", 0.7893, 127.3636, 9.0),
    YOGYAKARTA("yogyakarta", "Yogyakarta", -7.7956, 110.3695, 7.0);

    companion object {
        fun fromId(id: String?): PrayerCity {
            return entries.firstOrNull { it.id == id } ?: YOGYAKARTA
        }
    }
}
