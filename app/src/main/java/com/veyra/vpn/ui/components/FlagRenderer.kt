package com.veyra.vpn.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.veyra.vpn.domain.model.CountryResolver
import com.veyra.vpn.ui.theme.VeyraTheme
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private typealias FlagDrawer = (Canvas, Float, Float, Paint) -> Unit

/**
 * Pure Canvas vector renderer and bitmap cache for sharp 3:2 rectangular country flags across
 * the Servers list and the 3D globe. Falls back cleanly to centered emoji for rare ISO codes.
 */
object FlagRenderer {

    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

    private fun h(vararg colors: Int): FlagDrawer = { c, w, h, p -> hStripes(c, w, h, p, *colors) }
    private fun v(vararg colors: Int): FlagDrawer = { c, w, h, p -> vStripes(c, w, h, p, *colors) }

    private val drawers: Map<String, FlagDrawer> = buildMap {
        // Horizontal multi-stripes
        put("DE", h(0xFF000000.toInt(), 0xFFDD0000.toInt(), 0xFFFFCE00.toInt()))
        put("NL", h(0xFFAE1C28.toInt(), 0xFFFFFFFF.toInt(), 0xFF21468B.toInt()))
        put("LU", h(0xFFEA1D25.toInt(), 0xFFFFFFFF.toInt(), 0xFF00A1DE.toInt()))
        put("RU", h(0xFFFFFFFF.toInt(), 0xFF0039A6.toInt(), 0xFFD52B1E.toInt()))
        put("BG", h(0xFFFFFFFF.toInt(), 0xFF00966E.toInt(), 0xFFD62612.toInt()))
        put("HU", h(0xFFCE2939.toInt(), 0xFFFFFFFF.toInt(), 0xFF477050.toInt()))
        put("AT", h(0xFFED2939.toInt(), 0xFFFFFFFF.toInt(), 0xFFED2939.toInt()))
        put("PL", h(0xFFFFFFFF.toInt(), 0xFFDC143C.toInt()))
        put("ID", h(0xFFCE1126.toInt(), 0xFFFFFFFF.toInt()))
        put("MC", h(0xFFCE1126.toInt(), 0xFFFFFFFF.toInt()))
        put("UA", h(0xFF0057B7.toInt(), 0xFFFFD700.toInt()))
        put("EE", h(0xFF0072CE.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt()))
        put("LT", h(0xFFFDB913.toInt(), 0xFF006A44.toInt(), 0xFFC1272D.toInt()))
        put("AM", h(0xFFD90012.toInt(), 0xFF0033A0.toInt(), 0xFFF2A800.toInt()))
        put("CO", h(0xFFFCD116.toInt(), 0xFFFCD116.toInt(), 0xFF003893.toInt(), 0xFFCE1126.toInt()))
        put("BO", h(0xFFD52B1E.toInt(), 0xFFF9E300.toInt(), 0xFF007934.toInt()))
        put("YE", h(0xFFCE1126.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt()))
        put("LV", h(0xFF9E3039.toInt(), 0xFF9E3039.toInt(), 0xFFFFFFFF.toInt(), 0xFF9E3039.toInt(), 0xFF9E3039.toInt()))
        put("TH", h(0xFFA51931.toInt(), 0xFFF4F5F8.toInt(), 0xFF2D2A4A.toInt(), 0xFF2D2A4A.toInt(), 0xFFF4F5F8.toInt(), 0xFFA51931.toInt()))
        put("CR", h(0xFF002B7F.toInt(), 0xFFFFFFFF.toInt(), 0xFFCE1126.toInt(), 0xFFCE1126.toInt(), 0xFFFFFFFF.toInt(), 0xFF002B7F.toInt()))

        // Vertical tricolors
        put("FR", v(0xFF002395.toInt(), 0xFFFFFFFF.toInt(), 0xFFED2939.toInt()))
        put("IT", v(0xFF009246.toInt(), 0xFFFFFFFF.toInt(), 0xFFCE2B37.toInt()))
        put("BE", v(0xFF000000.toInt(), 0xFFFDDA24.toInt(), 0xFFEF3340.toInt()))
        put("IE", v(0xFF169B62.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF883E.toInt()))
        put("RO", v(0xFF002B7F.toInt(), 0xFFFCD116.toInt(), 0xFFCE1126.toInt()))
        put("PE", v(0xFFD91023.toInt(), 0xFFFFFFFF.toInt(), 0xFFD91023.toInt()))
        put("NG", v(0xFF008751.toInt(), 0xFFFFFFFF.toInt(), 0xFF008751.toInt()))
        put("CI", v(0xFFF77F00.toInt(), 0xFFFFFFFF.toInt(), 0xFF009E60.toInt()))
        put("ML", v(0xFF14B53A.toInt(), 0xFFFCD116.toInt(), 0xFFCE1126.toInt()))
        put("GN", v(0xFFCE1126.toInt(), 0xFFFCD116.toInt(), 0xFF009460.toInt()))
        put("TD", v(0xFF002664.toInt(), 0xFFFECA00.toInt(), 0xFFC60C30.toInt()))
        put("SN", v(0xFF00853F.toInt(), 0xFFFDEF42.toInt(), 0xFFE31B23.toInt()))
        put("CM", v(0xFF007A5E.toInt(), 0xFFCE1126.toInt(), 0xFFFCD116.toInt()))
        put("AD", v(0xFF0018A8.toInt(), 0xFFFEDF00.toInt(), 0xFFD52B1E.toInt()))

        // Nordic crosses
        put("FI") { c, w, h, p -> nordicCross(c, w, h, p, 0xFFFFFFFF.toInt(), 0xFF003580.toInt(), null, 0.30f) }
        put("SE") { c, w, h, p -> nordicCross(c, w, h, p, 0xFF006AA7.toInt(), 0xFFFECC02.toInt(), null, 0.32f) }
        put("DK") { c, w, h, p -> nordicCross(c, w, h, p, 0xFFC8102E.toInt(), 0xFFFFFFFF.toInt(), null, 0.32f) }
        put("NO") { c, w, h, p -> nordicCross(c, w, h, p, 0xFFBA0C2F.toInt(), 0xFFFFFFFF.toInt(), 0xFF00205B.toInt(), 0.32f) }
        put("IS") { c, w, h, p -> nordicCross(c, w, h, p, 0xFF02529C.toInt(), 0xFFFFFFFF.toInt(), 0xFFDC1E35.toInt(), 0.32f) }

        // Flags with distinctive emblems / cantons / geometries
        put("TR") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFE30A17.toInt())
            drawCrescent(c, w * 0.425f, h * 0.50f, h * 0.25f, h * 0.20f, w * 0.062f, 0xFFFFFFFF.toInt(), p)
            drawStar(c, w * 0.61f, h * 0.50f, h * 0.125f, h * 0.048f, 5, -18f, 0xFFFFFFFF.toInt(), p)
        }
        put("AL") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFE41E20.toInt())
            drawDoubleHeadedEagle(c, w * 0.50f, h * 0.50f, h * 0.36f, p)
        }
        put("AE") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFF00732F.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt())
            p.color = 0xFFFF0000.toInt()
            c.drawRect(0f, 0f, w * 0.27f, h, p)
        }
        put("KW") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFF007A3D.toInt(), 0xFFFFFFFF.toInt(), 0xFFCE1126.toInt())
            p.color = 0xFF000000.toInt()
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.27f, h / 3f)
                lineTo(w * 0.27f, h * 2f / 3f)
                lineTo(0f, h)
                close()
            }
            c.drawPath(path, p)
        }
        put("JO") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF007A3D.toInt())
            drawHoistTriangle(c, w * 0.44f, h, 0xFFCE1126.toInt(), p)
            drawStar(c, w * 0.15f, h * 0.50f, h * 0.085f, h * 0.038f, 7, -90f, 0xFFFFFFFF.toInt(), p)
        }
        put("PS") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF007A3D.toInt())
            drawHoistTriangle(c, w * 0.40f, h, 0xFFCE1126.toInt(), p)
        }
        put("SD") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFD21034.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt())
            drawHoistTriangle(c, w * 0.40f, h, 0xFF007229.toInt(), p)
        }
        put("CZ") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFFFFFFF.toInt(), 0xFFD7141A.toInt())
            drawHoistTriangle(c, w * 0.50f, h, 0xFF11457E.toInt(), p)
        }
        put("AZ") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFF00B5E2.toInt(), 0xFFEF3340.toInt(), 0xFF509E2F.toInt())
            drawCrescent(c, w * 0.46f, h * 0.50f, h * 0.135f, h * 0.108f, h * 0.036f, 0xFFFFFFFF.toInt(), p)
            drawStar(c, w * 0.575f, h * 0.50f, h * 0.068f, h * 0.030f, 8, -90f, 0xFFFFFFFF.toInt(), p)
        }
        put("GB") { c, w, h, p -> drawUnionJack(c, w, h, p) }
        put("AU") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFF00008B.toInt())
            c.save()
            c.clipRect(0f, 0f, w * 0.50f, h * 0.50f)
            drawUnionJack(c, w * 0.50f, h * 0.50f, p)
            c.restore()
            drawStar(c, w * 0.25f, h * 0.74f, h * 0.115f, h * 0.048f, 7, -90f, 0xFFFFFFFF.toInt(), p)
            drawStar(c, w * 0.75f, h * 0.25f, h * 0.062f, h * 0.026f, 7, -90f, 0xFFFFFFFF.toInt(), p)
            drawStar(c, w * 0.64f, h * 0.44f, h * 0.062f, h * 0.026f, 7, -90f, 0xFFFFFFFF.toInt(), p)
            drawStar(c, w * 0.85f, h * 0.42f, h * 0.062f, h * 0.026f, 7, -90f, 0xFFFFFFFF.toInt(), p)
            drawStar(c, w * 0.75f, h * 0.76f, h * 0.068f, h * 0.028f, 7, -90f, 0xFFFFFFFF.toInt(), p)
        }
        put("NZ") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFF00247D.toInt())
            c.save()
            c.clipRect(0f, 0f, w * 0.50f, h * 0.50f)
            drawUnionJack(c, w * 0.50f, h * 0.50f, p)
            c.restore()
            listOf(
                w * 0.75f to h * 0.23f,
                w * 0.64f to h * 0.42f,
                w * 0.85f to h * 0.39f,
                w * 0.75f to h * 0.76f,
            ).forEach { (sx, sy) ->
                drawStar(c, sx, sy, h * 0.072f, h * 0.030f, 5, -90f, 0xFFFFFFFF.toInt(), p)
                drawStar(c, sx, sy, h * 0.048f, h * 0.020f, 5, -90f, 0xFFCC142B.toInt(), p)
            }
        }
        put("US") { c, w, h, p ->
            val stripeH = h / 13f
            for (i in 0 until 13) {
                p.color = if (i % 2 == 0) 0xFFB22234.toInt() else 0xFFFFFFFF.toInt()
                c.drawRect(0f, i * stripeH, w, (i + 1) * stripeH + 0.5f, p)
            }
            val cw = w * 0.42f
            val ch = stripeH * 7f
            p.color = 0xFF3C3B6E.toInt()
            c.drawRect(0f, 0f, cw, ch, p)
            p.color = 0xFFFFFFFF.toInt()
            val dotR = (h * 0.024f).coerceAtLeast(0.8f)
            for (row in 0 until 4) {
                val cols = if (row % 2 == 0) 5 else 4
                val offset = if (row % 2 == 0) 0f else cw / 10f
                for (col in 0 until cols) {
                    val sx = cw * 0.11f + offset + col * (cw * 0.195f)
                    val sy = ch * 0.16f + row * (ch * 0.22f)
                    c.drawCircle(sx, sy, dotR, p)
                }
            }
        }
        put("CH") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFFF0000.toInt())
            drawCross(c, w * 0.50f, h * 0.50f, h * 0.62f, h * 0.20f, 0xFFFFFFFF.toInt(), p)
        }
        put("GE") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFFFFFFF.toInt())
            p.color = 0xFFFF0000.toInt()
            val thick = h * 0.20f
            c.drawRect((w - thick) / 2f, 0f, (w + thick) / 2f, h, p)
            c.drawRect(0f, (h - thick) / 2f, w, (h + thick) / 2f, p)
            val miniLen = h * 0.18f
            val miniThick = h * 0.055f
            listOf(0.24f to 0.22f, 0.76f to 0.22f, 0.24f to 0.78f, 0.76f to 0.78f).forEach { (fx, fy) ->
                drawCross(c, w * fx, h * fy, miniLen, miniThick, 0xFFFF0000.toInt(), p)
            }
        }
        put("GR") { c, w, h, p ->
            val stripeH = h / 9f
            for (i in 0 until 9) {
                p.color = if (i % 2 == 0) 0xFF0D5EAF.toInt() else 0xFFFFFFFF.toInt()
                c.drawRect(0f, i * stripeH, w, (i + 1) * stripeH + 0.5f, p)
            }
            val side = stripeH * 5f
            p.color = 0xFF0D5EAF.toInt()
            c.drawRect(0f, 0f, side, side, p)
            p.color = 0xFFFFFFFF.toInt()
            c.drawRect(side * 0.40f, 0f, side * 0.60f, side, p)
            c.drawRect(0f, side * 0.40f, side, side * 0.60f, p)
        }
        put("JP") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFFFFFFF.toInt())
            p.color = 0xFFBC002D.toInt()
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.30f, p)
        }
        put("BD") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFF006A4E.toInt())
            p.color = 0xFFF42A41.toInt()
            c.drawCircle(w * 0.45f, h * 0.50f, h * 0.31f, p)
        }
        put("KR") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFFFFFFF.toInt())
            val cx = w * 0.50f
            val cy = h * 0.50f
            val r = h * 0.25f
            p.color = 0xFFCD2E3A.toInt()
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 180f, 180f, true, p)
            p.color = 0xFF0047A0.toInt()
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 0f, 180f, true, p)
            p.color = 0xFFCD2E3A.toInt()
            c.drawCircle(cx - r * 0.5f, cy, r * 0.5f, p)
            p.color = 0xFF0047A0.toInt()
            c.drawCircle(cx + r * 0.5f, cy, r * 0.5f, p)
            p.color = 0xFF000000.toInt()
            val barW = w * 0.11f
            val barH = h * 0.045f
            listOf(
                Triple(w * 0.21f, h * 0.24f, -34f),
                Triple(w * 0.79f, h * 0.24f, 34f),
                Triple(w * 0.21f, h * 0.76f, 34f),
                Triple(w * 0.79f, h * 0.76f, -34f),
            ).forEach { (bx, by, deg) ->
                c.save()
                c.translate(bx, by)
                c.rotate(deg)
                c.drawRect(-barW * 0.5f, -barH * 1.6f, barW * 0.5f, -barH * 0.7f, p)
                c.drawRect(-barW * 0.5f, -barH * 0.3f, barW * 0.5f, barH * 0.6f, p)
                c.drawRect(-barW * 0.5f, barH * 1.0f, barW * 0.5f, barH * 1.9f, p)
                c.restore()
            }
        }
        put("CN") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFDE2910.toInt())
            drawStar(c, w * 0.18f, h * 0.26f, h * 0.135f, h * 0.052f, 5, -90f, 0xFFFFDE00.toInt(), p)
            listOf(
                w * 0.34f to h * 0.12f,
                w * 0.40f to h * 0.23f,
                w * 0.40f to h * 0.37f,
                w * 0.34f to h * 0.47f,
            ).forEach { (sx, sy) ->
                drawStar(c, sx, sy, h * 0.048f, h * 0.019f, 5, -90f, 0xFFFFDE00.toInt(), p)
            }
        }
        put("VN") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFDA251D.toInt())
            drawStar(c, w * 0.50f, h * 0.50f, h * 0.28f, h * 0.11f, 5, -90f, 0xFFFFFF00.toInt(), p)
        }
        put("MA") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFC1272D.toInt())
            drawStarOutline(c, w * 0.50f, h * 0.50f, h * 0.24f, 0xFF006233.toInt(), h * 0.045f, p)
        }
        put("TW") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFFE0000.toInt())
            p.color = 0xFF000095.toInt()
            c.drawRect(0f, 0f, w * 0.50f, h * 0.50f, p)
            drawStar(c, w * 0.25f, h * 0.25f, h * 0.16f, h * 0.085f, 12, -90f, 0xFFFFFFFF.toInt(), p)
        }
        put("HK") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFDE2910.toInt())
            val cx = w * 0.50f
            val cy = h * 0.50f
            p.color = 0xFFFFFFFF.toInt()
            for (k in 0 until 5) {
                val ang = Math.toRadians((k * 72 - 90).toDouble())
                c.drawCircle(cx + (cos(ang) * h * 0.155f).toFloat(), cy + (sin(ang) * h * 0.155f).toFloat(), h * 0.095f, p)
            }
            p.color = 0xFFDE2910.toInt()
            c.drawCircle(cx, cy, h * 0.055f, p)
        }
        put("CA") { c, w, h, p ->
            vStripes(c, w, h, p, 0xFFFF0000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF0000.toInt())
            p.color = 0xFFFFFFFF.toInt()
            c.drawRect(w * 0.25f, 0f, w * 0.75f, h, p)
            drawMapleLeaf(c, w * 0.50f, h * 0.51f, h * 0.34f, 0xFFFF0000.toInt(), p)
        }
        put("BR") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFF009C3B.toInt())
            p.color = 0xFFFFDF00.toInt()
            val diamond = Path().apply {
                moveTo(w * 0.50f, h * 0.13f)
                lineTo(w * 0.87f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.87f)
                lineTo(w * 0.13f, h * 0.50f)
                close()
            }
            c.drawPath(diamond, p)
            p.color = 0xFF002776.toInt()
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.21f, p)
            p.color = 0xFFFFFFFF.toInt()
            c.save()
            c.rotate(-12f, w * 0.50f, h * 0.50f)
            c.drawRect(w * 0.365f, h * 0.485f, w * 0.635f, h * 0.535f, p)
            c.restore()
        }
        put("ES") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFAA151B.toInt(), 0xFFF1BF00.toInt(), 0xFFF1BF00.toInt(), 0xFFAA151B.toInt())
            p.color = 0xFFAA151B.toInt()
            c.drawRoundRect(RectF(w * 0.24f, h * 0.36f, w * 0.35f, h * 0.64f), h * 0.04f, h * 0.04f, p)
        }
        put("PT") { c, w, h, p ->
            p.color = 0xFF006600.toInt()
            c.drawRect(0f, 0f, w * 0.40f, h, p)
            p.color = 0xFFFF0000.toInt()
            c.drawRect(w * 0.40f, 0f, w, h, p)
            p.color = 0xFFFFFF00.toInt()
            c.drawCircle(w * 0.40f, h * 0.50f, h * 0.21f, p)
            p.color = 0xFFFFFFFF.toInt()
            c.drawCircle(w * 0.40f, h * 0.50f, h * 0.13f, p)
        }
        put("IR") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFF239F40.toInt(), 0xFFFFFFFF.toInt(), 0xFFDA0000.toInt())
            p.color = 0xFFDA0000.toInt()
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.095f, p)
            p.color = 0xFFFFFFFF.toInt()
            c.drawCircle(w * 0.50f, h * 0.485f, h * 0.055f, p)
            p.color = 0xFFDA0000.toInt()
            c.drawRect(w * 0.488f, h * 0.40f, w * 0.512f, h * 0.58f, p)
        }
        put("IN") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFFF9933.toInt(), 0xFFFFFFFF.toInt(), 0xFF138808.toInt())
            val prev = p.style
            p.color = 0xFF000080.toInt()
            p.style = Paint.Style.STROKE
            p.strokeWidth = (h * 0.04f).coerceAtLeast(1.2f)
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.12f, p)
            p.style = prev
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.04f, p)
        }
        put("AR") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFF74ACDF.toInt(), 0xFFFFFFFF.toInt(), 0xFF74ACDF.toInt())
            p.color = 0xFFF6B40E.toInt()
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.105f, p)
        }
        put("MX") { c, w, h, p ->
            vStripes(c, w, h, p, 0xFF006847.toInt(), 0xFFFFFFFF.toInt(), 0xFFCE1126.toInt())
            p.color = 0xFF7B4B2A.toInt()
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.095f, p)
        }
        put("MD") { c, w, h, p ->
            vStripes(c, w, h, p, 0xFF0046AE.toInt(), 0xFFFFD200.toInt(), 0xFFCC092F.toInt())
            p.color = 0xFF8B5A2B.toInt()
            c.drawRoundRect(RectF(w * 0.44f, h * 0.37f, w * 0.56f, h * 0.63f), h * 0.03f, h * 0.03f, p)
        }
        put("HR") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFFF0000.toInt(), 0xFFFFFFFF.toInt(), 0xFF171796.toInt())
            p.color = 0xFFFF0000.toInt()
            c.drawRoundRect(RectF(w * 0.43f, h * 0.34f, w * 0.57f, h * 0.66f), h * 0.04f, h * 0.04f, p)
        }
        put("RS") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFC6363C.toInt(), 0xFF0C4076.toInt(), 0xFFFFFFFF.toInt())
            p.color = 0xFFFFFFFF.toInt()
            c.drawRoundRect(RectF(w * 0.28f, h * 0.33f, w * 0.41f, h * 0.67f), h * 0.04f, h * 0.04f, p)
        }
        put("SI") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFFFFFFF.toInt(), 0xFF005CE6.toInt(), 0xFFFF0000.toInt())
            p.color = 0xFF005CE6.toInt()
            c.drawRoundRect(RectF(w * 0.21f, h * 0.22f, w * 0.33f, h * 0.48f), h * 0.04f, h * 0.04f, p)
        }
        put("SK") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFFFFFFF.toInt(), 0xFF0B4EA2.toInt(), 0xFFEE1C25.toInt())
            p.color = 0xFFEE1C25.toInt()
            c.drawRoundRect(RectF(w * 0.22f, h * 0.27f, w * 0.38f, h * 0.72f), h * 0.05f, h * 0.05f, p)
        }
        put("EG") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFCE1126.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt())
            p.color = 0xFFC09300.toInt()
            c.drawRoundRect(RectF(w * 0.45f, h * 0.39f, w * 0.55f, h * 0.61f), h * 0.03f, h * 0.03f, p)
        }
        put("IQ") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFCE1126.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt())
            p.color = 0xFF007A3D.toInt()
            c.drawRect(w * 0.34f, h * 0.44f, w * 0.66f, h * 0.56f, p)
        }
        put("SY") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFCE1126.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt())
            drawStar(c, w * 0.36f, h * 0.50f, h * 0.095f, h * 0.038f, 5, -90f, 0xFF007A3D.toInt(), p)
            drawStar(c, w * 0.64f, h * 0.50f, h * 0.095f, h * 0.038f, 5, -90f, 0xFF007A3D.toInt(), p)
        }
        put("SG") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFEF3340.toInt(), 0xFFFFFFFF.toInt())
            drawCrescent(c, w * 0.22f, h * 0.25f, h * 0.16f, h * 0.135f, h * 0.045f, 0xFFFFFFFF.toInt(), p)
            listOf(
                w * 0.34f to h * 0.15f,
                w * 0.40f to h * 0.23f,
                w * 0.37f to h * 0.34f,
                w * 0.29f to h * 0.34f,
                w * 0.27f to h * 0.23f,
            ).forEach { (sx, sy) ->
                drawStar(c, sx, sy, h * 0.038f, h * 0.015f, 5, -90f, 0xFFFFFFFF.toInt(), p)
            }
        }
        put("PK") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFF01411C.toInt())
            p.color = 0xFFFFFFFF.toInt()
            c.drawRect(0f, 0f, w * 0.25f, h, p)
            drawCrescent(c, w * 0.60f, h * 0.52f, h * 0.24f, h * 0.21f, h * 0.06f, 0xFFFFFFFF.toInt(), p)
            drawStar(c, w * 0.72f, h * 0.37f, h * 0.085f, h * 0.034f, 5, -55f, 0xFFFFFFFF.toInt(), p)
        }
        put("TN") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFE70013.toInt())
            p.color = 0xFFFFFFFF.toInt()
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.26f, p)
            drawCrescent(c, w * 0.51f, h * 0.50f, h * 0.17f, h * 0.135f, h * 0.042f, 0xFFE70013.toInt(), p)
            drawStar(c, w * 0.565f, h * 0.50f, h * 0.082f, h * 0.033f, 5, -18f, 0xFFE70013.toInt(), p)
        }
        put("DZ") { c, w, h, p ->
            vStripes(c, w, h, p, 0xFF006633.toInt(), 0xFFFFFFFF.toInt())
            drawCrescent(c, w * 0.51f, h * 0.50f, h * 0.23f, h * 0.185f, h * 0.055f, 0xFFD21034.toInt(), p)
            drawStar(c, w * 0.58f, h * 0.50f, h * 0.105f, h * 0.042f, 5, -18f, 0xFFD21034.toInt(), p)
        }
        put("SA") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFF006C35.toInt())
            p.color = 0xFFFFFFFF.toInt()
            c.drawRoundRect(RectF(w * 0.22f, h * 0.33f, w * 0.78f, h * 0.50f), h * 0.03f, h * 0.03f, p)
            c.drawRect(w * 0.24f, h * 0.62f, w * 0.76f, h * 0.675f, p)
            c.drawRect(w * 0.71f, h * 0.58f, w * 0.74f, h * 0.715f, p)
        }
        put("QA") { c, w, h, p -> drawSerratedHoist(c, w, h, 0xFF8D1B3D.toInt(), 9, p) }
        put("BH") { c, w, h, p -> drawSerratedHoist(c, w, h, 0xFFCE1126.toInt(), 5, p) }
        put("OM") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFFFFFFF.toInt(), 0xFFDB161B.toInt(), 0xFF008000.toInt())
            p.color = 0xFFDB161B.toInt()
            c.drawRect(0f, 0f, w * 0.28f, h, p)
            p.color = 0xFFFFFFFF.toInt()
            c.drawCircle(w * 0.14f, h * 0.19f, h * 0.07f, p)
        }
        put("IL") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFFFFFFF.toInt())
            p.color = 0xFF0038B8.toInt()
            c.drawRect(0f, h * 0.14f, w, h * 0.29f, p)
            c.drawRect(0f, h * 0.71f, w, h * 0.86f, p)
            drawHexagramOutline(c, w * 0.50f, h * 0.50f, h * 0.175f, 0xFF0038B8.toInt(), h * 0.038f, p)
        }
        put("LB") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFEE161F.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFEE161F.toInt())
            p.color = 0xFF00A651.toInt()
            val tree = Path().apply {
                moveTo(w * 0.50f, h * 0.30f)
                lineTo(w * 0.61f, h * 0.62f)
                lineTo(w * 0.525f, h * 0.62f)
                lineTo(w * 0.525f, h * 0.70f)
                lineTo(w * 0.475f, h * 0.70f)
                lineTo(w * 0.475f, h * 0.62f)
                lineTo(w * 0.39f, h * 0.62f)
                close()
            }
            c.drawPath(tree, p)
        }
        put("MY") { c, w, h, p ->
            val stripeH = h / 14f
            for (i in 0 until 14) {
                p.color = if (i % 2 == 0) 0xFFCC0001.toInt() else 0xFFFFFFFF.toInt()
                c.drawRect(0f, i * stripeH, w, (i + 1) * stripeH + 0.5f, p)
            }
            p.color = 0xFF010066.toInt()
            c.drawRect(0f, 0f, w * 0.50f, stripeH * 8f, p)
            drawCrescent(c, w * 0.21f, stripeH * 4f, h * 0.16f, h * 0.135f, h * 0.042f, 0xFFFFCC00.toInt(), p)
            drawStar(c, w * 0.33f, stripeH * 4f, h * 0.095f, h * 0.045f, 14, -90f, 0xFFFFCC00.toInt(), p)
        }
        put("PH") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFF0038A8.toInt(), 0xFFCE1126.toInt())
            drawHoistTriangle(c, w * 0.42f, h, 0xFFFFFFFF.toInt(), p)
            p.color = 0xFFFCD116.toInt()
            c.drawCircle(w * 0.17f, h * 0.50f, h * 0.11f, p)
        }
        put("CL") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFFFFFFF.toInt(), 0xFFD52B1E.toInt())
            p.color = 0xFF0039A6.toInt()
            c.drawRect(0f, 0f, h * 0.50f, h * 0.50f, p)
            drawStar(c, h * 0.25f, h * 0.25f, h * 0.145f, h * 0.058f, 5, -90f, 0xFFFFFFFF.toInt(), p)
        }
        put("ZA") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFE03C31.toInt(), 0xFF001489.toInt())
            p.color = 0xFFFFFFFF.toInt()
            val whiteY = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.12f, 0f)
                lineTo(w * 0.52f, h * 0.36f)
                lineTo(w, h * 0.36f)
                lineTo(w, h * 0.64f)
                lineTo(w * 0.52f, h * 0.64f)
                lineTo(w * 0.12f, h)
                lineTo(0f, h)
                close()
            }
            c.drawPath(whiteY, p)
            p.color = 0xFF007749.toInt()
            val greenY = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.07f, 0f)
                lineTo(w * 0.50f, h * 0.41f)
                lineTo(w, h * 0.41f)
                lineTo(w, h * 0.59f)
                lineTo(w * 0.50f, h * 0.59f)
                lineTo(w * 0.07f, h)
                lineTo(0f, h)
                close()
            }
            c.drawPath(greenY, p)
            drawHoistTriangle(c, w * 0.33f, h, 0xFFFFB81C.toInt(), p)
            p.color = 0xFF000000.toInt()
            val blackTri = Path().apply {
                moveTo(0f, h * 0.11f)
                lineTo(w * 0.26f, h * 0.50f)
                lineTo(0f, h * 0.89f)
                close()
            }
            c.drawPath(blackTri, p)
        }
        put("KZ") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFF00AFCA.toInt())
            p.color = 0xFFFEC50C.toInt()
            c.drawCircle(w * 0.50f, h * 0.45f, h * 0.16f, p)
            c.drawRect(w * 0.08f, h * 0.12f, w * 0.14f, h * 0.88f, p)
        }
        put("UZ") { c, w, h, p ->
            p.color = 0xFF0099B5.toInt()
            c.drawRect(0f, 0f, w, h * 0.31f, p)
            p.color = 0xFFCE1126.toInt()
            c.drawRect(0f, h * 0.31f, w, h * 0.35f, p)
            p.color = 0xFFFFFFFF.toInt()
            c.drawRect(0f, h * 0.35f, w, h * 0.65f, p)
            p.color = 0xFFCE1126.toInt()
            c.drawRect(0f, h * 0.65f, w, h * 0.69f, p)
            p.color = 0xFF1EB53A.toInt()
            c.drawRect(0f, h * 0.69f, w, h, p)
            drawCrescent(c, w * 0.16f, h * 0.155f, h * 0.105f, h * 0.088f, h * 0.03f, 0xFFFFFFFF.toInt(), p)
        }
        put("BY") { c, w, h, p ->
            hStripes(c, w, h, p, 0xFFC8313E.toInt(), 0xFFC8313E.toInt(), 0xFF4AA657.toInt())
            p.color = 0xFFFFFFFF.toInt()
            c.drawRect(0f, 0f, w * 0.14f, h, p)
            p.color = 0xFFC8313E.toInt()
            c.drawRect(w * 0.04f, 0f, w * 0.10f, h, p)
        }
        put("BA") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFF002395.toInt())
            p.color = 0xFFFECD00.toInt()
            val tri = Path().apply {
                moveTo(w * 0.28f, 0f)
                lineTo(w * 0.78f, 0f)
                lineTo(w * 0.78f, h)
                close()
            }
            c.drawPath(tri, p)
            for (k in 0 until 6) {
                val t = k / 5f
                drawStar(
                    c,
                    w * (0.21f + t * 0.45f),
                    h * (0.09f + t * 0.80f),
                    h * 0.065f,
                    h * 0.026f,
                    5,
                    -90f,
                    0xFFFFFFFF.toInt(),
                    p,
                )
            }
        }
        put("MK") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFD20000.toInt())
            p.color = 0xFFFFE600.toInt()
            val cx = w * 0.50f
            val cy = h * 0.50f
            listOf(
                listOf(cx to cy, 0f to 0f, w * 0.14f to 0f),
                listOf(cx to cy, w * 0.45f to 0f, w * 0.55f to 0f),
                listOf(cx to cy, w * 0.86f to 0f, w to 0f),
                listOf(cx to cy, w to h * 0.42f, w to h * 0.58f),
                listOf(cx to cy, w to h, w * 0.86f to h),
                listOf(cx to cy, w * 0.55f to h, w * 0.45f to h),
                listOf(cx to cy, w * 0.14f to h, 0f to h),
                listOf(cx to cy, 0f to h * 0.58f, 0f to h * 0.42f),
            ).forEach { pts ->
                val ray = Path().apply {
                    moveTo(pts[0].first, pts[0].second)
                    lineTo(pts[1].first, pts[1].second)
                    lineTo(pts[2].first, pts[2].second)
                    close()
                }
                c.drawPath(ray, p)
            }
            c.drawCircle(cx, cy, h * 0.17f, p)
        }
        put("ME") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFC40308.toInt())
            val prev = p.style
            p.color = 0xFFD4AF37.toInt()
            p.style = Paint.Style.STROKE
            p.strokeWidth = (h * 0.08f).coerceAtLeast(2f)
            c.drawRect(0f, 0f, w, h, p)
            p.style = prev
            c.drawCircle(w * 0.50f, h * 0.50f, h * 0.16f, p)
        }
        put("CY") { c, w, h, p ->
            fillBg(c, w, h, p, 0xFFFFFFFF.toInt())
            p.color = 0xFFD57800.toInt()
            c.drawOval(RectF(w * 0.34f, h * 0.32f, w * 0.66f, h * 0.56f), p)
            p.color = 0xFF4E5B31.toInt()
            c.drawRect(w * 0.38f, h * 0.68f, w * 0.62f, h * 0.74f, p)
        }
        put("MT") { c, w, h, p ->
            vStripes(c, w, h, p, 0xFFFFFFFF.toInt(), 0xFFCF142B.toInt())
            drawCross(c, w * 0.14f, h * 0.22f, h * 0.18f, h * 0.055f, 0xFFC0C0C0.toInt(), p)
        }
    }

    fun hasVectorFlag(code: String?): Boolean {
        val norm = code?.trim()?.uppercase(Locale.ROOT) ?: return false
        return drawers.containsKey(norm)
    }

    fun drawFlag(
        canvas: Canvas,
        code: String,
        width: Float,
        height: Float,
        cornerRadius: Float,
        isDark: Boolean = false,
    ) {
        if (width <= 0f || height <= 0f) return
        val norm = code.trim().uppercase(Locale.ROOT)
        val save = canvas.save()
        val clip = Path().apply {
            addRoundRect(RectF(0f, 0f, width, height), cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clip)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val drawer = drawers[norm]
        if (drawer != null) {
            drawer(canvas, width, height, paint)
        } else {
            paint.color = if (isDark) 0xFF28354C.toInt() else 0xFFEAF0F7.toInt()
            canvas.drawRect(0f, 0f, width, height, paint)
            val emoji = CountryResolver.flagEmoji(norm)
            if (emoji.isNotEmpty()) {
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = height * 0.78f
                val fm = paint.fontMetrics
                val baseline = (height - fm.ascent - fm.descent) * 0.5f
                canvas.drawText(emoji, width * 0.5f, baseline, paint)
            }
        }

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (min(width, height) * 0.032f).coerceIn(1f, 1.8f)
            color = if (isDark) 0x2EFFFFFF else 0x1F000000
        }
        canvas.drawRoundRect(
            RectF(border.strokeWidth * 0.5f, border.strokeWidth * 0.5f, width - border.strokeWidth * 0.5f, height - border.strokeWidth * 0.5f),
            cornerRadius,
            cornerRadius,
            border,
        )
        canvas.restoreToCount(save)
    }

    fun getFlagBitmap(
        code: String,
        widthPx: Int = 96,
        heightPx: Int = 64,
        cornerRadiusPx: Float = 10f,
        isDark: Boolean = false,
    ): Bitmap {
        val norm = code.trim().uppercase(Locale.ROOT)
        val key = "$norm:$widthPx:$heightPx:${cornerRadiusPx.toInt()}:$isDark"
        return bitmapCache.getOrPut(key) {
            val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            drawFlag(c, norm, widthPx.toFloat(), heightPx.toFloat(), cornerRadiusPx, isDark)
            bmp
        }
    }

    private fun fillBg(c: Canvas, w: Float, h: Float, p: Paint, color: Int) {
        p.color = color
        c.drawRect(0f, 0f, w, h, p)
    }

    private fun hStripes(c: Canvas, w: Float, h: Float, p: Paint, vararg colors: Int) {
        val bandH = h / colors.size.toFloat()
        for (i in colors.indices) {
            p.color = colors[i]
            c.drawRect(0f, i * bandH, w, (i + 1) * bandH + 0.5f, p)
        }
    }

    private fun vStripes(c: Canvas, w: Float, h: Float, p: Paint, vararg colors: Int) {
        val bandW = w / colors.size.toFloat()
        for (i in colors.indices) {
            p.color = colors[i]
            c.drawRect(i * bandW, 0f, (i + 1) * bandW + 0.5f, h, p)
        }
    }

    private fun nordicCross(
        c: Canvas,
        w: Float,
        h: Float,
        p: Paint,
        bg: Int,
        outerCross: Int,
        innerCross: Int?,
        hoistRatio: Float,
    ) {
        fillBg(c, w, h, p, bg)
        val outerThick = h * 0.24f
        val crossX = w * hoistRatio
        p.color = outerCross
        c.drawRect(crossX - outerThick * 0.5f, 0f, crossX + outerThick * 0.5f, h, p)
        c.drawRect(0f, (h - outerThick) * 0.5f, w, (h + outerThick) * 0.5f, p)
        if (innerCross != null) {
            val innerThick = h * 0.12f
            p.color = innerCross
            c.drawRect(crossX - innerThick * 0.5f, 0f, crossX + innerThick * 0.5f, h, p)
            c.drawRect(0f, (h - innerThick) * 0.5f, w, (h + innerThick) * 0.5f, p)
        }
    }

    private fun drawUnionJack(c: Canvas, w: Float, h: Float, p: Paint) {
        fillBg(c, w, h, p, 0xFF012169.toInt())
        val prevStyle = p.style
        val prevCap = p.strokeCap
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.BUTT

        p.color = 0xFFFFFFFF.toInt()
        p.strokeWidth = h * 0.20f
        c.drawLine(0f, 0f, w, h, p)
        c.drawLine(0f, h, w, 0f, p)

        p.color = 0xFFC8102E.toInt()
        p.strokeWidth = h * 0.085f
        c.drawLine(0f, 0f, w, h, p)
        c.drawLine(0f, h, w, 0f, p)

        p.style = Paint.Style.FILL
        val whiteW = h * 0.33f
        p.color = 0xFFFFFFFF.toInt()
        c.drawRect((w - whiteW) * 0.5f, 0f, (w + whiteW) * 0.5f, h, p)
        c.drawRect(0f, (h - whiteW) * 0.5f, w, (h + whiteW) * 0.5f, p)

        val redW = h * 0.20f
        p.color = 0xFFC8102E.toInt()
        c.drawRect((w - redW) * 0.5f, 0f, (w + redW) * 0.5f, h, p)
        c.drawRect(0f, (h - redW) * 0.5f, w, (h + redW) * 0.5f, p)

        p.style = prevStyle
        p.strokeCap = prevCap
    }

    private fun drawHoistTriangle(c: Canvas, apexX: Float, h: Float, color: Int, p: Paint) {
        p.color = color
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(apexX, h * 0.5f)
            lineTo(0f, h)
            close()
        }
        c.drawPath(path, p)
    }

    private fun drawSerratedHoist(c: Canvas, w: Float, h: Float, mainColor: Int, teeth: Int, p: Paint) {
        fillBg(c, w, h, p, mainColor)
        p.color = 0xFFFFFFFF.toInt()
        val xLeft = w * 0.28f
        val xTip = w * 0.37f
        val step = h / teeth.toFloat()
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(xLeft, 0f)
            for (i in 0 until teeth) {
                lineTo(xTip, step * (i + 0.5f))
                lineTo(xLeft, step * (i + 1f))
            }
            lineTo(0f, h)
            close()
        }
        c.drawPath(path, p)
    }

    private fun drawCrescent(
        c: Canvas,
        cx: Float,
        cy: Float,
        rOuter: Float,
        rInner: Float,
        innerOffsetX: Float,
        color: Int,
        p: Paint,
    ) {
        val outer = Path().apply { addCircle(cx, cy, rOuter, Path.Direction.CW) }
        val inner = Path().apply { addCircle(cx + innerOffsetX, cy, rInner, Path.Direction.CW) }
        outer.op(inner, Path.Op.DIFFERENCE)
        p.color = color
        c.drawPath(outer, p)
    }

    private fun drawStar(
        c: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        innerR: Float,
        points: Int,
        startDeg: Float,
        color: Int,
        p: Paint,
    ) {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val ang = Math.toRadians((startDeg + i * (360f / total)).toDouble())
            val x = cx + (cos(ang) * r).toFloat()
            val y = cy + (sin(ang) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        p.color = color
        c.drawPath(path, p)
    }

    private fun drawStarOutline(
        c: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        color: Int,
        strokeW: Float,
        p: Paint,
    ) {
        val path = Path()
        val order = intArrayOf(0, 2, 4, 1, 3)
        for (idx in order.indices) {
            val ang = Math.toRadians((-90f + order[idx] * 72f).toDouble())
            val x = cx + (cos(ang) * r).toFloat()
            val y = cy + (sin(ang) * r).toFloat()
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        val prev = p.style
        p.style = Paint.Style.STROKE
        p.strokeWidth = strokeW.coerceAtLeast(1.2f)
        p.color = color
        c.drawPath(path, p)
        p.style = prev
    }

    private fun drawHexagramOutline(
        c: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        color: Int,
        strokeW: Float,
        p: Paint,
    ) {
        val prev = p.style
        p.style = Paint.Style.STROKE
        p.strokeWidth = strokeW.coerceAtLeast(1.2f)
        p.color = color
        for (startDeg in listOf(-90f, 90f)) {
            val tri = Path()
            for (i in 0 until 3) {
                val ang = Math.toRadians((startDeg + i * 120f).toDouble())
                val x = cx + (cos(ang) * r).toFloat()
                val y = cy + (sin(ang) * r).toFloat()
                if (i == 0) tri.moveTo(x, y) else tri.lineTo(x, y)
            }
            tri.close()
            c.drawPath(tri, p)
        }
        p.style = prev
    }

    private fun drawCross(
        c: Canvas,
        cx: Float,
        cy: Float,
        armLen: Float,
        armThick: Float,
        color: Int,
        p: Paint,
    ) {
        p.color = color
        c.drawRect(cx - armThick * 0.5f, cy - armLen * 0.5f, cx + armThick * 0.5f, cy + armLen * 0.5f, p)
        c.drawRect(cx - armLen * 0.5f, cy - armThick * 0.5f, cx + armLen * 0.5f, cy + armThick * 0.5f, p)
    }

    private fun drawMapleLeaf(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, p: Paint) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.18f, cy - r * 0.55f)
            lineTo(cx + r * 0.42f, cy - r * 0.65f)
            lineTo(cx + r * 0.34f, cy - r * 0.25f)
            lineTo(cx + r * 0.85f, cy - r * 0.30f)
            lineTo(cx + r * 0.68f, cy + r * 0.08f)
            lineTo(cx + r * 0.80f, cy + r * 0.22f)
            lineTo(cx + r * 0.25f, cy + r * 0.42f)
            lineTo(cx + r * 0.32f, cy + r * 0.60f)
            lineTo(cx + r * 0.06f, cy + r * 0.55f)
            lineTo(cx + r * 0.06f, cy + r * 0.92f)
            lineTo(cx - r * 0.06f, cy + r * 0.92f)
            lineTo(cx - r * 0.06f, cy + r * 0.55f)
            lineTo(cx - r * 0.32f, cy + r * 0.60f)
            lineTo(cx - r * 0.25f, cy + r * 0.42f)
            lineTo(cx - r * 0.80f, cy + r * 0.22f)
            lineTo(cx - r * 0.68f, cy + r * 0.08f)
            lineTo(cx - r * 0.85f, cy - r * 0.30f)
            lineTo(cx - r * 0.34f, cy - r * 0.25f)
            lineTo(cx - r * 0.42f, cy - r * 0.65f)
            lineTo(cx - r * 0.18f, cy - r * 0.55f)
            close()
        }
        p.color = color
        c.drawPath(path, p)
    }

    /** Crisp geometric double-headed eagle silhouette for Albania (AL). */
    private fun drawDoubleHeadedEagle(c: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        p.color = 0xFF000000.toInt()
        // Central body + tail
        val body = Path().apply {
            moveTo(cx, cy - r * 0.38f)
            lineTo(cx + r * 0.22f, cy - r * 0.18f)
            lineTo(cx + r * 0.18f, cy + r * 0.38f)
            lineTo(cx + r * 0.28f, cy + r * 0.78f)
            lineTo(cx + r * 0.08f, cy + r * 0.65f)
            lineTo(cx, cy + r * 0.92f)
            lineTo(cx - r * 0.08f, cy + r * 0.65f)
            lineTo(cx - r * 0.28f, cy + r * 0.78f)
            lineTo(cx - r * 0.18f, cy + r * 0.38f)
            lineTo(cx - r * 0.22f, cy - r * 0.18f)
            close()
        }
        c.drawPath(body, p)
        // Symmetrical swept wings + claws + twin necks & beaks
        for (sign in listOf(-1f, 1f)) {
            val wing = Path().apply {
                moveTo(cx + sign * r * 0.14f, cy - r * 0.16f)
                lineTo(cx + sign * r * 0.88f, cy - r * 0.44f)
                lineTo(cx + sign * r * 0.92f, cy - r * 0.16f)
                lineTo(cx + sign * r * 0.64f, cy - r * 0.04f)
                lineTo(cx + sign * r * 0.86f, cy + r * 0.08f)
                lineTo(cx + sign * r * 0.56f, cy + r * 0.18f)
                lineTo(cx + sign * r * 0.72f, cy + r * 0.28f)
                lineTo(cx + sign * r * 0.16f, cy + r * 0.26f)
                close()
            }
            c.drawPath(wing, p)

            val neck = Path().apply {
                moveTo(cx + sign * r * 0.06f, cy - r * 0.24f)
                lineTo(cx + sign * r * 0.26f, cy - r * 0.74f)
                lineTo(cx + sign * r * 0.52f, cy - r * 0.78f)
                lineTo(cx + sign * r * 0.38f, cy - r * 0.62f)
                lineTo(cx + sign * r * 0.50f, cy - r * 0.54f)
                lineTo(cx + sign * r * 0.24f, cy - r * 0.52f)
                lineTo(cx + sign * r * 0.16f, cy - r * 0.16f)
                close()
            }
            c.drawPath(neck, p)

            val leg = Path().apply {
                moveTo(cx + sign * r * 0.14f, cy + r * 0.30f)
                lineTo(cx + sign * r * 0.58f, cy + r * 0.64f)
                lineTo(cx + sign * r * 0.48f, cy + r * 0.76f)
                lineTo(cx + sign * r * 0.10f, cy + r * 0.46f)
                close()
            }
            c.drawPath(leg, p)
        }
    }
}

/** Crisp 3:2 rectangular country flag badge; shows a clean globe chip when country is unknown. */
@Composable
fun CountryFlag(
    countryCode: String?,
    modifier: Modifier = Modifier,
    width: Dp = 34.dp,
    height: Dp = 23.dp,
    cornerRadius: Dp = 5.dp,
) {
    val country = CountryResolver.byCode(countryCode)
    val isDark = VeyraTheme.isDark
    val colors = VeyraTheme.colors
    if (country != null) {
        Canvas(
            modifier = modifier
                .size(width, height)
                .clip(RoundedCornerShape(cornerRadius)),
        ) {
            drawIntoCanvas { canvas ->
                FlagRenderer.drawFlag(
                    canvas = canvas.nativeCanvas,
                    code = country.code,
                    width = size.width,
                    height = size.height,
                    cornerRadius = cornerRadius.toPx(),
                    isDark = isDark,
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .size(width, height)
                .clip(RoundedCornerShape(cornerRadius))
                .background(colors.surfaceInset),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
