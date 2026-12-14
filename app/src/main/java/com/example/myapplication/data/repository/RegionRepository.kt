package com.example.myapplication.data.repository

import android.content.Context
import com.example.myapplication.data.model.GraphColorGroup
import com.example.myapplication.data.model.Region
import com.example.myapplication.domain.WelchPowellGraphColoring
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import kotlin.math.abs

/**
 * Kontrak repository untuk mengambil daftar kecamatan beserta geometri poligon,
 * data BPS Kabupaten Bandung 2026, dan atribut pewarnaan graf Welch-Powell.
 */
interface RegionRepository {
    suspend fun getAllRegions(): List<Region>
    suspend fun getRegionById(id: String): Region?
}

/**
 * Repository yang membaca `assets/bandung_15_kecamatan.geojson` menggunakan `org.json.JSONObject`,
 * mendukung `Polygon` dan `MultiPolygon`, serta melengkapinya dengan Data BPS Kabupaten Bandung 2026
 * dan hasil pewarnaan graf Welch-Powell.
 */
class AssetRegionRepository(
    private val context: Context
) : RegionRepository {

    @Volatile
    private var cachedRegions: List<Region>? = null

    override suspend fun getAllRegions(): List<Region> {
        cachedRegions?.let { return it }
        return withContext(Dispatchers.IO) {
            cachedRegions?.let { return@withContext it }
            val geoJsonText = context.assets
                .open(GEOJSON_ASSET_FILE)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val parsed = GeoJsonRegionParser.parse(geoJsonText)
            cachedRegions = parsed
            parsed
        }
    }

    override suspend fun getRegionById(id: String): Region? {
        return getAllRegions().firstOrNull { it.id == id }
    }

    companion object {
        const val GEOJSON_ASSET_FILE = "bandung_15_kecamatan.geojson"
    }
}

/**
 * Parser GeoJSON berbasis `org.json.JSONObject` (mendukung `Polygon` dan `MultiPolygon`)
 * yang menggabungkan geometri resmi dengan Data BPS Kabupaten Bandung 2026 (dari tabel BPS 2026)
 * dan hasil pewarnaan graf Welch-Powell.
 */
object GeoJsonRegionParser {

    private data class Bps2026Stats(
        val areaKm2: Double,
        val population: Int,
        val malePopulation: Int,
        val femalePopulation: Int,
        val villageCount: Int,
        val description: String
    )

    /**
     * Data BPS Kabupaten Bandung 2026 resmi sesuai tabel penelitian (PNG & Excel Sheet 2).
     */
    private val bps2026ById: Map<String, Bps2026Stats> = mapOf(
        "kertasari" to Bps2026Stats(
            areaKm2 = 136.23,
            population = 76906,
            malePopulation = 39262,
            femalePopulation = 37644,
            villageCount = 8,
            description = "Kecamatan hulu Sungai Citarum di selatan Kabupaten Bandung dengan wilayah terluas, bentang pegunungan, dan kepadatan rendah."
        ),
        "pacet" to Bps2026Stats(
            areaKm2 = 95.70,
            population = 133948,
            malePopulation = 69309,
            femalePopulation = 64639,
            villageCount = 13,
            description = "Wilayah agraris perbukitan di selatan dengan 13 desa dan lahan luas yang potensial untuk pemerataan hunian."
        ),
        "ibun" to Bps2026Stats(
            areaKm2 = 55.41,
            population = 97939,
            malePopulation = 50260,
            femalePopulation = 47679,
            villageCount = 12,
            description = "Kawasan dataran tinggi di timur-selatan Kabupaten Bandung dengan 12 desa dan kepadatan di bawah rata-rata."
        ),
        "ciparay" to Bps2026Stats(
            areaKm2 = 55.02,
            population = 188713,
            malePopulation = 96240,
            femalePopulation = 92473,
            villageCount = 14,
            description = "Pusat perdagangan dan permukiman koridor selatan dengan 14 desa serta kepadatan di atas rata-rata."
        ),
        "majalaya" to Bps2026Stats(
            areaKm2 = 24.14,
            population = 173089,
            malePopulation = 88763,
            femalePopulation = 84326,
            villageCount = 11,
            description = "Sentra industri tekstil dan simpul graf W₅ dengan kepadatan penduduk tertinggi di antara 15 kecamatan (7.170 jiwa/km²)."
        ),
        "paseh" to Bps2026Stats(
            areaKm2 = 47.95,
            population = 150461,
            malePopulation = 77504,
            femalePopulation = 72957,
            villageCount = 12,
            description = "Wilayah penyangga di sekitar koridor Majalaya–Ciparay dengan 12 desa dan tingkat kepadatan sedikit di atas rata-rata."
        ),
        "cikancung" to Bps2026Stats(
            areaKm2 = 39.18,
            population = 108889,
            malePopulation = 55823,
            femalePopulation = 53066,
            villageCount = 9,
            description = "Kecamatan perbukitan di bagian timur dengan 9 desa dan tingkat kepadatan berada di bawah rata-rata."
        ),
        "nagreg" to Bps2026Stats(
            areaKm2 = 42.42,
            population = 63854,
            malePopulation = 32712,
            femalePopulation = 31142,
            villageCount = 8,
            description = "Gerbang perbatasan timur Kabupaten Bandung dengan topografi berbukit dan kepadatan penduduk lengang."
        ),
        "cicalengka" to Bps2026Stats(
            areaKm2 = 42.21,
            population = 133477,
            malePopulation = 67716,
            femalePopulation = 65761,
            villageCount = 12,
            description = "Simpul transportasi kereta dan jalan raya timur dengan 12 desa serta kepadatan mendekati rata-rata wilayah."
        ),
        "rancaekek" to Bps2026Stats(
            areaKm2 = 45.14,
            population = 194037,
            malePopulation = 97617,
            femalePopulation = 96420,
            villageCount = 14,
            description = "Koridor industri dan permukiman terbesar di timur Bandung dengan jumlah penduduk terbanyak serta derajat graf tertinggi (6 tetangga)."
        ),
        "solokanjeruk" to Bps2026Stats(
            areaKm2 = 24.40,
            population = 94622,
            malePopulation = 48474,
            femalePopulation = 46148,
            villageCount = 7,
            description = "Wilayah dataran seluas 24,40 km² di antara Majalaya dan Rancaekek dengan kepadatan di atas rata-rata."
        ),
        "bojongsoang" to Bps2026Stats(
            areaKm2 = 28.32,
            population = 114066,
            malePopulation = 57451,
            femalePopulation = 56615,
            villageCount = 6,
            description = "Kawasan penyangga selatan Kota Bandung dengan pertumbuhan perumahan dan pendidikan pesat (kepadatan tinggi)."
        ),
        "cileunyi" to Bps2026Stats(
            areaKm2 = 30.67,
            population = 185689,
            malePopulation = 93674,
            femalePopulation = 92015,
            villageCount = 6,
            description = "Gerbang tol dan kawasan pendidikan timur dengan kepadatan penduduk tertinggi kedua (6.054 jiwa/km²)."
        ),
        "cilengkrang" to Bps2026Stats(
            areaKm2 = 47.68,
            population = 56189,
            malePopulation = 28453,
            femalePopulation = 27736,
            villageCount = 6,
            description = "Kecamatan lereng Gunung Manglayang dengan kawasan hijau luas, jumlah penduduk terkecil, dan kepadatan rendah."
        ),
        "cimenyan" to Bps2026Stats(
            areaKm2 = 47.68,
            population = 114678,
            malePopulation = 58218,
            femalePopulation = 56460,
            villageCount = 9,
            description = "Wilayah perbukitan utara yang berbatasan langsung dengan Kota Bandung dengan kawasan resapan dan kepadatan di bawah rata-rata."
        )
    )

    fun parse(geoJsonString: String): List<Region> {
        val root = JSONObject(geoJsonString)
        val features = root.getJSONArray("features")
        val colorAssignment = WelchPowellGraphColoring.computeColorAssignment()
        val regions = ArrayList<Region>(features.length())

        for (i in 0 until features.length()) {
            val feature = features.getJSONObject(i)
            val props = feature.optJSONObject("properties") ?: JSONObject()
            val geometry = feature.optJSONObject("geometry") ?: continue

            val id = props.optString("id", "kec_$i").trim()
            val name = props.optString("name", "Kecamatan $i").trim()
            val kodeKec = props.optString("kode_kec", "").trim()
            val bps = bps2026ById[id]

            val areaKm2 = bps?.areaKm2 ?: props.optDouble("area_km2", 0.0)
            val rawPopulation = props.optInt("population", 0)
            val population = bps?.population ?: rawPopulation
            val malePopulation = bps?.malePopulation ?: 0
            val femalePopulation = bps?.femalePopulation ?: 0
            val villageCount = bps?.villageCount ?: 0

            val rawDescription = props.optString("description", "").trim()
            val description = bps?.description
                ?: rawDescription.ifBlank { "Wilayah administratif $name, Kabupaten Bandung." }

            val polygons = parseGeometryPolygons(geometry)
            if (polygons.isEmpty()) continue

            val centroid = calculateCentroid(polygons)
            val nodeNumber = WelchPowellGraphColoring.NODE_NUMBER_BY_ID[id] ?: (i + 1)
            val neighbors = WelchPowellGraphColoring.ADJACENCY_BY_ID[id].orEmpty()
            val graphColor = colorAssignment[id] ?: GraphColorGroup.COLOR_1

            regions.add(
                Region(
                    id = id,
                    nodeNumber = nodeNumber,
                    name = name,
                    description = description,
                    areaKm2 = areaKm2,
                    population = population,
                    malePopulation = malePopulation,
                    femalePopulation = femalePopulation,
                    villageCount = villageCount,
                    polygons = polygons,
                    centroid = centroid,
                    kodeKec = kodeKec,
                    graphColor = graphColor,
                    graphDegree = neighbors.size,
                    neighborIds = neighbors
                )
            )
        }

        return regions.sortedBy { it.nodeNumber }
    }

    private fun parseGeometryPolygons(geometry: JSONObject): List<List<GeoPoint>> {
        val type = geometry.optString("type", "")
        val coordinates = geometry.optJSONArray("coordinates") ?: return emptyList()

        return when (type) {
            "Polygon" -> {
                if (coordinates.length() == 0) emptyList()
                else {
                    val outerRing = parseRing(coordinates.getJSONArray(0))
                    if (outerRing.size >= 3) listOf(outerRing) else emptyList()
                }
            }

            "MultiPolygon" -> {
                val result = mutableListOf<List<GeoPoint>>()
                for (p in 0 until coordinates.length()) {
                    val polygonCoords = coordinates.optJSONArray(p) ?: continue
                    if (polygonCoords.length() == 0) continue
                    val outerRing = parseRing(polygonCoords.getJSONArray(0))
                    if (outerRing.size >= 3) {
                        result.add(outerRing)
                    }
                }
                result
            }

            else -> emptyList()
        }
    }

    private fun parseRing(ringArray: JSONArray): List<GeoPoint> {
        val points = ArrayList<GeoPoint>(ringArray.length())
        for (i in 0 until ringArray.length()) {
            val coord = ringArray.optJSONArray(i) ?: continue
            if (coord.length() < 2) continue
            val lng = coord.getDouble(0)
            val lat = coord.getDouble(1)
            points.add(GeoPoint(lat, lng))
        }
        return points
    }

    private fun calculateCentroid(polygons: List<List<GeoPoint>>): GeoPoint {
        var totalSignedArea = 0.0
        var weightedLatSum = 0.0
        var weightedLngSum = 0.0

        for (ring in polygons) {
            if (ring.size < 3) continue
            var ringArea = 0.0
            var ringCx = 0.0
            var ringCy = 0.0

            for (i in ring.indices) {
                val p1 = ring[i]
                val p2 = ring[(i + 1) % ring.size]
                val cross = (p1.longitude * p2.latitude) - (p2.longitude * p1.latitude)
                ringArea += cross
                ringCx += (p1.longitude + p2.longitude) * cross
                ringCy += (p1.latitude + p2.latitude) * cross
            }

            val areaWeight = abs(ringArea) * 0.5
            if (abs(ringArea) > 1e-12) {
                val cx = ringCx / (3.0 * ringArea)
                val cy = ringCy / (3.0 * ringArea)
                totalSignedArea += areaWeight
                weightedLngSum += cx * areaWeight
                weightedLatSum += cy * areaWeight
            }
        }

        if (totalSignedArea > 1e-12) {
            return GeoPoint(weightedLatSum / totalSignedArea, weightedLngSum / totalSignedArea)
        }

        val allPoints = polygons.flatten()
        val avgLat = allPoints.asSequence().map { it.latitude }.average()
        val avgLng = allPoints.asSequence().map { it.longitude }.average()
        return GeoPoint(avgLat, avgLng)
    }
}
