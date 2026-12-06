package com.example.myapplication.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.RegionAnalysisResult
import com.example.myapplication.data.model.RegionRecommendation
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Bottom Sheet Analisis Demografi Wilayah:
 * Menampilkan pemilih cepat wilayah, nama & gambaran umum wilayah,
 * luas wilayah (km²), jumlah penduduk & kepadatan, grafik indikator perbandingan terhadap rata-rata,
 * serta kartu rekomendasi desa sekitar yang dapat diklik untuk memindahkan kamera peta.
 */
@Composable
fun RegionBottomSheetContent(
    regions: List<Region>,
    regionStatuses: Map<String, DensityStatus>,
    selectedRegion: Region?,
    analysisResult: RegionAnalysisResult?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectRegion: (Region) -> Unit,
    onRecommendationClick: (RegionRecommendation) -> Unit,
    modifier: Modifier = Modifier
) {
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }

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

        // Header Judul Aplikasi
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "TrackSum Demografi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Pemetaan Kepadatan & Rekomendasi Pemerataan Wilayah",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pencarian cepat desa/wilayah
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Cari desa atau kelurahan...", fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Cari wilayah",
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

        // Pemilih Cepat Wilayah (Chips dengan indikator warna Padat/Lengang)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(regions, key = { it.id }) { region ->
                val status = regionStatuses[region.id] ?: DensityStatus.BELOW_AVERAGE
                val dotColor = if (status == DensityStatus.ABOVE_AVERAGE) {
                    Color(0xFFE53935)
                } else {
                    Color(0xFF2E7D32)
                }
                val isSelected = selectedRegion?.id == region.id

                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectRegion(region) },
                    label = {
                        Text(
                            text = region.name,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = dotColor.copy(alpha = 0.14f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (selectedRegion == null || analysisResult == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Ketuk salah satu poligon wilayah pada peta untuk melihat analisis demografi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val statusColor = if (analysisResult.status == DensityStatus.ABOVE_AVERAGE) {
                Color(0xFFE53935)
            } else {
                Color(0xFF2E7D32)
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // 1. Nama, Status Badge & Gambaran Umum Wilayah
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = statusColor.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedRegion.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = statusColor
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

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = selectedRegion.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2. Kartu Metrik Utama: Luas Wilayah, Jumlah Penduduk, Kepadatan
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DemographicMetricCard(
                            icon = Icons.Default.Map,
                            label = "Luas Wilayah",
                            value = String.format(Locale.getDefault(), "%.1f km²", selectedRegion.areaKm2),
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        DemographicMetricCard(
                            icon = Icons.Default.Groups,
                            label = "Penduduk",
                            value = "${numberFormat.format(selectedRegion.population)}",
                            subValue = "jiwa",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        DemographicMetricCard(
                            icon = Icons.Default.Speed,
                            label = "Kepadatan",
                            value = numberFormat.format(selectedRegion.density.roundToInt()),
                            subValue = "jiwa/km²",
                            accentColor = statusColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 3. Grafik / Indikator Perbandingan terhadap Rata-Rata Keseluruhan
                item {
                    AverageComparisonChart(
                        analysisResult = analysisResult,
                        statusColor = statusColor,
                        numberFormat = numberFormat
                    )
                }

                // 4. Header & Penjelasan Rekomendasi Pemerataan Wilayah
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

                // 5. Daftar Kartu Rekomendasi Desa Sekitar (Klik -> Fokus Kamera Peta)
                items(analysisResult.recommendations, key = { it.region.id }) { rec ->
                    RegionRecommendationCard(
                        recommendation = rec,
                        onClick = { onRecommendationClick(rec) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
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
 * Grafik Batang Horizontal Perbandingan Wilayah Terpilih vs Rata-Rata Keseluruhan.
 */
@Composable
private fun AverageComparisonChart(
    analysisResult: RegionAnalysisResult,
    statusColor: Color,
    numberFormat: NumberFormat
) {
    val region = analysisResult.selectedRegion
    val averages = analysisResult.averages

    val densityDeltaPct = ((analysisResult.densityRatioToAverage - 1.0) * 100).roundToInt()
    val populationDeltaPct = ((analysisResult.populationRatioToAverage - 1.0) * 100).roundToInt()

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
                text = "Perbandingan Terhadap Rata-Rata (${averages.regionCount} Wilayah)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Indikator 1: Kepadatan Penduduk
            ComparisonBarItem(
                title = "Kepadatan Penduduk",
                regionLabel = region.name,
                regionValueText = "${numberFormat.format(region.density.roundToInt())} jiwa/km²",
                averageValueText = "Rata-rata: ${numberFormat.format(averages.averageDensity.roundToInt())} jiwa/km²",
                deltaPercent = densityDeltaPct,
                regionFraction = (region.density / maxDensityScale).toFloat().coerceIn(0.05f, 1f),
                averageFraction = (averages.averageDensity / maxDensityScale).toFloat().coerceIn(0.05f, 1f),
                barColor = statusColor
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Indikator 2: Jumlah Penduduk
            ComparisonBarItem(
                title = "Jumlah Penduduk",
                regionLabel = region.name,
                regionValueText = "${numberFormat.format(region.population)} jiwa",
                averageValueText = "Rata-rata: ${numberFormat.format(averages.averagePopulation.roundToInt())} jiwa",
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

        // Bar Wilayah Terpilih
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

        // Bar Rata-rata Keseluruhan
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rata-Rata Wilayah",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = averageValueText.removePrefix("Rata-rata: "),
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
