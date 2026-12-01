package com.example.ui.map3d

import kotlin.math.cos
import kotlin.math.sin

data class Vec3(val x: Float, val y: Float, val z: Float)

data class ProjectedPoint(
    val sx: Float,
    val sy: Float,
    val scale: Float,
    val depth: Float
)

class Camera3D(
    val yawRad: Float,
    val pitchRad: Float,
    val zoom: Float,
    val centerX: Float,
    val centerY: Float,
    baseScale: Float
) {
    private val cosYaw = cos(yawRad)
    private val sinYaw = sin(yawRad)
    private val cosPitch = cos(pitchRad)
    private val sinPitch = sin(pitchRad)
    private val cameraDistance = 780f
    private val focalLength = baseScale * zoom

    fun project(wx: Float, wy: Float, wz: Float): ProjectedPoint {
        val rx = wx * cosYaw - wy * sinYaw
        val ry = wx * sinYaw + wy * cosYaw

        val screenWorldY = ry * sinPitch - wz * cosPitch
        val depth = (cameraDistance - ry * cosPitch + wz * sinPitch).coerceAtLeast(120f)
        val persp = focalLength / depth

        return ProjectedPoint(
            sx = centerX + rx * persp,
            sy = centerY + screenWorldY * persp,
            scale = persp,
            depth = depth
        )
    }

    fun project(v: Vec3): ProjectedPoint = project(v.x, v.y, v.z)

    /**
     * Rotated camera-space normal/depth helper for backface & sorting
     */
    fun depthOf(wx: Float, wy: Float, wz: Float): Float {
        val ry = wx * sinYaw + wy * cosYaw
        return cameraDistance - ry * cosPitch + wz * sinPitch
    }
}
