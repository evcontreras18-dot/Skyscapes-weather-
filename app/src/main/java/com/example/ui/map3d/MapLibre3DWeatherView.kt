package com.example.ui.map3d

import android.graphics.PointF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.CurrentWeather
import com.example.domain.model.RainIntensity
import com.example.domain.model.WeatherCategory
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
import org.maplibre.android.style.layers.SymbolLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val OPENFREEMAP_LIBERTY_STYLE = "https://tiles.openfreemap.org/styles/liberty"

@Stable
class MapLibreCameraController {
    internal var mapLibreMap: MapLibreMap? = null

    fun recenter(latitude: Double, longitude: Double) {
        val map = mapLibreMap ?: return
        val position = CameraPosition.Builder()
            .target(LatLng(latitude, longitude))
            .zoom(15.6)
            .tilt(46.0)
            .bearing(-15.0)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(position), 800)
    }

    fun zoomBy(delta: Double) {
        val map = mapLibreMap ?: return
        val current = map.cameraPosition
        val targetZoom = (current.zoom + delta).coerceIn(3.0, 19.0)
        val position = CameraPosition.Builder(current)
            .zoom(targetZoom)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(position), 260)
    }
}

private enum class MapLightingMood {
    SUNNY_DAY,
    OVERCAST_MIST,
    TWILIGHT_STORM
}

private fun resolveLightingMood(weather: CurrentWeather): MapLightingMood {
    return when {
        !weather.isDay ||
            weather.category == WeatherCategory.THUNDERSTORM ||
            weather.rainIntensity == RainIntensity.HEAVY -> MapLightingMood.TWILIGHT_STORM
        weather.rainIntensity != RainIntensity.NONE ||
            weather.category == WeatherCategory.OVERCAST ||
            weather.category == WeatherCategory.FOG ||
            weather.category == WeatherCategory.SNOW -> MapLightingMood.OVERCAST_MIST
        else -> MapLightingMood.SUNNY_DAY
    }
}

/**
 * Applies hardware-accelerated color grading directly to OpenFreeMap Liberty's GPU vector layers
 * (including real 3D extruded buildings and glowing arterial roads) with zero per-frame CPU cost.
 */
private fun applyAtmosphericMapStyle(style: Style, mood: MapLightingMood) {
    val bgColor: Int
    val landColor: Int
    val parkColor: Int
    val waterColor: Int
    val buildingColor: Int
    val extrusionColor: Int
    val majorRoadColor: Int
    val minorRoadColor: Int
    val labelColor: Int
    val haloColor: Int

    when (mood) {
        MapLightingMood.TWILIGHT_STORM -> {
            bgColor = 0xFF0A0F1C.toInt()
            landColor = 0xFF0E1424.toInt()
            parkColor = 0xFF0C1D1F.toInt()
            waterColor = 0xFF071226.toInt()
            buildingColor = 0xFF192236.toInt()
            extrusionColor = 0xFF23304A.toInt()
            majorRoadColor = 0xFF6E583B.toInt()
            minorRoadColor = 0xFF232E45.toInt()
            labelColor = 0xFFD9E4F5.toInt()
            haloColor = 0xFF070B14.toInt()
        }
        MapLightingMood.OVERCAST_MIST -> {
            bgColor = 0xFF182232.toInt()
            landColor = 0xFF1D283A.toInt()
            parkColor = 0xFF183133.toInt()
            waterColor = 0xFF10243C.toInt()
            buildingColor = 0xFF28364D.toInt()
            extrusionColor = 0xFF344561.toInt()
            majorRoadColor = 0xFF5A6D8A.toInt()
            minorRoadColor = 0xFF2E3D56.toInt()
            labelColor = 0xFFE6EEF9.toInt()
            haloColor = 0xFF111826.toInt()
        }
        MapLightingMood.SUNNY_DAY -> {
            bgColor = 0xFF1D2C40.toInt()
            landColor = 0xFF24354B.toInt()
            parkColor = 0xFF1E443E.toInt()
            waterColor = 0xFF13365C.toInt()
            buildingColor = 0xFF334763.toInt()
            extrusionColor = 0xFF42597A.toInt()
            majorRoadColor = 0xFF8C7A5B.toInt()
            minorRoadColor = 0xFF3B4F6B.toInt()
            labelColor = 0xFFF4F8FF.toInt()
            haloColor = 0xFF142033.toInt()
        }
    }

    for (layer in style.layers) {
        val id = layer.id.lowercase()
        when (layer) {
            is BackgroundLayer -> {
                layer.setProperties(PropertyFactory.backgroundColor(bgColor))
            }
            is FillExtrusionLayer -> {
                layer.setProperties(
                    PropertyFactory.fillExtrusionColor(extrusionColor),
                    PropertyFactory.fillExtrusionOpacity(0.90f)
                )
            }
            is FillLayer -> {
                val fill = when {
                    "water" in id -> waterColor
                    "park" in id || "grass" in id || "wood" in id || "forest" in id || "green" in id -> parkColor
                    "building" in id -> buildingColor
                    else -> landColor
                }
                layer.setProperties(PropertyFactory.fillColor(fill))
            }
            is LineLayer -> {
                val line = when {
                    "water" in id || "river" in id -> waterColor
                    "motorway" in id || "trunk" in id || "primary" in id || "secondary" in id -> majorRoadColor
                    "boundary" in id || "border" in id -> 0x445AB2FF
                    else -> minorRoadColor
                }
                layer.setProperties(PropertyFactory.lineColor(line))
            }
            is SymbolLayer -> {
                layer.setProperties(
                    PropertyFactory.textColor(labelColor),
                    PropertyFactory.textHaloColor(haloColor)
                )
            }
        }
    }
}

private class RainDrop2D(
    var xNorm: Float,
    var yNorm: Float,
    var speed: Float,
    var length: Float,
    var depthLayer: Int
)

private class GroundRipple(
    var xNorm: Float,
    var yNorm: Float,
    var age: Float,
    var maxAge: Float,
    var maxRadius: Float,
    var active: Boolean = false
)

private class WindStreamline(
    var xNorm: Float,
    var yNorm: Float,
    var speed: Float,
    var lengthPx: Float,
    var phase: Float,
    var waveAmp: Float
)

private class SnowFlake(
    var xNorm: Float,
    var yNorm: Float,
    var speed: Float,
    var radius: Float,
    var phase: Float
)

private class MistPuff(
    var xNorm: Float,
    var yNorm: Float,
    var radiusNorm: Float,
    var speedFactor: Float
)

private class SkyStar(
    val xNorm: Float,
    val yNorm: Float,
    val radius: Float,
    val phase: Float
)

/**
 * Zero-allocation 60fps atmospheric renderer.
 * All paths and brushes are reused across frames; only the Draw phase runs per frame.
 */
private class WeatherOverlaySim {
    val rng = Random(2026L)

    val rainDrops = List(160) {
        RainDrop2D(
            xNorm = rng.nextFloat(),
            yNorm = rng.nextFloat(),
            speed = 0.65f + rng.nextFloat() * 0.55f,
            length = 24f + rng.nextFloat() * 34f,
            depthLayer = it % 3
        )
    }

    val ripples = MutableList(36) {
        GroundRipple(0f, 0f, 0f, 0.5f, 18f, active = false)
    }
    var nextRipple = 0

    val windStreams = List(18) {
        WindStreamline(
            xNorm = rng.nextFloat(),
            yNorm = 0.16f + rng.nextFloat() * 0.64f,
            speed = 0.22f + rng.nextFloat() * 0.18f,
            lengthPx = 120f + rng.nextFloat() * 140f,
            phase = rng.nextFloat() * 6.28f,
            waveAmp = 6f + rng.nextFloat() * 12f
        )
    }

    val snowflakes = List(90) {
        SnowFlake(
            xNorm = rng.nextFloat(),
            yNorm = rng.nextFloat(),
            speed = 0.08f + rng.nextFloat() * 0.07f,
            radius = 2.4f + rng.nextFloat() * 2.8f,
            phase = rng.nextFloat() * 6.28f
        )
    }

    val mistPuffs = List(8) { idx ->
        MistPuff(
            xNorm = rng.nextFloat(),
            yNorm = 0.07f + (idx % 3) * 0.045f,
            radiusNorm = 0.16f + rng.nextFloat() * 0.12f,
            speedFactor = 0.55f + rng.nextFloat() * 0.6f
        )
    }

    val stars = List(42) {
        SkyStar(
            xNorm = rng.nextFloat(),
            yNorm = rng.nextFloat() * 0.22f,
            radius = 1.0f + rng.nextFloat() * 1.5f,
            phase = rng.nextFloat() * 6.28f
        )
    }

    // Reusable paths to avoid per-frame GC churn
    val sharedWindPath = Path()
    val sharedBoltMainPath = Path()
    val sharedBoltBranchPath = Path()
    val sharedPinPath = Path()
    val sharedMoonPath = Path()

    val boltMainPts = FloatArray(16) // 8 (x,y) pairs
    val boltBranchPts = FloatArray(6) // 3 (x,y) pairs

    var elapsedSec = 0f
    var lightningAlpha = 0f
    var lightningCooldown = 1.8f

    // Cached gradients rebuilt only when canvas size or weather mood changes
    var cachedW = -1f
    var cachedH = -1f
    var cachedMood: MapLightingMood? = null
    var cachedSkyBrush: Brush? = null
    var cachedPinHaloBrush: Brush? = null
    var cachedPinBodyBrush: Brush? = null
    var cachedSunGlowBrush: Brush? = null
    var cachedMoonGlowBrush: Brush? = null
    var cachedPinCenter = Offset.Zero

    fun ensureBrushes(w: Float, h: Float, mood: MapLightingMood, pin: Offset) {
        if (cachedW != w || cachedH != h || cachedMood != mood || cachedSkyBrush == null) {
            cachedW = w
            cachedH = h
            cachedMood = mood
            val topColor = when (mood) {
                MapLightingMood.TWILIGHT_STORM -> Color(0xF0050710)
                MapLightingMood.OVERCAST_MIST -> Color(0xD80D1524)
                MapLightingMood.SUNNY_DAY -> Color(0xBF0B2140)
            }
            cachedSkyBrush = Brush.verticalGradient(
                0.0f to topColor,
                0.18f to topColor.copy(alpha = topColor.alpha * 0.52f),
                0.36f to Color.Transparent,
                0.70f to Color.Transparent,
                1.0f to Color(0xE8070912),
                startY = 0f,
                endY = h
            )
            val sunCenter = Offset(w * 0.82f, h * 0.145f)
            val baseR = min(w, h) * 0.044f
            cachedSunGlowBrush = Brush.radialGradient(
                colors = listOf(
                    Color(0xBBFFE58F),
                    Color(0x44FFB703),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = baseR * 3.4f
            )
            cachedMoonGlowBrush = Brush.radialGradient(
                colors = listOf(Color(0x55CFE3FF), Color.Transparent),
                center = sunCenter,
                radius = baseR * 2.8f
            )
        }

        if (cachedPinHaloBrush == null || (pin - cachedPinCenter).getDistanceSquared() > 4f) {
            cachedPinCenter = pin
            cachedPinHaloBrush = Brush.radialGradient(
                colors = listOf(Color(0x8042AEFF), Color(0x28257BFF), Color.Transparent),
                center = pin,
                radius = 48f
            )
            cachedPinBodyBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFF8CD9FF), Color(0xFF1F7DFF), Color(0xFF0C48D9)),
                startY = pin.y - 54f,
                endY = pin.y
            )
        }
    }

    fun step(dt: Float, weather: CurrentWeather, mapBearingDeg: Float) {
        elapsedSec += dt
        val screenTowardRad = Math.toRadians(weather.windDirectionDeg + 180.0 - mapBearingDeg)
        val dirX = sin(screenTowardRad).toFloat()
        val dirY = -cos(screenTowardRad).toFloat()

        val windNorm = (weather.windSpeedKmh.toFloat() / 25f).coerceIn(0.15f, 3.8f)

        val cloudSpeed = 0.010f + weather.windSpeedKmh.toFloat() * 0.0009f
        for (p in mistPuffs) {
            val vx = if (abs(dirX) < 0.25f) 0.45f else dirX
            p.xNorm = wrap01(p.xNorm + vx * cloudSpeed * p.speedFactor * dt)
        }

        val windSpeedFactor = 0.35f + weather.windSpeedKmh.toFloat() * 0.032f
        if (weather.windSpeedKmh >= 12.0) {
            for (r in windStreams) {
                r.xNorm = wrap01(r.xNorm + dirX * r.speed * windSpeedFactor * dt)
                r.yNorm = wrapRange(r.yNorm + dirY * r.speed * windSpeedFactor * dt * 0.65f, 0.14f, 0.84f)
                r.phase += dt * (2.6f + windNorm)
            }
        }

        val rainCount = when (weather.rainIntensity) {
            RainIntensity.NONE -> 0
            RainIntensity.LIGHT -> 42
            RainIntensity.MODERATE -> 95
            RainIntensity.HEAVY -> 160
        }
        val rainSpeedMult = when (weather.rainIntensity) {
            RainIntensity.LIGHT -> 0.85f
            RainIntensity.MODERATE -> 1.32f
            RainIntensity.HEAVY -> 1.95f
            RainIntensity.NONE -> 0f
        }
        val windSlant = dirX * (weather.windSpeedKmh.toFloat() / 95f).coerceIn(0f, 0.65f)
        for (i in 0 until rainCount) {
            val d = rainDrops[i]
            d.yNorm += d.speed * rainSpeedMult * dt
            d.xNorm = wrap01(d.xNorm + windSlant * rainSpeedMult * dt)
            if (d.yNorm > 0.86f) {
                val spawnRate = when (weather.rainIntensity) {
                    RainIntensity.LIGHT -> 0.18f
                    RainIntensity.MODERATE -> 0.42f
                    RainIntensity.HEAVY -> 0.72f
                    RainIntensity.NONE -> 0f
                }
                if (rng.nextFloat() < spawnRate) {
                    val rp = ripples[nextRipple]
                    rp.xNorm = rng.nextFloat()
                    rp.yNorm = 0.28f + rng.nextFloat() * 0.48f
                    rp.age = 0f
                    rp.maxAge = if (weather.rainIntensity == RainIntensity.HEAVY) 0.42f else 0.58f
                    rp.maxRadius = when (weather.rainIntensity) {
                        RainIntensity.LIGHT -> 11f
                        RainIntensity.MODERATE -> 16f
                        RainIntensity.HEAVY -> 22f
                        RainIntensity.NONE -> 0f
                    }
                    rp.active = true
                    nextRipple = (nextRipple + 1) % ripples.size
                }
                d.yNorm = -0.05f
                d.xNorm = rng.nextFloat()
            }
        }

        for (rp in ripples) {
            if (rp.active) {
                rp.age += dt
                if (rp.age >= rp.maxAge) rp.active = false
            }
        }

        if (weather.category == WeatherCategory.SNOW) {
            for (s in snowflakes) {
                s.phase += dt * 2.2f
                s.yNorm += s.speed * dt
                s.xNorm = wrap01(s.xNorm + (dirX * weather.windSpeedKmh.toFloat() * 0.004f + sin(s.phase) * 0.03f) * dt)
                if (s.yNorm > 0.88f) {
                    s.yNorm = -0.02f
                    s.xNorm = rng.nextFloat()
                }
            }
        }

        if (weather.category == WeatherCategory.THUNDERSTORM) {
            if (lightningAlpha > 0f) {
                lightningAlpha = (lightningAlpha - dt * 3.4f).coerceAtLeast(0f)
            }
            lightningCooldown -= dt
            if (lightningCooldown <= 0f) {
                lightningCooldown = 1.6f + rng.nextFloat() * 2.8f
                lightningAlpha = 1f
                var cx = 0.22f + rng.nextFloat() * 0.56f
                var cy = 0.05f
                boltMainPts[0] = cx
                boltMainPts[1] = cy
                for (st in 1..7) {
                    cy += 0.082f
                    cx += (rng.nextFloat() - 0.5f) * 0.09f
                    boltMainPts[st * 2] = cx
                    boltMainPts[st * 2 + 1] = cy
                }
                val fx = boltMainPts[4]
                val fy = boltMainPts[5]
                boltBranchPts[0] = fx
                boltBranchPts[1] = fy
                boltBranchPts[2] = fx + 0.06f
                boltBranchPts[3] = fy + 0.11f
                boltBranchPts[4] = fx + 0.11f
                boltBranchPts[5] = fy + 0.20f
            }
        } else {
            lightningAlpha = 0f
        }
    }

    private fun wrap01(v: Float): Float {
        var r = v % 1f
        if (r < 0f) r += 1f
        return r
    }

    private fun wrapRange(v: Float, minV: Float, maxV: Float): Float {
        val span = maxV - minV
        var r = (v - minV) % span
        if (r < 0f) r += span
        return minV + r
    }
}

@Composable
fun MapLibre3DWeatherView(
    latitude: Double,
    longitude: Double,
    weather: CurrentWeather,
    moonPhaseCycle: Double,
    cameraController: MapLibreCameraController,
    anchorVerticalBias: Float = 0.40f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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
    var isResumed by remember { mutableStateOf(true) }
    var mapBearingDeg by remember { mutableFloatStateOf(-15f) }
    var mapTiltDeg by remember { mutableFloatStateOf(46f) }
    var mapZoom by remember { mutableFloatStateOf(15.6f) }
    var anchorScreenPos by remember { mutableStateOf<Offset?>(null) }

    val latestTarget by rememberUpdatedState(LatLng(latitude, longitude))
    val mood = resolveLightingMood(weather)

    DisposableEffect(lifecycleOwner, lifecycleState) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> lifecycleState.start()
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    lifecycleState.resume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isResumed = false
                    lifecycleState.pause()
                }
                Lifecycle.Event.ON_STOP -> lifecycleState.stop()
                Lifecycle.Event.ON_DESTROY -> {
                    isResumed = false
                    styleLoaded = false
                    mapInstance = null
                    cameraController.mapLibreMap = null
                    lifecycleState.destroy()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isResumed = false
            lifecycleOwner.lifecycle.removeObserver(observer)
            styleLoaded = false
            mapInstance = null
            cameraController.mapLibreMap = null
            lifecycleState.destroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            if (lifecycleState.destroyed) return@getMapAsync
            mapInstance = map
            cameraController.mapLibreMap = map
            map.uiSettings.apply {
                isTiltGesturesEnabled = true
                isRotateGesturesEnabled = true
                isZoomGesturesEnabled = true
                isScrollGesturesEnabled = true
                isCompassEnabled = false
                setAttributionMargins(20, 0, 0, 24)
                setLogoMargins(20, 0, 0, 24)
            }

            map.setStyle(Style.Builder().fromUri(OPENFREEMAP_LIBERTY_STYLE)) { loadedStyle ->
                if (lifecycleState.destroyed) return@setStyle
                styleLoaded = true
                applyAtmosphericMapStyle(loadedStyle, mood)
                val initPos = CameraPosition.Builder()
                    .target(latestTarget)
                    .zoom(15.6)
                    .tilt(46.0)
                    .bearing(-15.0)
                    .build()
                map.cameraPosition = initPos
                val pt: PointF = map.projection.toScreenLocation(latestTarget)
                anchorScreenPos = Offset(pt.x, pt.y)
            }

            map.addOnCameraMoveListener {
                if (lifecycleState.destroyed) return@addOnCameraMoveListener
                val cam = map.cameraPosition
                mapBearingDeg = cam.bearing.toFloat()
                mapTiltDeg = cam.tilt.toFloat()
                mapZoom = cam.zoom.toFloat()
                val pt = map.projection.toScreenLocation(latestTarget)
                anchorScreenPos = Offset(pt.x, pt.y)
            }
        }
    }

    LaunchedEffect(styleLoaded, mood) {
        val map = mapInstance ?: return@LaunchedEffect
        if (!styleLoaded || lifecycleState.destroyed) return@LaunchedEffect
        map.getStyle { loadedStyle ->
            if (!lifecycleState.destroyed) {
                applyAtmosphericMapStyle(loadedStyle, mood)
            }
        }
    }

    LaunchedEffect(latitude, longitude, mapInstance) {
        val map = mapInstance ?: return@LaunchedEffect
        if (lifecycleState.destroyed) return@LaunchedEffect
        val target = LatLng(latitude, longitude)
        val pos = CameraPosition.Builder()
            .target(target)
            .zoom(15.6)
            .tilt(46.0)
            .bearing(-15.0)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 750)
        val pt = map.projection.toScreenLocation(target)
        anchorScreenPos = Offset(pt.x, pt.y)
    }

    val sim = remember { WeatherOverlaySim() }
    val frameTick = remember { mutableLongStateOf(0L) }
    val latestWeather by rememberUpdatedState(weather)

    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    sim.step(dt, latestWeather, mapBearingDeg)
                    frameTick.longValue = frameTick.longValue + 1L
                }
                lastNs = frameNs
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            onRelease = {
                isResumed = false
                styleLoaded = false
                mapInstance = null
                cameraController.mapLibreMap = null
                lifecycleState.destroy()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Pure Draw-phase Canvas (zero Compose recompositions per frame!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick inside DrawScope only to invalidate Draw without recomposition
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick.longValue

            val w = size.width
            val h = size.height
            val pin = anchorScreenPos ?: Offset(w * 0.5f, h * anchorVerticalBias)

            sim.ensureBrushes(w, h, mood, pin)

            // 1. Sky Horizon & Bottom Scrim Gradient (pre-cached Brush)
            sim.cachedSkyBrush?.let { drawRect(brush = it) }

            // 2. Lightning ambient screen flash
            if (sim.lightningAlpha > 0.05f) {
                drawRect(color = Color(0xFFCDE2FF).copy(alpha = sim.lightningAlpha * 0.28f))
            }

            // 3. Soft Atmospheric Horizon Mist / Clouds (no cartoon ovals!)
            drawSoftHorizonClouds(sim, weather, w, h)

            // 4. Stars & Sun / Phase-Accurate Moon in upper sky horizon
            drawSkyCelestials(weather, moonPhaseCycle, sim, w, h)

            // 5. Crisp Glowing 3D Teardrop Location Marker + Concentric Ground Rings
            if (pin.x in -150f..(w + 150f) && pin.y in -150f..(h + 150f)) {
                drawHolographicLocationPin(
                    sim = sim,
                    pin = pin,
                    mapTiltDeg = mapTiltDeg,
                    mapZoom = mapZoom
                )
            }

            // 6. Aerodynamic Wind Streamlines across 3D streets
            drawWindEffects(sim, weather, mapBearingDeg, w, h)

            // 7. Ground Puddle Ripples, Rain Curtains & Snow
            drawPrecipitationEffects(sim, weather, mapBearingDeg, w, h)

            // 8. Forked Lightning Bolt during Thunderstorms
            if (weather.category == WeatherCategory.THUNDERSTORM && sim.lightningAlpha > 0.02f) {
                drawLightningOverlay(sim, w, h)
            }
        }
    }
}

private fun DrawScope.drawSoftHorizonClouds(
    sim: WeatherOverlaySim,
    weather: CurrentWeather,
    w: Float,
    h: Float
) {
    val active = ((weather.cloudCoverPercent / 100f) * sim.mistPuffs.size)
        .toInt()
        .coerceIn(0, sim.mistPuffs.size)
    if (active == 0) return

    val mistColor = when {
        weather.category == WeatherCategory.THUNDERSTORM -> Color(0x422B3B58)
        weather.rainIntensity == RainIntensity.HEAVY -> Color(0x40334460)
        weather.rainIntensity != RainIntensity.NONE -> Color(0x365B7394)
        weather.isDay -> Color(0x2EFFFFFF)
        else -> Color(0x28364A68)
    }

    for (i in 0 until active) {
        val p = sim.mistPuffs[i]
        val cx = p.xNorm * w
        val cy = p.yNorm * h
        val rx = w * p.radiusNorm
        val ry = rx * 0.34f
        drawOval(
            color = mistColor,
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        drawOval(
            color = mistColor.copy(alpha = mistColor.alpha * 0.65f),
            topLeft = Offset(cx - rx * 0.65f, cy - ry * 0.72f),
            size = Size(rx * 1.3f, ry * 1.44f)
        )
    }
}

private fun DrawScope.drawSkyCelestials(
    weather: CurrentWeather,
    moonPhaseCycle: Double,
    sim: WeatherOverlaySim,
    w: Float,
    h: Float
) {
    if (!weather.isDay && weather.rainIntensity == RainIntensity.NONE && weather.category != WeatherCategory.OVERCAST) {
        for (star in sim.stars) {
            val twinkle = 0.35f + 0.65f * abs(sin(sim.elapsedSec * 1.3f + star.phase))
            drawCircle(
                color = Color.White.copy(alpha = twinkle * 0.80f),
                radius = star.radius,
                center = Offset(star.xNorm * w, star.yNorm * h)
            )
        }
    }

    if (weather.rainIntensity == RainIntensity.HEAVY || weather.category == WeatherCategory.THUNDERSTORM) return

    val cx = w * 0.82f
    val cy = h * 0.145f
    val baseR = min(w, h) * 0.044f

    if (weather.isDay) {
        val dim = when (weather.category) {
            WeatherCategory.CLEAR -> 1f
            WeatherCategory.PARTLY_CLOUDY -> 0.8f
            else -> 0.42f
        }
        sim.cachedSunGlowBrush?.let {
            drawCircle(brush = it, radius = baseR * 3.4f, center = Offset(cx, cy), alpha = dim)
        }
        drawCircle(
            color = Color(0xFFFFF5C8).copy(alpha = dim),
            radius = baseR,
            center = Offset(cx, cy)
        )
    } else {
        sim.cachedMoonGlowBrush?.let {
            drawCircle(brush = it, radius = baseR * 2.8f, center = Offset(cx, cy))
        }
        drawCircle(color = Color(0xFF141E30), radius = baseR, center = Offset(cx, cy))
        val cycle = ((moonPhaseCycle % 1.0) + 1.0) % 1.0
        val illum = (1.0 - cos(cycle * 2.0 * PI)) * 0.5
        val isWaxing = cycle <= 0.5
        val termRx = baseR * abs(cos(cycle * 2.0 * PI)).toFloat()
        sim.sharedMoonPath.reset()
        val steps = 24
        for (s in 0..steps) {
            val theta = -PI / 2.0 + PI * s / steps
            val y = (sin(theta) * baseR).toFloat()
            val edgeX = (cos(theta) * baseR).toFloat()
            val x = if (isWaxing) edgeX else -edgeX
            if (s == 0) sim.sharedMoonPath.moveTo(cx + x, cy + y) else sim.sharedMoonPath.lineTo(cx + x, cy + y)
        }
        for (s in steps downTo 0) {
            val theta = -PI / 2.0 + PI * s / steps
            val y = (sin(theta) * baseR).toFloat()
            val tx = (cos(theta) * termRx).toFloat()
            val sx = if (illum >= 0.5) {
                if (isWaxing) -tx else tx
            } else {
                if (isWaxing) tx else -tx
            }
            sim.sharedMoonPath.lineTo(cx + sx, cy + y)
        }
        sim.sharedMoonPath.close()
        drawPath(sim.sharedMoonPath, color = Color(0xFFEEF6FF))
    }
}

private fun DrawScope.drawHolographicLocationPin(
    sim: WeatherOverlaySim,
    pin: Offset,
    mapTiltDeg: Float,
    mapZoom: Float
) {
    val tiltForeshorten = cos(Math.toRadians(mapTiltDeg.toDouble())).toFloat().coerceIn(0.36f, 0.95f)
    val zoomScale = ((mapZoom - 12f) / 4f).coerceIn(0.65f, 1.30f)

    // Soft radial ground glow
    sim.cachedPinHaloBrush?.let {
        drawCircle(brush = it, radius = 48f * zoomScale, center = pin)
    }

    // Pulsing concentric cyan ground ring
    val pulse = (sim.elapsedSec * 0.65f) % 1f
    val ringR = (14f + pulse * 42f) * zoomScale
    drawOval(
        color = Color(0xFF42AEFF).copy(alpha = (1f - pulse) * 0.85f),
        topLeft = Offset(pin.x - ringR, pin.y - ringR * tiltForeshorten),
        size = Size(ringR * 2f, ringR * 2f * tiltForeshorten),
        style = Stroke(width = 2.4f)
    )
    drawOval(
        color = Color(0xAAE2F2FF),
        topLeft = Offset(pin.x - 13f * zoomScale, pin.y - 13f * zoomScale * tiltForeshorten),
        size = Size(26f * zoomScale, 26f * zoomScale * tiltForeshorten),
        style = Stroke(width = 2.0f)
    )

    // Sleek 3D Glowing Teardrop Pin
    val pinH = 44f * zoomScale
    val pinR = 16f * zoomScale
    val headCenter = Offset(pin.x, pin.y - pinH * 0.65f)
    sim.sharedPinPath.reset()
    sim.sharedPinPath.apply {
        moveTo(pin.x, pin.y - 2f)
        cubicTo(
            pin.x - pinR * 1.15f, pin.y - pinH * 0.38f,
            pin.x - pinR * 1.15f, headCenter.y - pinR * 0.85f,
            pin.x, headCenter.y - pinR
        )
        cubicTo(
            pin.x + pinR * 1.15f, headCenter.y - pinR * 0.85f,
            pin.x + pinR * 1.15f, pin.y - pinH * 0.38f,
            pin.x, pin.y - 2f
        )
        close()
    }
    sim.cachedPinBodyBrush?.let { drawPath(sim.sharedPinPath, brush = it) }
    drawPath(sim.sharedPinPath, color = Color(0xBBFFFFFF), style = Stroke(width = 1.6f))
    drawCircle(color = Color.White, radius = pinR * 0.42f, center = headCenter)
}

private fun DrawScope.drawWindEffects(
    sim: WeatherOverlaySim,
    weather: CurrentWeather,
    mapBearingDeg: Float,
    w: Float,
    h: Float
) {
    val windKmh = weather.windSpeedKmh.toFloat()
    if (windKmh < 12f) return

    val screenTowardRad = Math.toRadians(weather.windDirectionDeg + 180.0 - mapBearingDeg)
    val dirX = sin(screenTowardRad).toFloat()
    val dirY = -cos(screenTowardRad).toFloat()
    val perpX = -dirY
    val perpY = dirX

    val activeRibbons = when {
        windKmh >= 35f -> sim.windStreams.size
        windKmh >= 20f -> 12
        else -> 6
    }
    val alpha = ((windKmh - 10f) / 40f).coerceIn(0.18f, 0.62f)
    val ribbonColor = if (weather.isWindy) Color(0xFF7CE8FF) else Color(0xFFCDEEFF)

    for (i in 0 until activeRibbons) {
        val r = sim.windStreams[i]
        val cx = r.xNorm * w
        val cy = r.yNorm * h
        sim.sharedWindPath.reset()
        val segs = 6
        for (s in 0..segs) {
            val frac = s.toFloat() / segs
            val dist = (frac - 0.5f) * r.lengthPx
            val wave = sin(r.phase + frac * 4.2f) * r.waveAmp * (if (weather.isWindy) 1.3f else 0.7f)
            val px = cx + dirX * dist + perpX * wave
            val py = cy + dirY * dist + perpY * wave
            if (s == 0) sim.sharedWindPath.moveTo(px, py) else sim.sharedWindPath.lineTo(px, py)
        }
        drawPath(
            path = sim.sharedWindPath,
            color = ribbonColor.copy(alpha = alpha),
            style = Stroke(
                width = if (weather.isWindy) 2.6f else 1.8f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

private fun DrawScope.drawPrecipitationEffects(
    sim: WeatherOverlaySim,
    weather: CurrentWeather,
    mapBearingDeg: Float,
    w: Float,
    h: Float
) {
    if (weather.rainIntensity != RainIntensity.NONE) {
        val rippleColor = when (weather.rainIntensity) {
            RainIntensity.LIGHT -> Color(0xFFA8ECFF)
            RainIntensity.MODERATE -> Color(0xFF72D6FF)
            RainIntensity.HEAVY -> Color(0xFFC7F3FF)
            RainIntensity.NONE -> Color.Transparent
        }
        val strokeW = if (weather.rainIntensity == RainIntensity.HEAVY) 2.0f else 1.3f
        for (rp in sim.ripples) {
            if (!rp.active) continue
            val t = (rp.age / rp.maxAge).coerceIn(0f, 1f)
            val r = 4f + t * rp.maxRadius
            val cx = rp.xNorm * w
            val cy = rp.yNorm * h
            drawOval(
                color = rippleColor.copy(alpha = (1f - t) * 0.65f),
                topLeft = Offset(cx - r, cy - r * 0.48f),
                size = Size(r * 2f, r * 0.96f),
                style = Stroke(width = strokeW)
            )
        }
    }

    val rainCount = when (weather.rainIntensity) {
        RainIntensity.NONE -> 0
        RainIntensity.LIGHT -> 42
        RainIntensity.MODERATE -> 95
        RainIntensity.HEAVY -> 160
    }
    if (rainCount > 0) {
        val screenTowardRad = Math.toRadians(weather.windDirectionDeg + 180.0 - mapBearingDeg)
        val dirX = sin(screenTowardRad).toFloat()
        val slantX = dirX * (weather.windSpeedKmh.toFloat() / 36f).coerceIn(0.05f, 0.80f)

        val strokeBase = when (weather.rainIntensity) {
            RainIntensity.LIGHT -> 1.15f
            RainIntensity.MODERATE -> 1.65f
            RainIntensity.HEAVY -> 2.3f
            RainIntensity.NONE -> 1f
        }
        val lengthMult = when (weather.rainIntensity) {
            RainIntensity.LIGHT -> 0.72f
            RainIntensity.MODERATE -> 1.1f
            RainIntensity.HEAVY -> 1.58f
            RainIntensity.NONE -> 1f
        }
        val rainColor = when (weather.rainIntensity) {
            RainIntensity.LIGHT -> Color(0x78AEE8FF)
            RainIntensity.MODERATE -> Color(0x9A80D4FF)
            RainIntensity.HEAVY -> Color(0xC8C2F0FF)
            RainIntensity.NONE -> Color.Transparent
        }
        for (i in 0 until rainCount) {
            val d = sim.rainDrops[i]
            val sx = d.xNorm * w
            val sy = d.yNorm * h
            val len = d.length * lengthMult * (0.8f + d.depthLayer * 0.2f)
            drawLine(
                color = rainColor,
                start = Offset(sx, sy),
                end = Offset(sx + slantX * len, sy + len),
                strokeWidth = strokeBase * (0.75f + d.depthLayer * 0.18f),
                cap = StrokeCap.Round
            )
        }
    }

    if (weather.category == WeatherCategory.SNOW) {
        for (s in sim.snowflakes) {
            drawCircle(
                color = Color(0xE0FFFFFF),
                radius = s.radius,
                center = Offset(s.xNorm * w, s.yNorm * h)
            )
        }
    }
}

private fun DrawScope.drawLightningOverlay(
    sim: WeatherOverlaySim,
    w: Float,
    h: Float
) {
    val alpha = sim.lightningAlpha.coerceIn(0f, 1f)
    sim.sharedBoltMainPath.reset()
    for (i in 0 until 8) {
        val sx = sim.boltMainPts[i * 2] * w
        val sy = sim.boltMainPts[i * 2 + 1] * h
        if (i == 0) sim.sharedBoltMainPath.moveTo(sx, sy) else sim.sharedBoltMainPath.lineTo(sx, sy)
    }
    drawPath(
        path = sim.sharedBoltMainPath,
        color = Color(0xFFA78BFA).copy(alpha = alpha * 0.72f),
        style = Stroke(width = 9.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = sim.sharedBoltMainPath,
        color = Color.White.copy(alpha = alpha),
        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    sim.sharedBoltBranchPath.reset()
    for (i in 0 until 3) {
        val sx = sim.boltBranchPts[i * 2] * w
        val sy = sim.boltBranchPts[i * 2 + 1] * h
        if (i == 0) sim.sharedBoltBranchPath.moveTo(sx, sy) else sim.sharedBoltBranchPath.lineTo(sx, sy)
    }
    drawPath(
        path = sim.sharedBoltBranchPath,
        color = Color(0xFFA78BFA).copy(alpha = alpha * 0.65f),
        style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = sim.sharedBoltBranchPath,
        color = Color.White.copy(alpha = alpha),
        style = Stroke(width = 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
