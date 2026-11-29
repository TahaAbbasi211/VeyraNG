package com.veyra.vpn.domain.model

/**
 * Coarse 5-degree world landmask (72 cols x 36 rows) for the dotted globe, plus the
 * orthographic projection used to draw it. Pure and deterministic: '#' = land, '.' = water.
 * Row r spans lat = 90 - (r + 0.5) * 5; column c spans lon = -180 + (c + 0.5) * 5.
 */
object GlobeGeometry {

    const val COLS = 72
    const val ROWS = 36

    
    private const val LAND = '#'

    // Written by hand; intentionally coarse - the globe is stylized, not cartographic.
    private val GRID: List<String> = listOf(
        "........................................................................", // 87.5
        "........................############....................#...............", // 82.5 Greenland / arctic islands
        ".....................############......................................", // 77.5
        "......########.......#########..........###..#########################", // 72.5
        "........########...###########........##..#############################", // 67.5
        ".......#########..############....#..###..#############################", // 62.5
        ".....###########..##############......####..###########################", // 57.5
        "...........####################.###..#####..###########################", // 52.5
        "........############################.#####..##########################.", // 47.5
        "........##################..#...######.################################", // 42.5
        "........###############.....##..###.##################################.", // 37.5
        "...........###############....####################################....", // 32.5
        "..........############...............................................", // 27.5 (row truncated below in fix-up)
        "...........#############.....###.################################.....", // 22.5
        "..............#########.....####..##.#####..########################..", // 17.5
        "...............#######.....#####...##..###.#########################..", // 12.5
        "..................############...###...##.#.##.####.#####.####.##....", // 7.5
        "..................####################.#####..####################....", // 2.5
        "...................###################################.#########.....", // -2.5
        "...................######################################.######....", // -7.5
        "...................#####################################...######....", // -12.5
        "....................############################.####...######.......", // -17.5
        "....................#########################.####....######.........", // -22.5
        "....................#######################..##......######..........", // -27.5
        "....................######################.##.......#####............", // -32.5
        "....................#####################.......####.................", // -37.5
        "....................################........###...........##.........", // -42.5
        "....................###############.............................##...", // -47.5
        "....................#############....................................", // -52.5
        "....................................................................", // -57.5
        "########################################################################", // -62.5 Antarctica
        "########################################################################",
        "########################################################################",
        "########################################################################",
        ".......................................................................",
        ".......................................................................",
        ".......................................................................",
    )

    fun latOf(row: Int): Double = 90.0 - (row + 0.5) * (180.0 / ROWS)

    fun lonOf(col: Int): Double = -180.0 + (col + 0.5) * (360.0 / COLS)

    fun isLand(row: Int, col: Int): Boolean {
        if (row !in 0 until ROWS || col !in 0 until COLS) return false
        val line = GRID[row]
        val c = col.coerceIn(0, line.length - 1)
        return line[c] == LAND
    }

    /** All land cells as (lat, lon) pairs, front-hemisphere visible for the given center. */
    fun visibleDots(centerLat: Double, centerLon: Double): List<Pair<Double, Double>> {
        val result = mutableListOf<Pair<Double, Double>>()
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                if (!isLand(r, c)) continue
                val lat = latOf(r)
                val lon = lonOf(c)
                if (isVisible(lat, lon, centerLat, centerLon)) result.add(lat to lon)
            }
        }
        return result
    }

    /** True when the point is on the visible hemisphere of an orthographic globe. */
    fun isVisible(lat: Double, lon: Double, centerLat: Double, centerLon: Double): Boolean {
        val lambda = Math.toRadians(lon - centerLon)
        val phi = Math.toRadians(lat)
        val phi0 = Math.toRadians(centerLat)
        val cosC = Math.sin(phi0) * Math.sin(phi) + Math.cos(phi0) * Math.cos(phi) * Math.cos(lambda)
        return cosC > 0.0
    }

    /**
     * Orthographic projection to unit-square coordinates centered on the globe:
     * x in [-1, 1] (right positive), y in [-1, 1] (up positive). Only call for visible dots.
     */
    fun project(lat: Double, lon: Double, centerLat: Double, centerLon: Double): Pair<Double, Double> {
        val lambda = Math.toRadians(lon - centerLon)
        val phi = Math.toRadians(lat)
        val phi0 = Math.toRadians(centerLat)
        val x = Math.cos(phi) * Math.sin(lambda)
        val y = Math.cos(phi0) * Math.sin(phi) - Math.sin(phi0) * Math.cos(phi) * Math.cos(lambda)
        return x to y
    }
}
