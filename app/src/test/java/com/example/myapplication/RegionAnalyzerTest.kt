package com.example.myapplication

import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.GraphColorGroup
import com.example.myapplication.data.model.Region
import com.example.myapplication.domain.RegionAnalyzer
import com.example.myapplication.domain.WelchPowellGraphColoring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.osmdroid.util.GeoPoint
import kotlin.math.roundToInt

class RegionAnalyzerTest {

    private val analyzer = RegionAnalyzer()

    private fun sampleBps2026Regions(): List<Region> {
        fun squareAround(lat: Double, lng: Double): List<GeoPoint> = listOf(
            GeoPoint(lat + 0.01, lng - 0.01),
            GeoPoint(lat + 0.01, lng + 0.01),
            GeoPoint(lat - 0.01, lng + 0.01),
            GeoPoint(lat - 0.01, lng - 0.01)
        )

        val colors = WelchPowellGraphColoring.computeColorAssignment()
        fun makeRegion(
            id: String,
            node: Int,
            name: String,
            area: Double,
            pop: Int,
            male: Int,
            female: Int,
            villages: Int,
            lat: Double,
            lng: Double
        ): Region {
            val neighbors = WelchPowellGraphColoring.ADJACENCY_BY_ID[id].orEmpty()
            return Region(
                id = id,
                nodeNumber = node,
                name = name,
                description = "Deskripsi $name",
                areaKm2 = area,
                population = pop,
                malePopulation = male,
                femalePopulation = female,
                villageCount = villages,
                polygons = listOf(squareAround(lat, lng)),
                centroid = GeoPoint(lat, lng),
                kodeKec = "32.04.$node",
                graphColor = colors[id] ?: GraphColorGroup.COLOR_1,
                graphDegree = neighbors.size,
                neighborIds = neighbors
            )
        }

        return listOf(
            makeRegion("kertasari", 1, "Kecamatan Kertasari", 136.23, 76906, 39262, 37644, 8, -7.20, 107.72),
            makeRegion("pacet", 2, "Kecamatan Pacet", 95.70, 133948, 69309, 64639, 13, -7.13, 107.71),
            makeRegion("ibun", 3, "Kecamatan Ibun", 55.41, 97939, 50260, 47679, 12, -7.13, 107.77),
            makeRegion("ciparay", 4, "Kecamatan Ciparay", 55.02, 188713, 96240, 92473, 14, -7.04, 107.71),
            makeRegion("majalaya", 5, "Kecamatan Majalaya", 24.14, 173089, 88763, 84326, 11, -7.05, 107.76),
            makeRegion("paseh", 6, "Kecamatan Paseh", 47.95, 150461, 77504, 72957, 12, -7.05, 107.80),
            makeRegion("cikancung", 7, "Kecamatan Cikancung", 39.18, 108889, 55823, 53066, 9, -7.02, 107.83),
            makeRegion("nagreg", 8, "Kecamatan Nagreg", 42.42, 63854, 32712, 31142, 8, -7.01, 107.89),
            makeRegion("cicalengka", 9, "Kecamatan Cicalengka", 42.21, 133477, 67716, 65761, 12, -6.98, 107.84),
            makeRegion("rancaekek", 10, "Kecamatan Rancaekek", 45.14, 194037, 97617, 96420, 14, -6.97, 107.76),
            makeRegion("solokanjeruk", 11, "Kecamatan Solokanjeruk", 24.40, 94622, 48474, 46148, 7, -7.00, 107.75),
            makeRegion("bojongsoang", 12, "Kecamatan Bojongsoang", 28.32, 114066, 57451, 56615, 6, -6.98, 107.66),
            makeRegion("cileunyi", 13, "Kecamatan Cileunyi", 30.67, 185689, 93674, 92015, 6, -6.94, 107.74),
            makeRegion("cilengkrang", 14, "Kecamatan Cilengkrang", 47.68, 56189, 28453, 27736, 6, -6.89, 107.71),
            makeRegion("cimenyan", 15, "Kecamatan Cimenyan", 47.68, 114678, 58218, 56460, 9, -6.87, 107.67)
        )
    }

    @Test
    fun welch_powell_produces_exact_four_coloring_matching_pdf_and_xlsx() {
        val assignment = WelchPowellGraphColoring.computeColorAssignment()
        assertEquals(15, assignment.size)
        assertEquals(26, WelchPowellGraphColoring.GRAPH_EDGES.size)

        // Verifikasi kelompok warna sesuai PDF & XLSX
        assertEquals(
            setOf("rancaekek", "majalaya", "nagreg", "cilengkrang", "kertasari"),
            assignment.filterValues { it == GraphColorGroup.COLOR_1 }.keys
        )
        assertEquals(
            setOf("paseh", "pacet", "bojongsoang", "cicalengka", "cimenyan"),
            assignment.filterValues { it == GraphColorGroup.COLOR_2 }.keys
        )
        assertEquals(
            setOf("solokanjeruk", "cikancung", "ibun", "cileunyi"),
            assignment.filterValues { it == GraphColorGroup.COLOR_3 }.keys
        )
        assertEquals(
            setOf("ciparay"),
            assignment.filterValues { it == GraphColorGroup.COLOR_4 }.keys
        )

        // Pastikan tidak ada 2 simpul bertetangga yang memiliki warna sama
        for (edge in WelchPowellGraphColoring.GRAPH_EDGES) {
            assertNotEquals(
                "Adjacent nodes ${edge.fromId} and ${edge.toId} must have different colors",
                assignment[edge.fromId],
                assignment[edge.toId]
            )
        }

        val summary = WelchPowellGraphColoring.buildSummary(sampleBps2026Regions())
        assertEquals(4, summary.chromaticNumber)
        assertEquals(26, summary.edgeCount)
    }

    @Test
    fun analyzer_computes_bps_2026_averages_and_recommendations() {
        val regions = sampleBps2026Regions()
        val averages = analyzer.calculateRegionalAverages(regions)
        assertEquals(15, averages.regionCount)

        // Majalaya: 173089 / 24.14 = 7170.2 -> Padat
        val majalaya = regions.first { it.id == "majalaya" }
        assertEquals(7170, majalaya.density.roundToInt())

        val majalayaResult = analyzer.analyzeRegion(majalaya, regions)
        assertEquals(DensityStatus.ABOVE_AVERAGE, majalayaResult.status)
        assertEquals(3, majalayaResult.recommendations.size)
        majalayaResult.recommendations.forEach { rec ->
            assertEquals(DensityStatus.BELOW_AVERAGE, rec.status)
            assertTrue(rec.region.density < averages.averageDensity)
        }

        // Kertasari: 76906 / 136.23 = 564.5 -> Lengang
        val kertasari = regions.first { it.id == "kertasari" }
        assertEquals(565, kertasari.density.roundToInt())
        val kertasariResult = analyzer.analyzeRegion(kertasari, regions)
        assertEquals(DensityStatus.BELOW_AVERAGE, kertasariResult.status)
        assertEquals(3, kertasariResult.recommendations.size)
        kertasariResult.recommendations.forEach { rec ->
            assertEquals(DensityStatus.ABOVE_AVERAGE, rec.status)
            assertTrue(rec.region.density > averages.averageDensity)
        }
    }

    @Test
    fun haversine_distance_between_centroids_is_symmetric() {
        val regions = sampleBps2026Regions()
        val cileunyi = regions.first { it.id == "cileunyi" }
        val cilengkrang = regions.first { it.id == "cilengkrang" }

        val d1 = analyzer.calculateHaversineDistanceKm(cileunyi.centroid, cilengkrang.centroid)
        val d2 = analyzer.calculateHaversineDistanceKm(cilengkrang.centroid, cileunyi.centroid)

        assertEquals(d1, d2, 0.0001)
        assertTrue(d1 in 4.0..10.0)
    }
}
