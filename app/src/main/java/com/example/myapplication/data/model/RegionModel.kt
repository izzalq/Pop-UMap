package com.example.myapplication.data.model

import org.osmdroid.util.GeoPoint

/**
 * Model data wilayah kecamatan dari GeoJSON untuk pemetaan kepadatan penduduk
 * dan rekomendasi pemerataan wilayah Kabupaten Bandung.
 */
data class Region(
    val id: String,
    val name: String,
    val description: String,
    val areaKm2: Double,
    val population: Int,
    val polygons: List<List<GeoPoint>>,
    val centroid: GeoPoint,
    val kodeKec: String = ""
) {
    /**
     * Kepadatan penduduk terhitung (jiwa per km²).
     */
    val density: Double
        get() = if (areaKm2 > 0.0) population / areaKm2 else 0.0
}

/**
 * Status perbandingan kepadatan kecamatan terhadap rata-rata 15 kecamatan.
 */
enum class DensityStatus(
    val label: String,
    val badgeColorHex: String,
    val polygonFillHex: String,
    val polygonSelectedFillHex: String,
    val polygonStrokeHex: String
) {
    ABOVE_AVERAGE(
        label = "Di Atas Rata-Rata (Padat)",
        badgeColorHex = "#E53935",
        polygonFillHex = "#55E53935",
        polygonSelectedFillHex = "#8CE65100",
        polygonStrokeHex = "#C62828"
    ),
    BELOW_AVERAGE(
        label = "Di Bawah Rata-Rata (Lengang)",
        badgeColorHex = "#2E7D32",
        polygonFillHex = "#552E7D32",
        polygonSelectedFillHex = "#8C1B5E20",
        polygonStrokeHex = "#1B5E20"
    )
}

/**
 * Rata-rata keseluruhan dari 15 kecamatan Kabupaten Bandung.
 */
data class RegionalAverages(
    val averageDensity: Double,
    val averagePopulation: Double,
    val totalPopulation: Int,
    val totalAreaKm2: Double,
    val regionCount: Int
)

/**
 * Rekomendasi kecamatan tetangga terdekat berdasarkan rumus Haversine antar-centroid.
 */
data class RegionRecommendation(
    val region: Region,
    val distanceKm: Double,
    val status: DensityStatus,
    val roleLabel: String,
    val reason: String
)

/**
 * Hasil lengkap analisis demografi dan rekomendasi pemerataan untuk kecamatan terpilih.
 */
data class RegionAnalysisResult(
    val selectedRegion: Region,
    val status: DensityStatus,
    val averages: RegionalAverages,
    val densityDiffPercent: Double,
    val populationDiffPercent: Double,
    val densityRatioToAverage: Double,
    val populationRatioToAverage: Double,
    val summaryTitle: String,
    val summaryMessage: String,
    val recommendations: List<RegionRecommendation>
)
