package com.example.myapplication.data.repository

import android.content.Context
import com.example.myapplication.data.model.Region
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import kotlin.math.abs

/**
 * Kontrak repository untuk mengambil daftar kecamatan beserta geometri poligon dan data demografi.
 */
interface RegionRepository {
    suspend fun getAllRegions(): List<Region>
    suspend fun getRegionById(id: String): Region?
}

/**
 * Repository yang membaca dan mem-parsing file GeoJSON `assets/bandung_15_kecamatan.geojson`
 * menggunakan `org.json.JSONObject`, mendukung geometri `Polygon` maupun `MultiPolygon`.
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
 * Parser GeoJSON murni berbasis `org.json.JSONObject` untuk FeatureCollection
 * dengan dukungan `Polygon` dan `MultiPolygon`.
 */
object GeoJsonRegionParser {

    private data class DemographicFallback(
        val population: Int,
        val description: String
    )

    /**
     * Data demografi acuan Kabupaten Bandung jika field `population` pada GeoJSON bernilai 0.
     * Memastikan pemetaan kepadatan tetap representatif dengan kombinasi kecamatan padat & lengang.
     */
    private val fallbackDemographics = mapOf(
        "kertasari" to DemographicFallback(
            population = 74200,
            description = "Kecamatan hulu Sungai Citarum di selatan Kabupaten Bandung dengan bentang pegunungan, perkebunan teh, dan kepadatan rendah."
        ),
        "pacet" to DemographicFallback(
            population = 119500,
            description = "Wilayah agraris perbukitan di selatan dengan lahan pertanian luas serta ruang terbuka potensial untuk pengembangan hunian."
        ),
        "ibun" to DemographicFallback(
            population = 90400,
            description = "Kawasan dataran tinggi di timur-selatan yang memiliki kawasan wisata alam dan kepadatan penduduk di bawah rata-rata."
        ),
        "ciparay" to DemographicFallback(
            population = 178600,
            description = "Pusat perdagangan dan permukiman utama koridor selatan dengan kepadatan penduduk di atas rata-rata wilayah."
        ),
        "majalaya" to DemographicFallback(
            population = 168400,
            description = "Sentra industri tekstil dan simpul ekonomi padat penduduk dengan luas wilayah relatif kecil sehingga kepadatan sangat tinggi."
        ),
        "paseh" to DemographicFallback(
            population = 141200,
            description = "Wilayah penyangga di sekitar koridor Majalaya–Ciparay dengan kombinasi area persawahan dan permukiman berkapasitas sedang."
        ),
        "cikancung" to DemographicFallback(
            population = 101300,
            description = "Kecamatan perbukitan di bagian timur dengan lahan tersedia cukup lapang untuk mendukung pemerataan penduduk dari kawasan padat."
        ),
        "nagreg" to DemographicFallback(
            population = 60800,
            description = "Gerbang perbatasan timur Kabupaten Bandung dengan topografi berbukit dan kepadatan penduduk tergolong lengang."
        ),
        "cicalengka" to DemographicFallback(
            population = 126400,
            description = "Simpul transportasi kereta dan jalan raya timur dengan perkembangan hunian bertahap dan kapasitas lahan masih memadai."
        ),
        "rancaekek" to DemographicFallback(
            population = 192300,
            description = "Koridor industri, perumahan besar, dan jalur utama timur Bandung dengan jumlah serta kepadatan penduduk tinggi."
        ),
        "solokanjeruk" to DemographicFallback(
            population = 89700,
            description = "Wilayah dataran dengan luas relatif ringkas di antara Majalaya dan Rancaekek sehingga rasio kepadatan melampaui rata-rata."
        ),
        "bojongsoang" to DemographicFallback(
            population = 122500,
            description = "Kawasan penyangga selatan Kota Bandung yang mengalami pertumbuhan perumahan dan kawasan pendidikan sangat pesat."
        ),
        "cileunyi" to DemographicFallback(
            population = 190100,
            description = "Gerbang tol dan kawasan pendidikan timur dengan konsentrasi penduduk dan aktivitas komersial sangat padat."
        ),
        "cilengkrang" to DemographicFallback(
            population = 59200,
            description = "Kecamatan lereng Gunung Manglayang dengan wilayah hijau luas dan kepadatan penduduk relatif lengang."
        ),
        "cimenyan" to DemographicFallback(
            population = 118400,
            description = "Wilayah perbukitan utara yang berbatasan langsung dengan Kota Bandung dengan area resapan dan kepadatan di bawah rata-rata."
        )
    )

    fun parse(geoJsonString: String): List<Region> {
        val root = JSONObject(geoJsonString)
        val features = root.getJSONArray("features")
        val regions = ArrayList<Region>(features.length())

        for (i in 0 until features.length()) {
            val feature = features.getJSONObject(i)
            val props = feature.optJSONObject("properties") ?: JSONObject()
            val geometry = feature.optJSONObject("geometry") ?: continue

            val id = props.optString("id", "kec_$i").trim()
            val name = props.optString("name", "Kecamatan $i").trim()
            val kodeKec = props.optString("kode_kec", "").trim()
            val areaKm2 = props.optDouble("area_km2", 0.0)

            val rawPopulation = props.optInt("population", 0)
            val fallback = fallbackDemographics[id]
            val population = if (rawPopulation > 0) rawPopulation else (fallback?.population ?: 0)

            val rawDescription = props.optString("description", "").trim()
            val description = when {
                rawPopulation > 0 && rawDescription.isNotBlank() -> rawDescription
                fallback != null -> fallback.description
                rawDescription.isNotBlank() -> rawDescription
                else -> "Wilayah administratif $name, Kabupaten Bandung."
            }

            val polygons = parseGeometryPolygons(geometry)
            if (polygons.isEmpty()) continue

            val centroid = calculateCentroid(polygons)

            regions.add(
                Region(
                    id = id,
                    name = name,
                    description = description,
                    areaKm2 = areaKm2,
                    population = population,
                    polygons = polygons,
                    centroid = centroid,
                    kodeKec = kodeKec
                )
            )
        }

        return regions
    }

    private fun parseGeometryPolygons(geometry: JSONObject): List<List<GeoPoint>> {
        val type = geometry.optString("type", "")
        val coordinates = geometry.optJSONArray("coordinates") ?: return emptyList()

        return when (type) {
            "Polygon" -> {
                // coordinates[0] adalah outer ring dari Polygon
                if (coordinates.length() == 0) emptyList()
                else {
                    val outerRing = parseRing(coordinates.getJSONArray(0))
                    if (outerRing.size >= 3) listOf(outerRing) else emptyList()
                }
            }

            "MultiPolygon" -> {
                // coordinates[k][0] adalah outer ring dari masing-masing polygon anggota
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
            // Standar GeoJSON: [longitude, latitude]
            val lng = coord.getDouble(0)
            val lat = coord.getDouble(1)
            points.add(GeoPoint(lat, lng))
        }
        return points
    }

    /**
     * Menghitung titik tengah (centroid) berbobot luas dari seluruh poligon wilayah
     * menggunakan rumus Shoelace agar presisi untuk perhitungan jarak Haversine & fokus kamera.
     */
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

        // Fallback rata-rata koordinat bila luas poligon sangat kecil
        val allPoints = polygons.flatten()
        val avgLat = allPoints.map { it.latitude }.average()
        val avgLng = allPoints.map { it.longitude }.average()
        return GeoPoint(avgLat, avgLng)
    }
}
