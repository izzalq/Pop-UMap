package com.example.myapplication.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.GraphColoringSummary
import com.example.myapplication.data.model.MapDisplayMode
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.RegionAnalysisResult
import com.example.myapplication.data.model.RegionRecommendation
import com.example.myapplication.data.model.RegionalAverages
import com.example.myapplication.data.repository.AssetRegionRepository
import com.example.myapplication.data.repository.RegionRepository
import com.example.myapplication.domain.RegionAnalyzer
import com.example.myapplication.domain.WelchPowellGraphColoring
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State UI untuk Aplikasi POP-u Map.
 * Default `displayMode` adalah `MapDisplayMode.GRAPH_COLORING` (Pewarnaan Graf Welch-Powell),
 * dengan pilihan kedua `MapDisplayMode.POPULATION_DENSITY` (Kepadatan Penduduk BPS 2026).
 */
data class MainUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val displayMode: MapDisplayMode = MapDisplayMode.GRAPH_COLORING,
    val regions: List<Region> = emptyList(),
    val filteredRegions: List<Region> = emptyList(),
    val searchQuery: String = "",
    val averages: RegionalAverages? = null,
    val graphSummary: GraphColoringSummary? = null,
    val regionStatuses: Map<String, DensityStatus> = emptyMap(),
    val selectedRegion: Region? = null,
    val selectedNeighbors: List<Region> = emptyList(),
    val analysisResult: RegionAnalysisResult? = null,
    val cameraTargetRegion: Region? = null,
    val cameraMoveRequestId: Long = 0L,
    val fitAllRequestId: Long = 0L,
    val sheetUpdateRequestId: Long = 0L
)

/**
 * ViewModel utama POP-u Map yang memuat data GeoJSON + BPS 2026 15 kecamatan,
 * menjalankan pewarnaan graf Welch-Powell & RegionAnalyzer, serta menyinkronkan peta dan Bottom Sheet.
 */
class MainViewModel(
    private val repository: RegionRepository,
    private val analyzer: RegionAnalyzer = RegionAnalyzer()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    init {
        loadRegions()
    }

    private fun loadRegions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val allRegions = repository.getAllRegions()
                val averages = analyzer.calculateRegionalAverages(allRegions)
                val graphSummary = WelchPowellGraphColoring.buildSummary(allRegions)
                val statusMap = allRegions.associate { region ->
                    region.id to analyzer.classifyRegion(region, averages)
                }

                // Pilih Majalaya (simpul pusat W5 dan kepadatan tertinggi) sebagai kecamatan awal
                val initialRegion = allRegions.firstOrNull { it.id == "majalaya" }
                    ?: allRegions.firstOrNull()

                val initialAnalysis = initialRegion?.let {
                    analyzer.analyzeRegion(it, allRegions)
                }
                val initialNeighbors = resolveNeighbors(initialRegion, allRegions)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        regions = allRegions,
                        filteredRegions = allRegions,
                        averages = averages,
                        graphSummary = graphSummary,
                        regionStatuses = statusMap,
                        selectedRegion = initialRegion,
                        selectedNeighbors = initialNeighbors,
                        analysisResult = initialAnalysis,
                        fitAllRequestId = 1L
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat data GeoJSON kecamatan."
                    )
                }
            }
        }
    }

    fun setDisplayMode(mode: MapDisplayMode) {
        if (_uiState.value.displayMode == mode) return
        _uiState.update { it.copy(displayMode = mode) }
    }

    fun selectRegion(
        region: Region,
        moveCamera: Boolean = true,
        openSheet: Boolean = true
    ) {
        val allRegions = _uiState.value.regions
        if (allRegions.isEmpty()) return

        val analysis = analyzer.analyzeRegion(region, allRegions)
        val neighbors = resolveNeighbors(region, allRegions)
        _uiState.update { state ->
            state.copy(
                selectedRegion = region,
                selectedNeighbors = neighbors,
                analysisResult = analysis,
                cameraTargetRegion = if (moveCamera) region else state.cameraTargetRegion,
                cameraMoveRequestId = if (moveCamera) state.cameraMoveRequestId + 1 else state.cameraMoveRequestId,
                sheetUpdateRequestId = if (openSheet) state.sheetUpdateRequestId + 1 else state.sheetUpdateRequestId
            )
        }
    }

    fun onRecommendationClick(recommendation: RegionRecommendation) {
        selectRegion(recommendation.region, moveCamera = true, openSheet = false)
        viewModelScope.launch {
            _userMessage.emit("Kamera diarahkan ke ${recommendation.region.name}")
        }
    }

    fun onNeighborRegionClick(neighbor: Region) {
        selectRegion(neighbor, moveCamera = true, openSheet = false)
        viewModelScope.launch {
            _userMessage.emit("Kamera diarahkan ke ${neighbor.name} (Simpul ${neighbor.nodeNumber})")
        }
    }

    fun onSearchQueryChange(query: String) {
        val allRegions = _uiState.value.regions
        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            allRegions
        } else {
            allRegions.filter {
                it.name.contains(trimmed, ignoreCase = true) ||
                    it.description.contains(trimmed, ignoreCase = true) ||
                    it.nodeNumber.toString() == trimmed
            }
        }
        _uiState.update {
            it.copy(
                searchQuery = query,
                filteredRegions = filtered
            )
        }
    }

    fun fitAllRegions() {
        _uiState.update {
            it.copy(fitAllRequestId = it.fitAllRequestId + 1)
        }
    }

    private fun resolveNeighbors(region: Region?, allRegions: List<Region>): List<Region> {
        if (region == null) return emptyList()
        val byId = allRegions.associateBy { it.id }
        return region.neighborIds.mapNotNull { byId[it] }
    }
}

/**
 * Factory untuk instansiasi MainViewModel dengan AssetRegionRepository.
 */
class MainViewModelFactory(
    private val context: Context,
    private val repository: RegionRepository = AssetRegionRepository(context.applicationContext),
    private val analyzer: RegionAnalyzer = RegionAnalyzer()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository, analyzer) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
