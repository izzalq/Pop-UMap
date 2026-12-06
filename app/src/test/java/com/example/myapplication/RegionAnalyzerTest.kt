package com.example.myapplication

import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.repository.MockRegionRepository
import com.example.myapplication.domain.RegionAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegionAnalyzerTest {

    private val repository = MockRegionRepository()
    private val analyzer = RegionAnalyzer()

    @Test
    fun repository_provides_ten_valid_regions() {
        val regions = repository.getAllRegions()
        assertEquals(10, regions.size)
        regions.forEach { region ->
            assertTrue("${region.name} must have positive area", region.areaKm2 > 0.0)
            assertTrue("${region.name} must have positive population", region.population > 0)
            assertTrue("${region.name} must have >= 3 polygon points", region.polygonPoints.size >= 3)
            assertEquals(region.population / region.areaKm2, region.density, 0.001)
        }
    }

    @Test
    fun analyzer_calculates_averages_and_classifies_dense_region() {
        val regions = repository.getAllRegions()
        val lebakgede = repository.getRegionById("reg_lebakgede")
        assertNotNull(lebakgede)

        val result = analyzer.analyzeRegion(lebakgede!!, regions)

        assertEquals(DensityStatus.ABOVE_AVERAGE, result.status)
        assertEquals("Di Atas Rata-Rata (Padat)", result.status.label)
        assertTrue(result.densityRatioToAverage > 1.0)
        assertTrue(result.recommendations.size in 2..3)
        result.recommendations.forEach { rec ->
            assertEquals(DensityStatus.BELOW_AVERAGE, rec.status)
            assertTrue(rec.distanceKm > 0.0)
        }
        // Pastikan rekomendasi terurut dari jarak Haversine terdekat
        val distances = result.recommendations.map { it.distanceKm }
        assertEquals(distances.sorted(), distances)
    }

    @Test
    fun analyzer_classifies_sparse_region_as_relocation_target() {
        val regions = repository.getAllRegions()
        val ciburial = repository.getRegionById("reg_ciburial")
        assertNotNull(ciburial)

        val result = analyzer.analyzeRegion(ciburial!!, regions)

        assertEquals(DensityStatus.BELOW_AVERAGE, result.status)
        assertEquals("Di Bawah Rata-Rata (Lengang)", result.status.label)
        assertTrue(result.densityRatioToAverage < 1.0)
        assertTrue(result.recommendations.size in 2..3)
        result.recommendations.forEach { rec ->
            assertEquals(DensityStatus.ABOVE_AVERAGE, rec.status)
        }
    }

    @Test
    fun haversine_distance_is_symmetric_and_reasonable() {
        val dago = repository.getRegionById("reg_dago")!!
        val ciburial = repository.getRegionById("reg_ciburial")!!

        val d1 = analyzer.calculateHaversineDistanceKm(dago.centerLatLng, ciburial.centerLatLng)
        val d2 = analyzer.calculateHaversineDistanceKm(ciburial.centerLatLng, dago.centerLatLng)

        assertEquals(d1, d2, 0.0001)
        assertTrue("Expected distance between adjacent regions to be 1..5 km, got $d1", d1 in 1.0..5.0)
    }

    @Test
    fun point_in_polygon_finds_correct_region() {
        val regions = repository.getAllRegions()
        val target = repository.getRegionById("reg_dago")!!

        val matched = analyzer.findRegionContainingOrNearest(
            target.centerLatLng.latitude,
            target.centerLatLng.longitude,
            regions
        )

        assertEquals(target.id, matched?.id)
    }
}
