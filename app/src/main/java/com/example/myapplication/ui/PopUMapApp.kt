package com.example.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.data.model.GraphColorGroup
import com.example.myapplication.data.model.MapDisplayMode
import com.example.myapplication.ui.components.MapScreen
import com.example.myapplication.ui.components.RegionBottomSheetContent
import com.example.myapplication.ui.viewmodel.MainViewModel
import com.example.myapplication.ui.viewmodel.MainViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Layar Utama Aplikasi POP-u Map (Population Maps) untuk 15 Kecamatan Kabupaten Bandung:
 * - Tampilan Default: Pewarnaan Graf Welch-Powell (4 warna, χ(G) = 4).
 * - Tampilan Kedua: Kepadatan Penduduk BPS 2026 & Rekomendasi Pemerataan Wilayah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PopUMapApp() {
    val context = LocalContext.current
    val viewModel: MainViewModel = viewModel(factory = MainViewModelFactory(context = context))
    val uiState by viewModel.uiState.collectAsState()
    val scaffoldState = rememberBottomSheetScaffoldState()
    val snackbarHostState = remember { SnackbarHostState() }
    val numberFormat = remember {
        NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    }

    LaunchedEffect(viewModel) {
        viewModel.userMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(uiState.sheetUpdateRequestId) {
        if (uiState.sheetUpdateRequestId > 0L) {
            scaffoldState.bottomSheetState.expand()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            sheetPeekHeight = 250.dp,
            sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            sheetShadowElevation = 12.dp,
            sheetContent = {
                RegionBottomSheetContent(
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    displayMode = uiState.displayMode,
                    regions = uiState.filteredRegions,
                    regionStatuses = uiState.regionStatuses,
                    graphSummary = uiState.graphSummary,
                    selectedRegion = uiState.selectedRegion,
                    selectedNeighbors = uiState.selectedNeighbors,
                    analysisResult = uiState.analysisResult,
                    searchQuery = uiState.searchQuery,
                    onDisplayModeChange = viewModel::setDisplayMode,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onSelectRegion = { region -> viewModel.selectRegion(region, moveCamera = true, openSheet = true) },
                    onNeighborClick = viewModel::onNeighborRegionClick,
                    onRecommendationClick = viewModel::onRecommendationClick
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                MapScreen(
                    displayMode = uiState.displayMode,
                    regions = uiState.regions,
                    regionStatuses = uiState.regionStatuses,
                    graphSummary = uiState.graphSummary,
                    selectedRegion = uiState.selectedRegion,
                    analysisResult = uiState.analysisResult,
                    cameraTargetRegion = uiState.cameraTargetRegion,
                    cameraMoveRequestId = uiState.cameraMoveRequestId,
                    fitAllRequestId = uiState.fitAllRequestId,
                    onRegionClick = { region -> viewModel.selectRegion(region, moveCamera = true, openSheet = true) },
                    onFitAllClick = viewModel::fitAllRegions
                )

                // Kartu Legenda Mengambang & Pengalih Mode di Pojok Kiri Atas Peta
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 48.dp, start = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Pill Switcher Cepat di Atas Peta
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MapDisplayMode.entries.forEach { mode ->
                                val isActive = uiState.displayMode == mode
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Transparent
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { viewModel.setDisplayMode(mode) }
                                ) {
                                    Text(
                                        text = mode.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Kartu Legenda Dinamis Sesuai Mode Aktif
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shadowElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (uiState.displayMode == MapDisplayMode.GRAPH_COLORING) {
                                Text(
                                    text = "Pewarnaan Graf (χ(G) = ${uiState.graphSummary?.chromaticNumber ?: 4})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                GraphColorGroup.entries.forEach { group ->
                                    val count = uiState.graphSummary?.colorGroups?.get(group)?.size ?: 0
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(group.fillHex.toColorInt()))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${group.label} ($count kec.)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                uiState.averages?.let { averages ->
                                    Text(
                                        text = "BPS 2026 • Kab. Bandung",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Rata-Rata: ${numberFormat.format(averages.averageDensity.roundToInt())} jiwa/km²",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFE53935))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Padat (> rata-rata)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF2E7D32))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Lengang (< rata-rata)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
