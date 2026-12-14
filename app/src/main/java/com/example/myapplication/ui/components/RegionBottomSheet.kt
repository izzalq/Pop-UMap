package com.example.myapplication.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HolidayVillage
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.GraphColoringSummary
import com.example.myapplication.data.model.MapDisplayMode
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.RegionAnalysisResult
import com.example.myapplication.data.model.RegionRecommendation
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Bottom Sheet POP-u Map (Population Maps):
 * Mendukung 2 mode tampilan:
 * 1. Pewarnaan Graf (Default) — Menampilkan warna Welch-Powell (χ(G) = 4), derajat simpul,
 *    kecamatan bertetangga yang dapat diklik, serta data BPS Kabupaten Bandung 2026.
 * 2. Kepadatan Penduduk — Menampilkan perbandingan langsung terhadap rata-rata 15 kecamatan
 *    BPS 2026 serta 3 kartu rekomendasi relokasi berbasis Haversine.
 */
@Composable
fun RegionBottomSheetContent(
    isLoading: Boolean,
    errorMessage: String?,
    displayMode: MapDisplayMode,
    regions: List<Region>,
    regionStatuses: Map<String, DensityStatus>,
    graphSummary: GraphColoringSummary?,
    selectedRegion: Region?,
    selectedNeighbors: List<Region>,
    analysisResult: RegionAnalysisResult?,
    searchQuery: String,
    onDisplayModeChange: (MapDisplayMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectRegion: (Region) -> Unit,
    onNeighborClick: (Region) -> Unit,
    onRecommendationClick: (RegionRecommendation) -> Unit,
    modifier: Modifier = Modifier
) {
    val numberFormat = remember {
        NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Drag Handle Bar
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 10.dp)
                .size(width = 44.dp, height = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
        )

        // Header Judul POP-u Map
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "POP-u Map",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Data BPS Kab. Bandung 2026 • 15 Kecamatan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pilihan Mode Tampilan: Default = Pewarnaan Graf, Pilihan Kedua = Kepadatan
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            MapDisplayMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = displayMode == mode,
                    onClick = { onDisplayModeChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = MapDisplayMode.entries.size
                    ),
                    icon = {
                        Icon(
                            imageVector = if (mode == MapDisplayMode.GRAPH_COLORING) {
                                Icons.Default.AccountTree
                            } else {
                                Icons.Default.BarChart
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text(
                        text = mode.shortLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pencarian cepat kecamatan
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Cari nama atau nomor simpul kecamatan...", fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Cari kecamatan",
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus pencarian",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Pemilih Cepat 15 Kecamatan (warna dot mengikuti mode aktif)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(regions, key = { it.id }) { region ->
                val dotColor = if (displayMode == MapDisplayMode.GRAPH_COLORING) {
                    Color(region.graphColor.fillHex.toColorInt())
                } else {
                    val status = regionStatuses[region.id] ?: DensityStatus.BELOW_AVERAGE
                    if (status == DensityStatus.ABOVE_AVERAGE) {
                        Color(0xFFE53935)
                    } else {
                        Color(0xFF2E7D32)
                    }
                }
                val isSelected = selectedRegion?.id == region.id

                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectRegion(region) },
                    label = {
                        val chipTitle = if (displayMode == MapDisplayMode.GRAPH_COLORING) {
                            "${region.nodeNumber}. ${region.name.removePrefix("Kecamatan ")}"
                        } else {
                            region.name.removePrefix("Kecamatan ")
                        }
                        Text(
                            text = chipTitle,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = dotColor.copy(alpha = 0.25f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            errorMessage != null -> {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }

            selectedRegion == null || analysisResult == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Ketuk salah satu poligon kecamatan pada peta untuk melihat detail.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                val densityStatusColor = if (analysisResult.status == DensityStatus.ABOVE_AVERAGE) {
                    Color(0xFFE53935)
                } else {
                    Color(0xFF2E7D32)
                }
                val graphAccentColor = Color(selectedRegion.graphColor.accentHex.toColorInt())
                val graphFillColor = Color(selectedRegion.graphColor.fillHex.toColorInt())
                val activeHeaderBg = if (displayMode == MapDisplayMode.GRAPH_COLORING) {
                    graphFillColor.copy(alpha = 0.35f)
                } else {
                    densityStatusColor.copy(alpha = 0.08f)
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 1. Kartu Nama Kecamatan, Kode Wilayah, Status Mode Aktif & Gambaran Umum
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = activeHeaderBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (displayMode == MapDisplayMode.GRAPH_COLORING) {
                                                "${selectedRegion.nodeNumber}. ${selectedRegion.name}"
                                            } else {
                                                selectedRegion.name
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (selectedRegion.kodeKec.isNotBlank()) {
                                            Text(
                                                text = "Kode BPS: ${selectedRegion.kodeKec} • Simpul ${selectedRegion.nodeNumber} (Derajat ${selectedRegion.graphDegree})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (displayMode == MapDisplayMode.GRAPH_COLORING) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = graphFillColor,
                                            border = BorderStroke(1.dp, graphAccentColor)
                                        ) {
                                            Text(
                                                text = selectedRegion.graphColor.label,
                                                color = Color(0xFF1E1E1E),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = densityStatusColor
                                        ) {
                                            Text(
                                                text = analysisResult.status.label,
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = selectedRegion.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 2. Kartu Metrik BPS 2026: Luas, Penduduk, Kepadatan
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DemographicMetricCard(
                                icon = Icons.Default.Map,
                                label = "Luas Wilayah",
                                value = String.format(Locale.getDefault(), "%.2f", selectedRegion.areaKm2),
                                subValue = "km²",
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            DemographicMetricCard(
                                icon = Icons.Default.Groups,
                                label = "Penduduk (2026)",
                                value = numberFormat.format(selectedRegion.population),
                                subValue = "jiwa",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            DemographicMetricCard(
                                icon = Icons.Default.Speed,
                                label = "Kepadatan",
                                value = numberFormat.format(selectedRegion.density.roundToInt()),
                                subValue = "jiwa/km²",
                                accentColor = densityStatusColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 3. Detail Tambahan BPS 2026 (Laki-Laki / Perempuan & Jumlah Desa/Kel)
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Komposisi Gender (BPS 2026)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "L: ${numberFormat.format(selectedRegion.malePopulation)} • P: ${numberFormat.format(selectedRegion.femalePopulation)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.HolidayVillage,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${selectedRegion.villageCount} Desa/Kel",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // 4. Konten Spesifik Mode Aktif
                    if (displayMode == MapDisplayMode.GRAPH_COLORING) {
                        item {
                            GraphColoringAnalysisCard(
                                selectedRegion = selectedRegion,
                                graphSummary = graphSummary,
                                accentColor = graphAccentColor,
                                fillColor = graphFillColor
                            )
                        }

                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Kecamatan Bertetangga (${selectedNeighbors.size} Simpul)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Setiap kecamatan tetangga memiliki warna yang berbeda sesuai syarat pewarnaan graf Welch-Powell. Ketuk kartu untuk memindahkan kamera peta.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(selectedNeighbors, key = { it.id }) { neighbor ->
                            NeighborGraphCard(
                                neighbor = neighbor,
                                numberFormat = numberFormat,
                                onClick = { onNeighborClick(neighbor) }
                            )
                        }
                    } else {
                        item {
                            AverageComparisonChart(
                                analysisResult = analysisResult,
                                statusColor = densityStatusColor,
                                numberFormat = numberFormat
                            )
                        }

                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = analysisResult.summaryTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = analysisResult.summaryMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(analysisResult.recommendations, key = { it.region.id }) { rec ->
                            RegionRecommendationCard(
                                recommendation = rec,
                                onClick = { onRecommendationClick(rec) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphColoringAnalysisCard(
    selectedRegion: Region,
    graphSummary: GraphColoringSummary?,
    accentColor: Color,
    fillColor: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Analisis Pewarnaan Graf (Welch-Powell)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "χ(G) = ${graphSummary?.chromaticNumber ?: 4}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(fillColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${selectedRegion.graphColor.label} (${selectedRegion.graphColor.fillHex}) • Simpul ${selectedRegion.nodeNumber} • Derajat ${selectedRegion.graphDegree}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = selectedRegion.graphColor.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (graphSummary != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = graphSummary.proofNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NeighborGraphCard(
    neighbor: Region,
    numberFormat: NumberFormat,
    onClick: () -> Unit
) {
    val neighborFill = Color(neighbor.graphColor.fillHex.toColorInt())
    val neighborAccent = Color(neighbor.graphColor.accentHex.toColorInt())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, neighborAccent.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = neighborFill,
                    border = BorderStroke(1.dp, neighborAccent),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${neighbor.nodeNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E1E1E)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = neighbor.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${neighbor.graphColor.label} • Derajat ${neighbor.graphDegree} • ${numberFormat.format(neighbor.density.roundToInt())} jiwa/km²",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationSearching,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Fokus peta",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun DemographicMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    subValue: String? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subValue != null) {
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Grafik Batang Horizontal Perbandingan Langsung Kecamatan Terpilih vs Rata-Rata 15 Kecamatan.
 */
@Composable
private fun AverageComparisonChart(
    analysisResult: RegionAnalysisResult,
    statusColor: Color,
    numberFormat: NumberFormat
) {
    val region = analysisResult.selectedRegion
    val averages = analysisResult.averages

    val densityDeltaPct = analysisResult.densityDiffPercent.roundToInt()
    val populationDeltaPct = analysisResult.populationDiffPercent.roundToInt()

    val maxDensityScale = maxOf(region.density, averages.averageDensity, 1.0)
    val maxPopScale = maxOf(region.population.toDouble(), averages.averagePopulation, 1.0)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Perbandingan Langsung vs Rata-Rata ${averages.regionCount} Kecamatan (BPS 2026)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            ComparisonBarItem(
                title = "Kepadatan Penduduk",
                regionLabel = region.name,
                regionValueText = "${numberFormat.format(region.density.roundToInt())} jiwa/km²",
                averageValueText = "${numberFormat.format(averages.averageDensity.roundToInt())} jiwa/km²",
                deltaPercent = densityDeltaPct,
                regionFraction = (region.density / maxDensityScale).toFloat().coerceIn(0.05f, 1f),
                averageFraction = (averages.averageDensity / maxDensityScale).toFloat().coerceIn(0.05f, 1f),
                barColor = statusColor
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            ComparisonBarItem(
                title = "Jumlah Penduduk",
                regionLabel = region.name,
                regionValueText = "${numberFormat.format(region.population)} jiwa",
                averageValueText = "${numberFormat.format(averages.averagePopulation.roundToInt())} jiwa",
                deltaPercent = populationDeltaPct,
                regionFraction = (region.population / maxPopScale).toFloat().coerceIn(0.05f, 1f),
                averageFraction = (averages.averagePopulation / maxPopScale).toFloat().coerceIn(0.05f, 1f),
                barColor = if (populationDeltaPct >= 0) Color(0xFFFB8C00) else Color(0xFF2E7D32)
            )
        }
    }
}

@Composable
private fun ComparisonBarItem(
    title: String,
    regionLabel: String,
    regionValueText: String,
    averageValueText: String,
    deltaPercent: Int,
    regionFraction: Float,
    averageFraction: Float,
    barColor: Color
) {
    val deltaText = if (deltaPercent >= 0) "+$deltaPercent% dari rata-rata" else "$deltaPercent% dari rata-rata"

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = barColor.copy(alpha = 0.15f)
            ) {
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = barColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = regionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = regionValueText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(regionFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(barColor)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rata-Rata 15 Kecamatan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = averageValueText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(averageFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.outline)
                )
            }
        }
    }
}
