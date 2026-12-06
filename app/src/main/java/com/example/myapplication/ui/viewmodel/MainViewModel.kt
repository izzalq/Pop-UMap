package com.example.myapplication.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.RegionAnalysisResult
import com.example.myapplication.data.model.RegionRecommendation
import com.example.myapplication.data.model.RegionalAverages
import com.example.myapplication.data.repository.MockRegionRepository
import com.example.myapplication.data.repository.RegionRepository
import com.example.myapplication.domain.RegionAnalyzer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State UI untuk Aplikasi Pemetaan Demografi & Rekomendasi Pemerataan Wilayah.
 */
data class MainUiState(
    val regions: List<Region> = emptyList(),
    val filteredRegions: List<Region> = emptyList(),
    val searchQuery: String = "",
    val averages: RegionalAverages? = null,
    val regionStatuses: Map<String, DensityStatus> = emptyMap(),
    val selectedRegion: Region? = null,
    val analysisResult: RegionAnalysisResult? = null,
    val cameraTargetRegion: Region? = null,
    val cameraMoveRequestId: Long = 0L,
    val fitAllRequestId: Long = 0L
)

/**
 * ViewModel utama yang menghubungkan RegionRepository, RegionAnalyzer, Peta OSMDroid,
 * dan Bottom Sheet analisis demografi.
 */
class MainViewModel(
    private val repository: RegionRepository = MockRegionRepository(),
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
        val allRegions = repository.getAllRegions()
        val averages = analyzer.calculateRegionalAverages(allRegions)
        val statusMap = allRegions.associate { region ->
            region.id to analyzer.classifyRegion(region, averages)
        }

        // Pilih wilayah padat pertama sebagai tampilan awal agar analisis langsung terlihat
        val initialRegion = allRegions.firstOrNull { statusMap[it.id] == DensityStatus.ABOVE_AVERAGE }
            ?: allRegions.firstOrNull()

        val initialAnalysis = initialRegion?.let {
            analyzer.analyzeRegion(it, allRegions)
        }

        _uiState.update {
            it.copy(
                regions = allRegions,
                filteredRegions = allRegions,
                averages = averages,
                regionStatuses = statusMap,
                selectedRegion = initialRegion,
                analysisResult = initialAnalysis,
                fitAllRequestId = 1L
            )
        }
    }

    fun selectRegion(region: Region, moveCamera: Boolean = true) {
        val allRegions = _uiState.value.regions
        if (allRegions.isEmpty()) return

        val analysis = analyzer.analyzeRegion(region, allRegions)
        _uiState.update { state ->
            state.copy(
                selectedRegion = region,
                analysisResult = analysis,
                cameraTargetRegion = if (moveCamera) region else state.cameraTargetRegion,
                cameraMoveRequestId = if (moveCamera) state.cameraMoveRequestId + 1 else state.cameraMoveRequestId
            )
        }
    }

    fun onMapTap(lat: Double, lng: Double) {
        val allRegions = _uiState.value.regions
        val target = analyzer.findRegionContainingOrNearest(lat, lng, allRegions)
        if (target != null) {
            selectRegion(target, moveCamera = true)
        }
    }

    fun onRecommendationClick(recommendation: RegionRecommendation) {
        selectRegion(recommendation.region, moveCamera = true)
        viewModelScope.launch {
            _userMessage.emit("Kamera dipindahkan ke ${recommendation.region.name}")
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
                    it.description.contains(trimmed, ignoreCase = true)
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
}

/**
 * Factory untuk instansiasi MainViewModel.
 */
class MainViewModelFactory(
    private val repository: RegionRepository = MockRegionRepository(),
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
