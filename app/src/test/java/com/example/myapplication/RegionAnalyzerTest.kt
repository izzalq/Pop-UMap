package com.example.myapplication

import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.Region
import com.example.myapplication.domain.RegionAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.osmdroid.util.GeoPoint

class RegionAnalyzerTest {

    private val analyzer = RegionAnalyzer()

    private fun sampleRegions(): List<Region> {
        fun squareAround(lat: Double, lng: Double): List<GeoPoint> = listOf(
            GeoPoint(lat + 0.01, lng - 0.01),
            GeoPoint(lat + 0.01, lng + 0.01),
            GeoPoint(lat - 0.01, lng + 0.01),
            GeoPoint(lat - 0.01, lng - 0.01)
        )

        return listOf(
            Region("kertasari", "Kecamatan Kertasari", "Hulu Citarum", 136.2, 74200, listOf(squareAround(-7.20, 107.72)), GeoPoint(-7.20, 107.72), "32.04.31"),
            Region("pacet", "Kecamatan Pacet", "Agraris selatan", 95.68, 119500, listOf(squareAround(-7.13, 107.71)), GeoPoint(-7.13, 107.71), "32.04.30"),
            Region("ibun", "Kecamatan Ibun", "Dataran tinggi", 55.4, 90400, listOf(squareAround(-7.13, 107.77)), GeoPoint(-7.13, 107.77), "32.04.36"),
            Region("ciparay", "Kecamatan Ciparay", "Koridor selatan", 55.01, 178600, listOf(squareAround(-7.04, 107.71)), GeoPoint(-7.04, 107.71), "32.04.29"),
            Region("majalaya", "Kecamatan Majalaya", "Sentra tekstil", 24.13, 168400, listOf(squareAround(-7.05, 107.76), squareAround(-7.06, 107.78)), GeoPoint(-7.05, 107.76), "32.04.33"),
            Region("paseh", "Kecamatan Paseh", "Penyangga timur", 47.94, 141200, listOf(squareAround(-7.05, 107.80)), GeoPoint(-7.05, 107.80), "32.04.35"),
            Region("cikancung", "Kecamatan Cikancung", "Perbukitan timur", 39.17, 101300, listOf(squareAround(-7.02, 107.83)), GeoPoint(-7.02, 107.83), "32.04.27"),
            Region("nagreg", "Kecamatan Nagreg", "Gerbang timur", 42.35, 60800, listOf(squareAround(-7.01, 107.89)), GeoPoint(-7.01, 107.89), "32.04.26"),
            Region("cicalengka", "Kecamatan Cicalengka", "Simpul timur", 42.26, 126400, listOf(squareAround(-6.98, 107.84)), GeoPoint(-6.98, 107.84), "32.04.25"),
            Region("rancaekek", "Kecamatan Rancaekek", "Koridor industri", 45.1, 192300, listOf(squareAround(-6.97, 107.76)), GeoPoint(-6.97, 107.76), "32.04.28"),
            Region("solokanjeruk", "Kecamatan Solokanjeruk", "Dataran tengah", 24.4, 89700, listOf(squareAround(-7.00, 107.75)), GeoPoint(-7.00, 107.75), "32.04.34"),
            Region("bojongsoang", "Kecamatan Bojongsoang", "Penyangga selatan", 28.31, 122500, listOf(squareAround(-6.98, 107.66)), GeoPoint(-6.98, 107.66), "32.04.08"),
            Region("cileunyi", "Kecamatan Cileunyi", "Gerbang tol timur", 30.67, 190100, listOf(squareAround(-6.94, 107.74)), GeoPoint(-6.94, 107.74), "32.04.05"),
            Region("cilengkrang", "Kecamatan Cilengkrang", "Lereng Manglayang", 35.1, 59200, listOf(squareAround(-6.89, 107.71)), GeoPoint(-6.89, 107.71), "32.04.07"),
            Region("cimenyan", "Kecamatan Cimenyan", "Perbukitan utara", 47.67, 118400, listOf(squareAround(-6.87, 107.67)), GeoPoint(-6.87, 107.67), "32.04.06")
        )
    }

    @Test
    fun analyzer_computes_15_kecamatan_averages_and_dense_recommendations() {
        val regions = sampleRegions()
        val averages = analyzer.calculateRegionalAverages(regions)
        assertEquals(15, averages.regionCount)
        assertTrue(averages.averageDensity > 0.0)
        assertTrue(averages.averagePopulation > 0.0)

        val majalaya = regions.first { it.id == "majalaya" }
        assertEquals(2, majalaya.polygons.size) // MultiPolygon
        val result = analyzer.analyzeRegion(majalaya, regions)

        assertEquals(DensityStatus.ABOVE_AVERAGE, result.status)
        assertTrue(result.densityDiffPercent > 0.0)
        assertEquals(3, result.recommendations.size)
        result.recommendations.forEach { rec ->
            assertEquals(DensityStatus.BELOW_AVERAGE, rec.status)
            assertTrue(rec.region.density < averages.averageDensity)
        }
        val distances = result.recommendations.map { it.distanceKm }
        assertEquals(distances.sorted(), distances)
    }

    @Test
    fun analyzer_classifies_sparse_kecamatan_and_recommends_3_dense_sources() {
        val regions = sampleRegions()
        val averages = analyzer.calculateRegionalAverages(regions)
        val kertasari = regions.first { it.id == "kertasari" }

        val result = analyzer.analyzeRegion(kertasari, regions)

        assertEquals(DensityStatus.BELOW_AVERAGE, result.status)
        assertTrue(result.densityDiffPercent < 0.0)
        assertEquals(3, result.recommendations.size)
        result.recommendations.forEach { rec ->
            assertEquals(DensityStatus.ABOVE_AVERAGE, rec.status)
            assertTrue(rec.region.density > averages.averageDensity)
        }
        val distances = result.recommendations.map { it.distanceKm }
        assertEquals(distances.sorted(), distances)
    }

    @Test
    fun haversine_distance_between_centroids_is_symmetric() {
        val regions = sampleRegions()
        val cileunyi = regions.first { it.id == "cileunyi" }
        val cilengkrang = regions.first { it.id == "cilengkrang" }

        val d1 = analyzer.calculateHaversineDistanceKm(cileunyi.centroid, cilengkrang.centroid)
        val d2 = analyzer.calculateHaversineDistanceKm(cilengkrang.centroid, cileunyi.centroid)

        assertEquals(d1, d2, 0.0001)
        assertTrue(d1 in 4.0..10.0)
    }
}
