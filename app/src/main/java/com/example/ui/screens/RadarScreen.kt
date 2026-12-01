package com.example.ui.screens
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.RadarFrame
import com.example.ui.map3d.MapViewLifecycleState
import com.example.ui.map3d.OPENFREEMAP_LIBERTY_STYLE
import com.example.ui.map3d.SafeMapView
import com.example.ui.theme.RainTealAccent
import com.example.ui.theme.SkyCyanPrimary
import com.example.ui.theme.SkyDeepNavy
import com.example.ui.theme.SkyIndigoActive
import com.example.ui.theme.SkyObsidian
import com.example.ui.theme.SunGoldAccent
import com.example.ui.viewmodel.WeatherUiState
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet

private const val RADAR_SOURCE_ID = "rainviewer-radar-src"
private const val RADAR_LAYER_ID = "rainviewer-radar-layer"
private const val RADAR_DEFAULT_ZOOM = 7.4
private const val RAINVIEWER_MAX_NATIVE_ZOOM = 7f

@Composable
fun RadarScreen(
    uiState: WeatherUiState,
    bottomContentPadding: Dp,
    onBackHome: () -> Unit,
    onRefreshRadar: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeLoc = uiState.weatherBundle?.location
    val lat = activeLoc?.latitude ?: 33.2000
    val lon = activeLoc?.longitude ?: -117.2425
    val frames = uiState.radarFrames

    var selectedIndex by remember(frames.size) {
        mutableIntStateOf((frames.size - 1).coerceAtLeast(0))
    }
    var isPlaying by remember { mutableStateOf(false) }
    var showLegendAndLayers by remember { mutableStateOf(true) }
    var radarOpacity by remember { mutableFloatStateOf(0.78f) }

    LaunchedEffect(isPlaying, frames.size) {
        if (isPlaying && frames.isNotEmpty()) {
            while (isPlaying) {
                delay(750L)
                selectedIndex = (selectedIndex + 1) % frames.size
            }
        }
    }

    val lifecycleState = remember {
        MapLibre.getInstance(context.applicationContext)
        val options = MapLibreMapOptions.createFromAttributes(context, null)
            .textureMode(false)
        val view = SafeMapView(context, options)
        MapViewLifecycleState(view).also { state ->
            state.create()
            view.onBeforeDetach = {
                state.stop()
            }
        }
    }
    val mapView = lifecycleState.mapView

    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleLoaded by remember { mutableStateOf(false) }
    var pinScreenPos by remember { mutableStateOf<Offset?>(null) }
    val latestTarget by rememberUpdatedState(LatLng(lat, lon))

    DisposableEffect(lifecycleOwner, lifecycleState) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> lifecycleState.start()
                Lifecycle.Event.ON_RESUME -> lifecycleState.resume()
                Lifecycle.Event.ON_PAUSE -> lifecycleState.pause()
                Lifecycle.Event.ON_STOP -> lifecycleState.stop()
                Lifecycle.Event.ON_DESTROY -> {
                    styleLoaded = false
                    mapInstance = null
                    lifecycleState.destroy()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            styleLoaded = false
            mapInstance = null
            lifecycleState.destroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            if (lifecycleState.destroyed) return@getMapAsync
            mapInstance = map
            map.uiSettings.apply {
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                isCompassEnabled = false
                setAttributionMargins(20, 0, 0, 20)
                setLogoMargins(20, 0, 0, 20)
            }
            map.setStyle(Style.Builder().fromUri(OPENFREEMAP_LIBERTY_STYLE)) { style ->
                if (lifecycleState.destroyed) return@setStyle
                styleLoaded = true
                applyRadarDarkStyle(style)
                map.cameraPosition = CameraPosition.Builder()
                    .target(latestTarget)
                    .zoom(RADAR_DEFAULT_ZOOM)
                    .tilt(0.0)
                    .build()
                val pt = map.projection.toScreenLocation(latestTarget)
                pinScreenPos = Offset(pt.x, pt.y)
            }
            map.addOnCameraMoveListener {
                if (lifecycleState.destroyed) return@addOnCameraMoveListener
                val pt = map.projection.toScreenLocation(latestTarget)
                pinScreenPos = Offset(pt.x, pt.y)
            }
        }
    }

    LaunchedEffect(lat, lon, mapInstance) {
        val map = mapInstance ?: return@LaunchedEffect
        if (lifecycleState.destroyed) return@LaunchedEffect
        val target = LatLng(lat, lon)
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder().target(target).zoom(RADAR_DEFAULT_ZOOM).tilt(0.0).build()
            ),
            700
        )
        val pt = map.projection.toScreenLocation(target)
        pinScreenPos = Offset(pt.x, pt.y)
    }

    // Update RainViewer live raster tile layer on MapLibre whenever frame or opacity changes
    val currentFrame: RadarFrame? = frames.getOrNull(selectedIndex)
    LaunchedEffect(styleLoaded, currentFrame?.tileUrlTemplate, radarOpacity) {
        val map = mapInstance ?: return@LaunchedEffect
        if (!styleLoaded || lifecycleState.destroyed) return@LaunchedEffect
        map.getStyle { style ->
            if (lifecycleState.destroyed) return@getStyle
            style.removeLayer(RADAR_LAYER_ID)
            style.removeSource(RADAR_SOURCE_ID)
            if (currentFrame != null) {
                val tileSet = TileSet("2.1.0", currentFrame.tileUrlTemplate).apply {
                    minZoom = 0f
                    maxZoom = RAINVIEWER_MAX_NATIVE_ZOOM
                }
                val source = RasterSource(RADAR_SOURCE_ID, tileSet, 256)
                val layer = RasterLayer(RADAR_LAYER_ID, RADAR_SOURCE_ID).apply {
                    setProperties(PropertyFactory.rasterOpacity(radarOpacity))
                }
                style.addSource(source)
                val firstSymbolId = style.layers.firstOrNull { it is SymbolLayer }?.id
                if (firstSymbolId != null) {
                    style.addLayerBelow(layer, firstSymbolId)
                } else {
                    style.addLayer(layer)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SkyObsidian, SkyDeepNavy)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = bottomContentPadding)
    ) {
        // Header Row: Back | "Weather Radar" | Refresh
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBackHome,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("radar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Home",
                    tint = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Weather Radar",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                if (activeLoc != null) {
                    Text(
                        text = activeLoc.displayTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onRefreshRadar,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("radar_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh radar frames",
                    tint = SkyCyanPrimary
                )
            }
        }

        // Play/Pause + Timeline Scrubber Bar (matching iOS mockup)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF131724),
            border = BorderStroke(1.dp, Color(0x24FFFFFF)),
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = SkyIndigoActive,
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.testTag("radar_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause radar" else "Play radar",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val maxIdx = (frames.size - 1).coerceAtLeast(1)
                Slider(
                    value = selectedIndex.coerceIn(0, maxIdx).toFloat(),
                    onValueChange = {
                        isPlaying = false
                        selectedIndex = it.toInt().coerceIn(0, maxIdx)
                    },
                    valueRange = 0f..maxIdx.toFloat(),
                    steps = (frames.size - 2).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = SkyIndigoActive,
                        inactiveTrackColor = Color(0xFF283047)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("radar_timeline_slider")
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = currentFrame?.timeLabel ?: "Now",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }

        // Interactive MapLibre Radar Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            AndroidView(
                factory = { mapView },
                onRelease = {
                    styleLoaded = false
                    mapInstance = null
                    lifecycleState.destroy()
                },
                modifier = Modifier.fillMaxSize()
            )

            // Glowing GPS/ZIP center dot over radar
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = pinScreenPos ?: Offset(size.width * 0.5f, size.height * 0.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x663FA8FF), Color.Transparent),
                        center = center,
                        radius = 36f
                    ),
                    radius = 36f,
                    center = center
                )
                drawCircle(color = Color.White, radius = 10f, center = center)
                drawCircle(color = Color(0xFF1A8BFF), radius = 7f, center = center)
            }

            // Right-edge floating Layer & Recenter buttons (matching mockup)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xD8121623),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = { showLegendAndLayers = !showLegendAndLayers },
                        modifier = Modifier.testTag("radar_layers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Toggle radar legend",
                            tint = Color.White
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xD8121623),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = {
                            mapInstance?.animateCamera(
                                CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder()
                                        .target(LatLng(lat, lon))
                                        .zoom(RADAR_DEFAULT_ZOOM)
                                        .build()
                                ),
                                600
                            )
                        },
                        modifier = Modifier.testTag("radar_recenter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Recenter radar map",
                            tint = SkyCyanPrimary
                        )
                    }
                }
            }

            // Bottom-Left Precipitation Intensity Legend Pill
            if (showLegendAndLayers) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xD8121623),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadarLegendItem("Light", RainTealAccent)
                        RadarLegendItem("Mod", SunGoldAccent)
                        RadarLegendItem("Heavy", Color(0xFFFF595E))
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}

private fun applyRadarDarkStyle(style: Style) {
    val bgColor = 0xFF0A0F1A.toInt()
    val landColor = 0xFF121A29.toInt()
    val parkColor = 0xFF102422.toInt()
    val waterColor = 0xFF071122.toInt()
    val buildingColor = 0xFF1B263B.toInt()
    val roadColor = 0xFF28354D.toInt()
    val highwayColor = 0xFF425575.toInt()
    val boundaryColor = 0x557EA6E0
    val labelColor = 0xFFF1F6FF.toInt()
    val haloColor = 0xFF070B14.toInt()

    for (layer in style.layers) {
        val id = layer.id.lowercase()
        when (layer) {
            is BackgroundLayer -> layer.setProperties(PropertyFactory.backgroundColor(bgColor))
            is FillExtrusionLayer -> layer.setProperties(
                PropertyFactory.fillExtrusionColor(buildingColor),
                PropertyFactory.fillExtrusionOpacity(0.55f)
            )
            is FillLayer -> {
                val fill = when {
                    "water" in id -> waterColor
                    "park" in id || "grass" in id || "wood" in id || "forest" in id -> parkColor
                    "building" in id -> buildingColor
                    else -> landColor
                }
                layer.setProperties(PropertyFactory.fillColor(fill))
            }
            is LineLayer -> {
                val line = when {
                    "water" in id || "river" in id -> waterColor
                    "motorway" in id || "trunk" in id || "primary" in id -> highwayColor
                    "boundary" in id || "border" in id -> boundaryColor
                    else -> roadColor
                }
                layer.setProperties(PropertyFactory.lineColor(line))
            }
            is SymbolLayer -> layer.setProperties(
                PropertyFactory.textColor(labelColor),
                PropertyFactory.textHaloColor(haloColor)
            )
        }
    }
}
