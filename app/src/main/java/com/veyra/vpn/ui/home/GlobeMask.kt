package com.veyra.vpn.ui.home

import android.content.Context
import android.graphics.BitmapFactory
import com.veyra.vpn.domain.model.GlobeGeometry
import kotlin.math.cos
import kotlin.math.sin

/**
 * Samples the bundled fine landmask (assets/globe_mask.png, 1440x720 equirectangular,
 * 0.25 deg per pixel, land = white) into a flat 3D unit-sphere [DotCloud] once per process.
 * Zero allocations are needed during 60 FPS globe rotation.
 */
object GlobeMask {

    private const val MASK_WIDTH = 1440
    private const val MASK_HEIGHT = 720
    private const val STEP_DEG = 2.2

    class DotCloud(
        val x: FloatArray,
        val y: FloatArray,
        val z: FloatArray,
    ) {
        val count: Int get() = x.size
    }

    @Volatile private var pixels: IntArray? = null
    @Volatile private var cachedCloud: DotCloud? = null

    val isLoaded: Boolean get() = pixels != null

    /** Loads the bundled mask and precomputes the 3D land dot cloud; safe to call repeatedly. */
    fun load(context: Context) {
        if (pixels != null && cachedCloud != null) return
        runCatching {
            val bytes = context.assets.open("globe_mask.png").use { it.readBytes() }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return
            val w = bitmap.width
            val h = bitmap.height
            val result = IntArray(w * h)
            bitmap.getPixels(result, 0, w, 0, 0, w, h)
            bitmap.recycle()
            pixels = result
            cachedCloud = buildCloud { lat, lon -> landAt(result, lat, lon) }
        }
    }

    /** Returns the precomputed 3D unit-sphere dot cloud, falling back to [GlobeGeometry] if unloaded. */
    fun dotCloud(): DotCloud {
        cachedCloud?.let { return it }
        val fallback = buildCloud { lat, lon ->
            val row = (((90.0 - lat) / 180.0) * GlobeGeometry.ROWS).toInt()
                .coerceIn(0, GlobeGeometry.ROWS - 1)
            val col = (((lon + 180.0) / 360.0) * GlobeGeometry.COLS).toInt()
                .coerceIn(0, GlobeGeometry.COLS - 1)
            GlobeGeometry.isLand(row, col)
        }
        cachedCloud = fallback
        return fallback
    }

    private inline fun buildCloud(isLand: (Double, Double) -> Boolean): DotCloud {
        val xs = ArrayList<Float>(2600)
        val ys = ArrayList<Float>(2600)
        val zs = ArrayList<Float>(2600)
        var lat = -86.0
        while (lat <= 86.0) {
            val phi = Math.toRadians(lat)
            val cosPhi = cos(phi)
            val sinPhi = sin(phi)
            val lonStep = STEP_DEG / maxOf(cosPhi, 0.28)
            var lon = -180.0 + lonStep / 2.0
            while (lon < 180.0) {
                if (isLand(lat, lon)) {
                    val lam = Math.toRadians(lon)
                    xs.add((cosPhi * sin(lam)).toFloat())
                    ys.add(sinPhi.toFloat())
                    zs.add((cosPhi * cos(lam)).toFloat())
                }
                lon += lonStep
            }
            lat += STEP_DEG
        }
        return DotCloud(xs.toFloatArray(), ys.toFloatArray(), zs.toFloatArray())
    }

    private fun landAt(array: IntArray, lat: Double, lon: Double): Boolean {
        val col = (((lon + 180.0) / 360.0 * MASK_WIDTH).toInt())
            .coerceIn(0, MASK_WIDTH - 1)
        val row = (((90.0 - lat) / 180.0 * MASK_HEIGHT).toInt())
            .coerceIn(0, MASK_HEIGHT - 1)
        val pixel = array[row * MASK_WIDTH + col]
        val luminance = (pixel shr 16 and 0xFF) + (pixel shr 8 and 0xFF) + (pixel and 0xFF)
        return luminance > 383
    }

    /** Unit vector on the sphere for a (lat, lon) coordinate in the same basis as [DotCloud]. */
    fun countryUnitVector(lat: Double, lon: Double): FloatArray {
        val phi = Math.toRadians(lat)
        val lam = Math.toRadians(lon)
        val cosPhi = cos(phi)
        return floatArrayOf(
            (cosPhi * sin(lam)).toFloat(),
            sin(phi).toFloat(),
            (cosPhi * cos(lam)).toFloat(),
        )
    }

    /**
     * Rotates a unit-sphere point `(x0, y0, z0)` to camera space centered on `(centerLat, centerLon)`.
     * Returns `(nx, ny, nz)` where `nz > 0` means front-hemisphere visible and `(nx, ny)` match
     * [GlobeGeometry.project].
     */
    fun rotatePoint(
        x0: Float,
        y0: Float,
        z0: Float,
        cosLon: Float,
        sinLon: Float,
        cosLat: Float,
        sinLat: Float,
    ): FloatArray {
        val x1 = x0 * cosLon - z0 * sinLon
        val z1 = x0 * sinLon + z0 * cosLon
        val y2 = y0 * cosLat - z1 * sinLat
        val z2 = y0 * sinLat + z1 * cosLat
        return floatArrayOf(x1, y2, z2)
    }
}
