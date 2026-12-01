package com.example.ui.map3d

import android.content.Context
import android.os.Bundle
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

/**
 * MapView subclass that ensures MapLibre's GL render thread is paused & stopped
 * BEFORE the underlying TextureView/Surface detaches from the window, preventing
 * native BufferQueue errors ("freeAllBuffers: buffers were freed while being dequeued"
 * and "getSlotFromBufferLocked: unknown buffer: 0x0").
 */
class SafeMapView(
    context: Context,
    options: MapLibreMapOptions
) : MapView(context, options) {
    var onBeforeDetach: (() -> Unit)? = null

    override fun onDetachedFromWindow() {
        onBeforeDetach?.invoke()
        super.onDetachedFromWindow()
    }
}

/**
 * Strict single-transition lifecycle state machine for MapView inside Jetpack Compose.
 * Guarantees onPause() -> onStop() -> onDestroy() ordering with no duplicate calls.
 */
class MapViewLifecycleState(val mapView: SafeMapView) {
    private var created = false
    private var started = false
    private var resumed = false
    var destroyed = false
        private set

    fun create() {
        if (!created && !destroyed) {
            created = true
            mapView.onCreate(Bundle())
        }
    }

    fun start() {
        if (destroyed) return
        create()
        if (!started) {
            started = true
            mapView.onStart()
        }
    }

    fun resume() {
        if (destroyed) return
        start()
        if (!resumed) {
            resumed = true
            mapView.onResume()
        }
    }

    fun pause() {
        if (destroyed) return
        if (resumed) {
            resumed = false
            mapView.onPause()
        }
    }

    fun stop() {
        if (destroyed) return
        pause()
        if (started) {
            started = false
            mapView.onStop()
        }
    }

    fun destroy() {
        if (destroyed) return
        stop()
        if (created) {
            destroyed = true
            mapView.onDestroy()
        }
    }
}
