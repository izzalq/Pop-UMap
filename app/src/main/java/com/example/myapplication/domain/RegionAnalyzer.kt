package com.example.myapplication.domain

import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.RegionAnalysisResult
import com.example.myapplication.data.model.RegionRecommendation
import com.example.myapplication.data.model.RegionalAverages
import org.osmdroid.util.GeoPoint
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Engine analisis demografi dan rekomendasi pemerataan penduduk untuk 15 kecamatan Kabupaten Bandung.
 * Menghitung rata-rata kepadatan (`averageDensity`) serta mencari 3 kecamatan tetangga terdekat
 * menggunakan formula Haversine antar-`centroid`.
 */
class RegionAnalyzer {

    /**
     * Menghitung rata-rata kepadatan (`averageDensity`) dan rata-rata jumlah penduduk (`averagePopulation`)
     * dari seluruh kecamatan yang dimuat dari repository.
     */
    fun calculateRegionalAverages(regions: List<Region>): RegionalAverages {
        if (regions.isEmpty()) {
            return RegionalAverages(
                averageDensity = 0.0,
                averagePopulation = 0.0,
                totalPopulation = 0,
                totalAreaKm2 = 0.0,
                regionCount = 0
            )
        }

        val totalPopulation = regions.sumOf { it.population }
        val totalAreaKm2 = regions.sumOf { it.areaKm2 }
        val averageDensity = regions.asSequence().map { it.density }.average()
        val averagePopulation = regions.asSequence().map { it.population.toDouble() }.average()

        return RegionalAverages(
            averageDensity = averageDensity,
            averagePopulation = averagePopulation,
            totalPopulation = totalPopulation,
            totalAreaKm2 = totalAreaKm2,
            regionCount = regions.size
        )
    }

    /**
     * Mengklasifikasikan kepadatan kecamatan terhadap `averageDensity`.
     */
    fun classifyRegion(region: Region, averages: RegionalAverages): DensityStatus {
        return if (region.density > averages.averageDensity) {
            DensityStatus.ABOVE_AVERAGE
        } else {
            DensityStatus.BELOW_AVERAGE
        }
    }

    /**
     * Menganalisis kecamatan yang diklik pengguna terhadap rata-rata 15 kecamatan
     * dan menghasilkan 3 rekomendasi kecamatan tetangga terdekat via Haversine antar-centroid.
     */
    fun analyzeRegion(
        selectedRegion: Region,
        allRegions: List<Region>,
        maxRecommendations: Int = 3
    ): RegionAnalysisResult {
        val averages = calculateRegionalAverages(allRegions)
        val status = classifyRegion(selectedRegion, averages)

        val densityRatio = if (averages.averageDensity > 0.0) {
            selectedRegion.density / averages.averageDensity
        } else {
            1.0
        }
        val populationRatio = if (averages.averagePopulation > 0.0) {
            selectedRegion.population / averages.averagePopulation
        } else {
            1.0
        }

        val densityDiffPercent = (densityRatio - 1.0) * 100.0
        val populationDiffPercent = (populationRatio - 1.0) * 100.0

        val otherRegions = allRegions.filter { it.id != selectedRegion.id }

        return if (status == DensityStatus.ABOVE_AVERAGE) {
            val excessPct = abs(densityDiffPercent).roundToInt()
            val targetDestinations = otherRegions
                .filter { it.density < averages.averageDensity }
                .map { candidate ->
                    val distanceKm = calculateHaversineDistanceKm(
                        selectedRegion.centroid,
                        candidate.centroid
                    )
                    val belowPct = if (averages.averageDensity > 0.0) {
                        (((averages.averageDensity - candidate.density) / averages.averageDensity) * 100.0).roundToInt()
                    } else 0
                    RegionRecommendation(
                        region = candidate,
                        distanceKm = distanceKm,
                        status = DensityStatus.BELOW_AVERAGE,
                        roleLabel = "Tujuan Pemindahan Penduduk",
                        reason = "Berjarak ${formatKm(distanceKm)} • Kepadatan $belowPct% di bawah rata-rata (${candidate.density.roundToInt()} jiwa/km²), potensial menampung relokasi penduduk."
                    )
                }
                .sortedBy { it.distanceKm }
                .take(maxRecommendations)

            RegionAnalysisResult(
                selectedRegion = selectedRegion,
                status = status,
                averages = averages,
                densityDiffPercent = densityDiffPercent,
                populationDiffPercent = populationDiffPercent,
                densityRatioToAverage = densityRatio,
                populationRatioToAverage = populationRatio,
                summaryTitle = "Rekomendasi Tujuan Pemindahan Penduduk",
                summaryMessage = "${selectedRegion.name} memiliki kepadatan +$excessPct% di atas rata-rata ${averages.regionCount} kecamatan (${selectedRegion.density.roundToInt()} vs ${averages.averageDensity.roundToInt()} jiwa/km²). Berikut ${targetDestinations.size} kecamatan lengang terdekat sebagai tujuan pemerataan penduduk:",
                recommendations = targetDestinations
            )
        } else {
            val belowPct = abs(densityDiffPercent).roundToInt()
            val nearbyDenseSources = otherRegions
                .filter { it.density > averages.averageDensity }
                .map { source ->
                    val distanceKm = calculateHaversineDistanceKm(
                        selectedRegion.centroid,
                        source.centroid
                    )
                    val sourceExcessPct = if (averages.averageDensity > 0.0) {
                        (((source.density - averages.averageDensity) / averages.averageDensity) * 100.0).roundToInt()
                    } else 0
                    RegionRecommendation(
                        region = source,
                        distanceKm = distanceKm,
                        status = DensityStatus.ABOVE_AVERAGE,
                        roleLabel = "Potensi Asal Relokasi Penduduk",
                        reason = "Kecamatan padat berjarak ${formatKm(distanceKm)} • Kepadatan +$sourceExcessPct% di atas rata-rata (${source.density.roundToInt()} jiwa/km²), berpotensi menyalurkan penduduk ke ${selectedRegion.name}."
                    )
                }
                .sortedBy { it.distanceKm }
                .take(maxRecommendations)

            RegionAnalysisResult(
                selectedRegion = selectedRegion,
                status = status,
                averages = averages,
                densityDiffPercent = densityDiffPercent,
                populationDiffPercent = populationDiffPercent,
                densityRatioToAverage = densityRatio,
                populationRatioToAverage = populationRatio,
                summaryTitle = "Potensi Asal Relokasi Penduduk",
                summaryMessage = "${selectedRegion.name} berkapasitas rendah dengan kepadatan $belowPct% di bawah rata-rata ${averages.regionCount} kecamatan (${selectedRegion.density.roundToInt()} vs ${averages.averageDensity.roundToInt()} jiwa/km²). Wilayah ini layak menerima distribusi penduduk dari ${nearbyDenseSources.size} kecamatan padat terdekat berikut:",
                recommendations = nearbyDenseSources
            )
        }
    }

    /**
     * Menghitung jarak garis lurus antar-centroid wilayah dalam kilometer
     * menggunakan rumus Haversine.
     */
    fun calculateHaversineDistanceKm(pointA: GeoPoint, pointB: GeoPoint): Double {
        return calculateHaversineDistanceKm(
            pointA.latitude,
            pointA.longitude,
            pointB.latitude,
            pointB.longitude
        )
    }

    fun calculateHaversineDistanceKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = (sin(dLat / 2) * sin(dLat / 2)) +
            (cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2))
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    private fun formatKm(distanceKm: Double): String {
        return String.format(Locale.US, "%.2f km", distanceKm)
    }
}
