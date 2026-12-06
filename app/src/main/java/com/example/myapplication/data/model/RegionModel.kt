package com.example.myapplication.data.model

import com.google.gson.annotations.SerializedName

/**
 * Representasi titik koordinat geografis (Latitude & Longitude).
 */
data class LatLngPoint(
    @SerializedName("lat") val latitude: Double,
    @SerializedName("lng") val longitude: Double
)

/**
 * Model data wilayah/desa untuk pemetaan demografi & analisis pemerataan penduduk.
 */
data class Region(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String,
    @SerializedName("area_km2") val areaKm2: Double,
    @SerializedName("population") val population: Int,
    @SerializedName("center_lat_lng") val centerLatLng: LatLngPoint,
    @SerializedName("polygon_points") val polygonPoints: List<LatLngPoint>
) {
    /**
     * Properti terhitung kepadatan penduduk (jiwa per km²).
     */
    val density: Double
        get() = if (areaKm2 > 0.0) population / areaKm2 else 0.0
}

/**
 * Status perbandingan kepadatan wilayah terhadap rata-rata keseluruhan.
 */
enum class DensityStatus(
    val label: String,
    val shortLabel: String,
    val badgeColorHex: String,
    val polygonFillHex: String,
    val polygonStrokeHex: String
) {
    ABOVE_AVERAGE(
        label = "Di Atas Rata-Rata (Padat)",
        shortLabel = "Padat",
        badgeColorHex = "#E53935",
        polygonFillHex = "#59E53935",
        polygonStrokeHex = "#C62828"
    ),
    BELOW_AVERAGE(
        label = "Di Bawah Rata-Rata (Lengang)",
        shortLabel = "Lengang",
        badgeColorHex = "#2E7D32",
        polygonFillHex = "#5943A047",
        polygonStrokeHex = "#1B5E20"
    )
}

/**
 * Ringkasan rata-rata keseluruhan dari seluruh wilayah yang dianalisis.
 */
data class RegionalAverages(
    val averageDensity: Double,
    val averagePopulation: Double,
    val totalPopulation: Int,
    val totalAreaKm2: Double,
    val regionCount: Int
)

/**
 * Rekomendasi desa/wilayah sekitar berdasarkan perhitungan jarak Haversine.
 */
data class RegionRecommendation(
    val region: Region,
    val distanceKm: Double,
    val status: DensityStatus,
    val roleLabel: String,
    val reason: String
)

/**
 * Hasil lengkap analisis demografi dan rekomendasi pemerataan untuk wilayah terpilih.
 */
data class RegionAnalysisResult(
    val selectedRegion: Region,
    val status: DensityStatus,
    val averages: RegionalAverages,
    val densityRatioToAverage: Double,
    val populationRatioToAverage: Double,
    val summaryTitle: String,
    val summaryMessage: String,
    val recommendations: List<RegionRecommendation>
)
