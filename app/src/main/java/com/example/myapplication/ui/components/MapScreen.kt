package com.example.myapplication.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.RegionAnalysisResult
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

// ==========================================================================================
// KONFIGURASI API KEY CARTO RESMI (OSMDroid)
// ==========================================================================================
const val CARTO_API_KEY = "cb1_5cwh_1_27e4320b995fc25f59d07d59"

/**
 * Layar Peta OSMDroid untuk POP-u Map (15 Kecamatan Kabupaten Bandung):
 * - Merender setiap kecamatan menggunakan `Polygon` atau `FolderOverlay` (untuk `MultiPolygon`)
 *   dengan batas koordinat asli GeoJSON, garis tepi tegas (`strokeWidth = 3f`), dan warna isian
 *   transparan berdasarkan status kepadatan.
 * - Tidak memblokir gestur pan/zoom peta; hanya membuka/memperbarui Bottom Sheet saat poligon diklik.
 * - Menampilkan highlight kuning/tebal pada kecamatan yang sedang diklik dan garis Haversine
 *   ke 3 kecamatan rekomendasi terdekat.
 */
@Composable
fun MapScreen(
    regions: List<Region>,
    regionStatuses: Map<String, DensityStatus>,
    selectedRegion: Region?,
    analysisResult: RegionAnalysisResult?,
    cameraTargetRegion: Region?,
    cameraMoveRequestId: Long,
    fitAllRequestId: Long,
    onRegionClick: (Region) -> Unit,
    onFitAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestOnRegionClick by rememberUpdatedState(onRegionClick)

    remember(context) {
        val sharedPrefs = context.getSharedPreferences("popumap_osmdroid_pref", Context.MODE_PRIVATE)
        val osmdroidDir = File(context.cacheDir, "osmdroid")
        val purgeTag = "cache_purge_carto_auth_v5"
        val isPurged = sharedPrefs.getBoolean(purgeTag, false)
        if (!isPurged) {
            osmdroidDir.deleteRecursively()
            sharedPrefs.edit().putBoolean(purgeTag, true).apply()
        }

        Configuration.getInstance().apply {
            load(context, sharedPrefs)
            userAgentValue = "PopUMap-Bandung-Demografi/1.0 (android-app)"
            osmdroidBasePath = osmdroidDir
            osmdroidTileCache = File(osmdroidDir, "tiles")
        }
        true
    }

    val activeTileSource = remember(CARTO_API_KEY) {
        if (CARTO_API_KEY.isNotBlank()) {
            XYTileSource(
                "CartoVoyagerAuth_" + CARTO_API_KEY.hashCode(),
                1, 20, 256, ".png?key=$CARTO_API_KEY",
                arrayOf(
                    "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
                    "https://b.basemaps.cartocdn.com/rastertiles/voyager/",
                    "https://c.basemaps.cartocdn.com/rastertiles/voyager/",
                    "https://d.basemaps.cartocdn.com/rastertiles/voyager/"
                ),
                "© OpenStreetMap contributors, © CARTO"
            )
        } else {
            TileSourceFactory.MAPNIK
        }
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(activeTileSource)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(11.3)
            controller.setCenter(GeoPoint(-7.0350, 107.7650))
        }
    }

    LaunchedEffect(activeTileSource) {
        mapView.tileProvider.clearTileCache()
        mapView.setTileSource(activeTileSource)
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
        }
    }

    // Cache overlay poligon per kecamatan agar 31.000+ titik GeoJSON tidak dibuat ulang setiap klik
    val regionPolygonsCache = remember { mutableMapOf<String, List<Polygon>>() }
    val dynamicOverlays = remember { mutableListOf<Overlay>() }

    // Bangun overlay Polygon / FolderOverlay sekali ketika daftar `regions` berubah
    LaunchedEffect(regions) {
        mapView.overlays.clear()
        regionPolygonsCache.clear()
        dynamicOverlays.clear()

        for (region in regions) {
            val childPolygons = region.polygons.map { ringPoints ->
                Polygon(mapView).apply {
                    points = ringPoints
                    title = region.name
                    snippet = "${region.density.roundToInt()} jiwa/km²"
                    setOnClickListener { _, _, _ ->
                        latestOnRegionClick(region)
                        true
                    }
                }
            }

            regionPolygonsCache[region.id] = childPolygons

            if (childPolygons.size > 1) {
                // MultiPolygon: bungkus ke dalam FolderOverlay agar seluruh bagian kecamatan terkelola rapi
                val folder = FolderOverlay().apply {
                    name = region.name
                    childPolygons.forEach { add(it) }
                }
                mapView.overlays.add(folder)
            } else {
                childPolygons.firstOrNull()?.let { mapView.overlays.add(it) }
            }
        }

        mapView.invalidate()
    }

    // Perbarui warna poligon, highlight kuning saat diklik, garis Haversine, dan badge centroid
    LaunchedEffect(regions, selectedRegion?.id, analysisResult, regionStatuses) {
        if (regions.isEmpty()) return@LaunchedEffect

        // Hapus overlay dinamis sebelumnya (garis koneksi & marker centroid)
        if (dynamicOverlays.isNotEmpty()) {
            mapView.overlays.removeAll(dynamicOverlays.toSet())
            dynamicOverlays.clear()
        }

        val recommendedIds = analysisResult?.recommendations?.map { it.region.id }?.toSet() ?: emptySet()

        // 1. Update style warna & ketebalan garis tepi tiap poligon kecamatan
        for (region in regions) {
            val status = regionStatuses[region.id] ?: DensityStatus.BELOW_AVERAGE
            val isSelected = selectedRegion?.id == region.id
            val isRecommended = region.id in recommendedIds

            val fillHex = when {
                isSelected -> status.polygonSelectedFillHex
                isRecommended && status == DensityStatus.BELOW_AVERAGE -> "#7343A047"
                isRecommended && status == DensityStatus.ABOVE_AVERAGE -> "#73FB8C00"
                else -> status.polygonFillHex
            }
            val strokeHex = when {
                isSelected -> "#FFD600" // Highlight kuning tegas saat sedang diklik
                isRecommended -> "#1565C0"
                else -> status.polygonStrokeHex
            }
            val strokeWidthPx = when {
                isSelected -> 7f
                isRecommended -> 4.5f
                else -> 3f
            }

            regionPolygonsCache[region.id]?.forEach { polygon ->
                polygon.fillPaint.color = fillHex.toColorInt()
                polygon.outlinePaint.color = strokeHex.toColorInt()
                polygon.outlinePaint.strokeWidth = strokeWidthPx
            }
        }

        // 2. Gambar garis penghubung putus-putus (Haversine antar-centroid) ke 3 kecamatan rekomendasi
        if (selectedRegion != null && analysisResult != null) {
            for (rec in analysisResult.recommendations) {
                val connector = Polyline(mapView).apply {
                    setPoints(listOf(selectedRegion.centroid, rec.region.centroid))
                    outlinePaint.color = "#1565C0".toColorInt()
                    outlinePaint.strokeWidth = 5.5f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.pathEffect = DashPathEffect(floatArrayOf(18f, 14f), 0f)
                    title = "${selectedRegion.name} ↔ ${rec.region.name}"
                    snippet = String.format(Locale.getDefault(), "Jarak Haversine: %.2f km", rec.distanceKm)
                }
                dynamicOverlays.add(connector)
                mapView.overlays.add(connector)
            }
        }

        // 3. Tambahkan badge label pada centroid setiap kecamatan
        for (region in regions) {
            val status = regionStatuses[region.id] ?: DensityStatus.BELOW_AVERAGE
            val isSelected = selectedRegion?.id == region.id
            val isRecommended = region.id in recommendedIds
            val recDistance = analysisResult?.recommendations
                ?.firstOrNull { it.region.id == region.id }
                ?.distanceKm

            val bgColor = if (status == DensityStatus.ABOVE_AVERAGE) {
                "#D32F2F".toColorInt()
            } else {
                "#2E7D32".toColorInt()
            }

            val shortName = region.name.removePrefix("Kecamatan ").trim()
            val badgeText = when {
                isSelected -> "★ $shortName"
                isRecommended && recDistance != null ->
                    "$shortName (${String.format(Locale.US, "%.1f", recDistance)} km)"
                else -> shortName
            }

            val marker = Marker(mapView).apply {
                position = region.centroid
                title = region.name
                snippet = "${status.label} • ${region.density.roundToInt()} jiwa/km²"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = createRegionBadgeDrawable(
                    context = context,
                    label = badgeText,
                    bgColor = bgColor,
                    isSelected = isSelected,
                    isRecommended = isRecommended
                )
                setOnMarkerClickListener { _, _ ->
                    latestOnRegionClick(region)
                    true
                }
            }
            dynamicOverlays.add(marker)
            mapView.overlays.add(marker)
        }

        mapView.invalidate()
    }

    // Animasi kamera menuju centroid kecamatan yang dipilih (misal saat klik kartu rekomendasi)
    LaunchedEffect(cameraMoveRequestId) {
        if (cameraMoveRequestId > 0L && cameraTargetRegion != null) {
            mapView.controller.animateTo(cameraTargetRegion.centroid, 12.2, 650L)
        }
    }

    // Zoom bounding box agar seluruh 15 kecamatan Kabupaten Bandung tampil utuh di peta
    LaunchedEffect(fitAllRequestId, regions) {
        if (fitAllRequestId > 0L && regions.isNotEmpty()) {
            val allGeoPoints = regions.flatMap { it.polygons.flatten() }
            if (allGeoPoints.size >= 2) {
                mapView.post {
                    try {
                        val minLat = allGeoPoints.minOf { it.latitude }
                        val maxLat = allGeoPoints.maxOf { it.latitude }
                        val minLng = allGeoPoints.minOf { it.longitude }
                        val maxLng = allGeoPoints.maxOf { it.longitude }

                        val latPad = (maxLat - minLat).coerceAtLeast(0.02) * 0.14
                        val lngPad = (maxLng - minLng).coerceAtLeast(0.02) * 0.12

                        val box = BoundingBox(
                            maxLat + latPad,
                            maxLng + lngPad,
                            minLat - latPad,
                            minLng - lngPad
                        )
                        mapView.zoomToBoundingBox(box, true, 48)
                    } catch (_: Exception) {
                        mapView.controller.setCenter(GeoPoint(-7.0350, 107.7650))
                        mapView.controller.setZoom(11.3)
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        MapControls(
            onZoomIn = { mapView.controller.zoomIn() },
            onZoomOut = { mapView.controller.zoomOut() },
            onFitAll = onFitAllClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 16.dp)
        )
    }
}

@Composable
private fun MapControls(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onFitAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(
                onClick = onZoomIn,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Icon(Icons.Default.Add, contentDescription = "Perbesar Peta")
            }

            SmallFloatingActionButton(
                onClick = onZoomOut,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Perkecil Peta")
            }

            FloatingActionButton(
                onClick = onFitAll,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(Icons.Default.CenterFocusStrong, contentDescription = "Tampilkan 15 Kecamatan")
            }
        }
    }
}

/**
 * Membuat label badge ringkas di centroid masing-masing kecamatan.
 */
private fun createRegionBadgeDrawable(
    context: Context,
    label: String,
    bgColor: Int,
    isSelected: Boolean,
    isRecommended: Boolean
): Drawable {
    val density = context.resources.displayMetrics.density
    val textSizePx = (if (isSelected || isRecommended) 11f else 9.5f) * density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = textSizePx
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    val textWidth = textPaint.measureText(label)
    val horizontalPad = 8f * density
    val verticalPad = 4f * density
    val width = (textWidth + horizontalPad * 2).toInt().coerceAtLeast((36 * density).toInt())
    val height = (textSizePx + verticalPad * 2).toInt().coerceAtLeast((20 * density).toInt())

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
        style = Paint.Style.FILL
    }
    val rect = RectF(2f, 2f, width - 2f, height - 2f)
    val cornerRadius = height / 2f
    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = when {
            isSelected -> android.graphics.Color.YELLOW
            isRecommended -> "#90CAF9".toColorInt()
            else -> android.graphics.Color.WHITE
        }
        style = Paint.Style.STROKE
        strokeWidth = (if (isSelected) 2.5f else 1.5f) * density
    }
    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)

    val textY = (height / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
    canvas.drawText(label, width / 2f, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}
