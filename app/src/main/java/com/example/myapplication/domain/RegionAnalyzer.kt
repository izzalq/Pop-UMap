package com.example.myapplication.domain

import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.LatLngPoint
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.RegionAnalysisResult
import com.example.myapplication.data.model.RegionRecommendation
import com.example.myapplication.data.model.RegionalAverages
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Engine analisis demografi dan rekomendasi pemerataan penduduk antar wilayah.
 * Membandingkan kepadatan dan populasi wilayah terpilih terhadap rata-rata keseluruhan,
 * serta menghitung jarak antar pusat wilayah menggunakan formula Haversine.
 */
class RegionAnalyzer {

    /**
     * Menghitung rata-rata keseluruhan kepadatan penduduk (`averageDensity`)
     * dan jumlah penduduk (`averagePopulation`) dari seluruh wilayah.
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
        val averageDensity = regions.map { it.density }.average()
        val averagePopulation = regions.map { it.population.toDouble() }.average()

        return RegionalAverages(
            averageDensity = averageDensity,
            averagePopulation = averagePopulation,
            totalPopulation = totalPopulation,
            totalAreaKm2 = totalAreaKm2,
            regionCount = regions.size
        )
    }

    /**
     * Menentukan status kepadatan wilayah dibandingkan dengan rata-rata keseluruhan.
     */
    fun classifyRegion(region: Region, averages: RegionalAverages): DensityStatus {
        return if (region.density > averages.averageDensity) {
            DensityStatus.ABOVE_AVERAGE
        } else {
            DensityStatus.BELOW_AVERAGE
        }
    }

    /**
     * Menganalisis wilayah terpilih terhadap seluruh wilayah di repository
     * dan menyusun daftar rekomendasi desa sekitar terdekat via jarak Haversine.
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

        val otherRegions = allRegions.filter { it.id != selectedRegion.id }

        return if (status == DensityStatus.ABOVE_AVERAGE) {
            // Wilayah padat -> rekomendasikan 2-3 desa sekitar terdekat yang di bawah rata-rata
            val targetDestinations = otherRegions
                .filter { classifyRegion(it, averages) == DensityStatus.BELOW_AVERAGE }
                .map { candidate ->
                    val distanceKm = calculateHaversineDistanceKm(
                        selectedRegion.centerLatLng,
                        candidate.centerLatLng
                    )
                    val densityGapPercent = if (averages.averageDensity > 0.0) {
                        (((averages.averageDensity - candidate.density) / averages.averageDensity) * 100).toInt()
                    } else 0
                    RegionRecommendation(
                        region = candidate,
                        distanceKm = distanceKm,
                        status = DensityStatus.BELOW_AVERAGE,
                        roleLabel = "Tujuan Pemindahan Penduduk",
                        reason = "Berjarak ${formatKm(distanceKm)} • Kepadatan $densityGapPercent% di bawah rata-rata (${candidate.density.toInt()} jiwa/km²), layak menjadi area relokasi."
                    )
                }
                .sortedBy { it.distanceKm }
                .take(maxRecommendations)

            RegionAnalysisResult(
                selectedRegion = selectedRegion,
                status = status,
                averages = averages,
                densityRatioToAverage = densityRatio,
                populationRatioToAverage = populationRatio,
                summaryTitle = "Rekomendasi Pemindahan Penduduk",
                summaryMessage = "${selectedRegion.name} memiliki kepadatan di atas rata-rata wilayah (${selectedRegion.density.toInt()} vs ${averages.averageDensity.toInt()} jiwa/km²). Disarankan melakukan pemerataan penduduk ke ${targetDestinations.size} desa lengang terdekat berikut:",
                recommendations = targetDestinations
            )
        } else {
            // Wilayah lengang -> rekomendasikan sebagai lokasi tujuan relokasi dari wilayah padat tetangga
            val nearbyOvercrowdedSources = otherRegions
                .filter { classifyRegion(it, averages) == DensityStatus.ABOVE_AVERAGE }
                .map { source ->
                    val distanceKm = calculateHaversineDistanceKm(
                        selectedRegion.centerLatLng,
                        source.centerLatLng
                    )
                    val excessPercent = if (averages.averageDensity > 0.0) {
                        (((source.density - averages.averageDensity) / averages.averageDensity) * 100).toInt()
                    } else 0
                    RegionRecommendation(
                        region = source,
                        distanceKm = distanceKm,
                        status = DensityStatus.ABOVE_AVERAGE,
                        roleLabel = "Wilayah Asal Relokasi",
                        reason = "Wilayah padat tetangga berjarak ${formatKm(distanceKm)} • Kepadatan +$excessPercent% di atas rata-rata (${source.density.toInt()} jiwa/km²), penduduknya dapat ditampung di ${selectedRegion.name}."
                    )
                }
                .sortedBy { it.distanceKm }
                .take(maxRecommendations)

            RegionAnalysisResult(
                selectedRegion = selectedRegion,
                status = status,
                averages = averages,
                densityRatioToAverage = densityRatio,
                populationRatioToAverage = populationRatio,
                summaryTitle = "Direkomendasikan sebagai Tujuan Relokasi",
                summaryMessage = "${selectedRegion.name} memiliki kepadatan di bawah rata-rata (${selectedRegion.density.toInt()} vs ${averages.averageDensity.toInt()} jiwa/km²). Wilayah ini direkomendasikan sebagai lokasi tujuan penampungan penduduk dari wilayah tetangga yang padat:",
                recommendations = nearbyOvercrowdedSources
            )
        }
    }

    /**
     * Menghitung jarak garis lurus antar dua titik koordinat bumi dalam kilometer
     * menggunakan formula Haversine (mempertahankan logika Haversine proyek sebelumnya).
     */
    fun calculateHaversineDistanceKm(pointA: LatLngPoint, pointB: LatLngPoint): Double {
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
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /**
     * Mengecek apakah titik (lat, lng) berada di dalam poligon wilayah menggunakan algoritma Ray-Casting,
     * digunakan saat pengguna mengetuk peta secara langsung.
     */
    fun findRegionContainingOrNearest(
        lat: Double,
        lng: Double,
        regions: List<Region>
    ): Region? {
        if (regions.isEmpty()) return null

        val insidePolygon = regions.firstOrNull { region ->
            isPointInPolygon(lat, lng, region.polygonPoints)
        }
        if (insidePolygon != null) return insidePolygon

        // Fallback ke wilayah dengan jarak pusat Haversine terdekat (dalam radius wajar)
        val tapPoint = LatLngPoint(lat, lng)
        return regions.minByOrNull { calculateHaversineDistanceKm(tapPoint, it.centerLatLng) }
    }

    private fun isPointInPolygon(lat: Double, lng: Double, polygon: List<LatLngPoint>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val yi = polygon[i].latitude
            val xi = polygon[i].longitude
            val yj = polygon[j].latitude
            val xj = polygon[j].longitude

            val intersect = ((yi > lat) != (yj > lat)) &&
                    (lng < (xj - xi) * (lat - yi) / ((yj - yi).takeIf { it != 0.0 } ?: 1e-9) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    private fun formatKm(distanceKm: Double): String {
        return String.format(java.util.Locale.US, "%.2f km", distanceKm)
    }
}
