package com.example.myapplication.data.model

import org.osmdroid.util.GeoPoint

/**
 * Mode tampilan peta & analisis pada POP-u Map.
 */
enum class MapDisplayMode(
    val label: String,
    val shortLabel: String
) {
    GRAPH_COLORING(
        label = "Pewarnaan Graf (Welch-Powell)",
        shortLabel = "Pewarnaan Graf"
    ),
    POPULATION_DENSITY(
        label = "Kepadatan Penduduk (BPS 2026)",
        shortLabel = "Kepadatan"
    )
}

/**
 * 4 Warna hasil algoritma Welch-Powell (bilangan kromatik χ(G) = 4)
 * sesuai dokumen `(gambar Graf,Peta)Progres 3.pdf` dan `MATDIS peawrnaangraff.xlsx`.
 */
enum class GraphColorGroup(
    val colorNumber: Int,
    val label: String,
    val fillHex: String,
    val mapFillHex: String,
    val accentHex: String,
    val explanation: String
) {
    COLOR_1(
        colorNumber = 1,
        label = "Warna 1",
        fillHex = "#CECBF6",
        mapFillHex = "#B8CECBF6",
        accentHex = "#5E4EC2",
        explanation = "Simpul 10, 5, 8, 14, dan 1. Simpul 10 (derajat tertinggi 6) diwarnai lebih dahulu; simpul 5, 8, 14, dan 1 tidak saling bertetangga dengannya."
    ),
    COLOR_2(
        colorNumber = 2,
        label = "Warna 2",
        fillHex = "#9FE1CB",
        mapFillHex = "#B89FE1CB",
        accentHex = "#1B7A5D",
        explanation = "Simpul 6, 2, 12, 9, dan 15. Simpul 6 diwarnai terlebih dahulu, lalu 2, 12, 9, dan 15 yang tidak bertetangga dengan simpul Warna 2 sebelumnya."
    ),
    COLOR_3(
        colorNumber = 3,
        label = "Warna 3",
        fillHex = "#F5C4B3",
        mapFillHex = "#B8F5C4B3",
        accentHex = "#B85335",
        explanation = "Simpul 11, 7, 3, dan 13. Dari sisa simpul yang belum terwarnai, 11 diwarnai dahulu diikuti 7, 3, dan 13 yang tidak saling bertetangga."
    ),
    COLOR_4(
        colorNumber = 4,
        label = "Warna 4",
        fillHex = "#FAC775",
        mapFillHex = "#B8FAC775",
        accentHex = "#A86B14",
        explanation = "Simpul 4 (Ciparay). Bertetangga langsung dengan simpul Warna 1 (5), Warna 2 (2 & 12), dan Warna 3 (11), sehingga memerlukan warna ke-4."
    )
}

/**
 * Sisi graf ketetanggaan antar dua kecamatan berdasarkan himpunan sisi E.
 */
data class GraphEdge(
    val fromId: String,
    val toId: String,
    val fromNode: Int,
    val toNode: Int
)

/**
 * Ringkasan graf ketetanggaan & bilangan kromatik χ(G) = 4 dari 15 kecamatan.
 */
data class GraphColoringSummary(
    val chromaticNumber: Int,
    val edgeCount: Int,
    val edges: List<GraphEdge>,
    val proofNote: String,
    val colorGroups: Map<GraphColorGroup, List<Region>>
)

/**
 * Model data wilayah kecamatan dari GeoJSON + Data BPS Kabupaten Bandung 2026 + Graf Welch-Powell.
 */
data class Region(
    val id: String,
    val nodeNumber: Int,
    val name: String,
    val description: String,
    val areaKm2: Double,
    val population: Int,
    val malePopulation: Int,
    val femalePopulation: Int,
    val villageCount: Int,
    val polygons: List<List<GeoPoint>>,
    val centroid: GeoPoint,
    val kodeKec: String = "",
    val graphColor: GraphColorGroup = GraphColorGroup.COLOR_1,
    val graphDegree: Int = 0,
    val neighborIds: List<String> = emptyList()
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
 * Rata-rata keseluruhan dari 15 kecamatan Kabupaten Bandung (BPS 2026).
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
