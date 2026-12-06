package com.example.myapplication.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.myapplication.data.model.DensityStatus
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.RegionAnalysisResult
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.util.Locale

// ==========================================================================================
// KONFIGURASI API KEY CARTO RESMI (OSMDroid)
// ==========================================================================================
const val CARTO_API_KEY = "cb1_5cwh_1_27e4320b995fc25f59d07d59"

/**
 * Layar Peta OSMDroid untuk Pemetaan Demografi Wilayah:
 * - Merender setiap wilayah sebagai Polygon dengan warna dinamis (Merah/Oranye = Padat, Hijau = Lengang).
 * - Menampilkan garis koneksi Haversine ke desa rekomendasi sekitar.
 * - Mendukung klik poligon maupun ketukan peta serta animasi kamera ke desa yang dipilih.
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
    onMapTap: (Double, Double) -> Unit,
    onFitAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    remember(context) {
        val sharedPrefs = context.getSharedPreferences("tracksum_osmdroid_pref", Context.MODE_PRIVATE)
        val osmdroidDir = File(context.cacheDir, "osmdroid")
        val purgeTag = "cache_purge_carto_auth_v5"
        val isPurged = sharedPrefs.getBoolean(purgeTag, false)
        if (!isPurged) {
            osmdroidDir.deleteRecursively()
            sharedPrefs.edit().putBoolean(purgeTag, true).apply()
        }

        Configuration.getInstance().apply {
            load(context, sharedPrefs)
            userAgentValue = "TrackSum-Demografi-Bandung/1.0 (android-app)"
            osmdroidBasePath = osmdroidDir
            osmdroidTileCache = File(osmdroidDir, "tiles")
        }
        true
    }

    val activeTileSource = remember(CARTO_API_KEY) {
        if (CARTO_API_KEY.isNotBlank() && CARTO_API_KEY != "APIKEY_CARTO") {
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
            controller.setZoom(13.0)
            controller.setCenter(GeoPoint(-6.8780, 107.6260))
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

    // Render ulang Polygon wilayah, garis koneksi rekomendasi, dan Marker label
    LaunchedEffect(regions, selectedRegion?.id, analysisResult, regionStatuses) {
        mapView.overlays.clear()

        // 1. Listener ketukan peta (fallback jika pengguna mengetuk luar/dalam poligon)
        val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                onMapTap(p.latitude, p.longitude)
                return true
            }

            override fun longPressHelper(p: GeoPoint): Boolean {
                onMapTap(p.latitude, p.longitude)
                return true
            }
        })
        mapView.overlays.add(eventsOverlay)

        val recommendedIds = analysisResult?.recommendations?.map { it.region.id }?.toSet() ?: emptySet()

        // 2. Render Polygon untuk setiap wilayah dengan kode warna dinamis
        for (region in regions) {
            val status = regionStatuses[region.id] ?: DensityStatus.BELOW_AVERAGE
            val isSelected = selectedRegion?.id == region.id
            val isRecommended = region.id in recommendedIds

            val fillHex = when {
                isSelected && status == DensityStatus.ABOVE_AVERAGE -> "#99E53935"
                isSelected && status == DensityStatus.BELOW_AVERAGE -> "#9943A047"
                isRecommended && status == DensityStatus.BELOW_AVERAGE -> "#7566BB6A"
                isRecommended && status == DensityStatus.ABOVE_AVERAGE -> "#75FB8C00"
                else -> status.polygonFillHex
            }

            val strokeHex = when {
                isSelected -> "#1A237E"
                isRecommended -> "#FF8F00"
                else -> status.polygonStrokeHex
            }

            val polygon = Polygon(mapView).apply {
                points = region.polygonPoints.map { GeoPoint(it.latitude, it.longitude) }
                fillPaint.color = android.graphics.Color.parseColor(fillHex)
                outlinePaint.color = android.graphics.Color.parseColor(strokeHex)
                outlinePaint.strokeWidth = when {
                    isSelected -> 8f
                    isRecommended -> 6f
                    else -> 3.5f
                }
                title = region.name
                snippet = "${status.label} • ${region.density.toInt()} jiwa/km²"
                setOnClickListener { _, _, _ ->
                    onRegionClick(region)
                    true
                }
            }
            mapView.overlays.add(polygon)
        }

        // 3. Gambar garis penghubung putus-putus ke desa rekomendasi sekitar
        if (selectedRegion != null && analysisResult != null) {
            val startPoint = GeoPoint(
                selectedRegion.centerLatLng.latitude,
                selectedRegion.centerLatLng.longitude
            )
            for (rec in analysisResult.recommendations) {
                val endPoint = GeoPoint(
                    rec.region.centerLatLng.latitude,
                    rec.region.centerLatLng.longitude
                )
                val connector = Polyline(mapView).apply {
                    setPoints(listOf(startPoint, endPoint))
                    outlinePaint.color = android.graphics.Color.parseColor("#1565C0")
                    outlinePaint.strokeWidth = 6f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.pathEffect = DashPathEffect(floatArrayOf(18f, 14f), 0f)
                    title = "${selectedRegion.name} ↔ ${rec.region.name}"
                    snippet = String.format(Locale.getDefault(), "Jarak Haversine: %.2f km", rec.distanceKm)
                }
                mapView.overlays.add(connector)
            }
        }

        // 4. Marker pusat wilayah (nama & status warna)
        for (region in regions) {
            val status = regionStatuses[region.id] ?: DensityStatus.BELOW_AVERAGE
            val isSelected = selectedRegion?.id == region.id
            val isRecommended = region.id in recommendedIds
            val recDistance = analysisResult?.recommendations
                ?.firstOrNull { it.region.id == region.id }
                ?.distanceKm

            val bgColor = when {
                status == DensityStatus.ABOVE_AVERAGE -> android.graphics.Color.parseColor("#D32F2F")
                else -> android.graphics.Color.parseColor("#2E7D32")
            }

            val badgeText = when {
                isSelected -> "★ ${region.name.removePrefix("Desa ").removePrefix("Kelurahan ")}"
                isRecommended && recDistance != null ->
                    "${region.name.removePrefix("Desa ").removePrefix("Kelurahan ")} (${String.format(Locale.US, "%.1f", recDistance)} km)"
                else -> region.name.removePrefix("Desa ").removePrefix("Kelurahan ")
            }

            val marker = Marker(mapView).apply {
                position = GeoPoint(region.centerLatLng.latitude, region.centerLatLng.longitude)
                title = region.name
                snippet = "${status.label} • ${region.density.toInt()} jiwa/km²"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = createRegionBadgeDrawable(
                    context = context,
                    label = badgeText,
                    bgColor = bgColor,
                    isHighlighted = isSelected || isRecommended
                )
                setOnMarkerClickListener { _, _ ->
                    onRegionClick(region)
                    true
                }
            }
            mapView.overlays.add(marker)
        }

        mapView.invalidate()
    }

    // Animasi kamera saat user memilih desa dari Bottom Sheet / kartu rekomendasi
    LaunchedEffect(cameraMoveRequestId) {
        if (cameraMoveRequestId > 0L && cameraTargetRegion != null) {
            val targetGeo = GeoPoint(
                cameraTargetRegion.centerLatLng.latitude,
                cameraTargetRegion.centerLatLng.longitude
            )
            mapView.controller.animateTo(targetGeo, 14.3, 650L)
        }
    }

    // Zoom bounding box agar seluruh 10 poligon wilayah terlihat di layar
    LaunchedEffect(fitAllRequestId, regions) {
        if (fitAllRequestId > 0L && regions.isNotEmpty()) {
            val allGeoPoints = regions.flatMap { r ->
                r.polygonPoints.map { GeoPoint(it.latitude, it.longitude) }
            }
            if (allGeoPoints.size >= 2) {
                mapView.post {
                    try {
                        val minLat = allGeoPoints.minOf { it.latitude }
                        val maxLat = allGeoPoints.maxOf { it.latitude }
                        val minLng = allGeoPoints.minOf { it.longitude }
                        val maxLng = allGeoPoints.maxOf { it.longitude }

                        val latPad = (maxLat - minLat).coerceAtLeast(0.01) * 0.22
                        val lngPad = (maxLng - minLng).coerceAtLeast(0.01) * 0.18

                        val box = BoundingBox(
                            maxLat + latPad,
                            maxLng + lngPad,
                            minLat - latPad,
                            minLng - lngPad
                        )
                        mapView.zoomToBoundingBox(box, true, 60)
                    } catch (e: Exception) {
                        mapView.controller.setCenter(GeoPoint(-6.8780, 107.6260))
                        mapView.controller.setZoom(13.0)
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
                Icon(Icons.Default.CenterFocusStrong, contentDescription = "Tampilkan Semua Wilayah")
            }
        }
    }
}

/**
 * Membuat label badge ringkas di pusat setiap poligon wilayah pada peta OSMDroid.
 */
private fun createRegionBadgeDrawable(
    context: Context,
    label: String,
    bgColor: Int,
    isHighlighted: Boolean
): Drawable {
    val density = context.resources.displayMetrics.density
    val textSizePx = (if (isHighlighted) 11.5f else 10f) * density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = textSizePx
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    val textWidth = textPaint.measureText(label)
    val horizontalPad = 10f * density
    val verticalPad = 5f * density
    val width = (textWidth + horizontalPad * 2).toInt().coerceAtLeast((40 * density).toInt())
    val height = (textSizePx + verticalPad * 2).toInt().coerceAtLeast((22 * density).toInt())

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
        style = Paint.Style.FILL
    }
    val rect = android.graphics.RectF(2f, 2f, width - 2f, height - 2f)
    val cornerRadius = height / 2f
    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isHighlighted) android.graphics.Color.YELLOW else android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = (if (isHighlighted) 2.5f else 1.5f) * density
    }
    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)

    val textY = (height / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
    canvas.drawText(label, width / 2f, textY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}
