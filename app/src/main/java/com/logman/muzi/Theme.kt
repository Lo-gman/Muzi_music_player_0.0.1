package com.logman.muzi

import android.graphics.Bitmap
import android.graphics.Color
import androidx.palette.graphics.Palette

class AppTheme(
    val name: String,
    val bg: Int,
    val fg: Int,
    val mute: Int,
    val line: Int,
    val acc: Int,
    val row: Int,
    val bang: Int,
    val light: Boolean,
    val swatchText: Int
)

object Themes {
    val dark = AppTheme(
        "dark", 0xFF101318.toInt(), 0xFFF2F4F7.toInt(), Color.argb(140, 242, 244, 247), Color.argb(41, 242, 244, 247),
        0xFF3B5BFF.toInt(), Color.argb(15, 242, 244, 247), 0xFF00D0FF.toInt(), false, 0xFFE8E8E8.toInt()
    )
    val light = AppTheme(
        "light", 0xFFBCE0DF.toInt(), 0xFF14181D.toInt(), Color.argb(148, 20, 24, 29), Color.argb(51, 20, 24, 29),
        0xFF2A3FD6.toInt(), Color.argb(15, 20, 24, 29), 0xFF0093B8.toInt(), true, 0xFF102020.toInt()
    )
    val purple = AppTheme(
        "purple", 0xFF1D0F3D.toInt(), 0xFFF4ECFF.toInt(), Color.argb(153, 244, 236, 255), Color.argb(51, 244, 236, 255),
        0xFFB970FF.toInt(), Color.argb(20, 244, 236, 255), 0xFF00D0FF.toInt(), false, 0xFFE8E8E8.toInt()
    )
    val blue = AppTheme(
        "blue", 0xFF74CEF5.toInt(), 0xFF0A192F.toInt(), Color.argb(170, 10, 25, 47), Color.argb(50, 10, 25, 47),
        0xFF1A73E8.toInt(), Color.argb(20, 10, 25, 47), 0xFF0D47A1.toInt(), true, 0xFF0A192F.toInt()
    )
    var dynamic = AppTheme(
        "dynamic", 0xFF12161F.toInt(), 0xFFF0F4F8.toInt(), Color.argb(140, 240, 244, 248), Color.argb(40, 240, 244, 248),
        0xFF00D2FF.toInt(), Color.argb(15, 240, 244, 248), 0xFF3B5BFF.toInt(), false, 0xFFE8E8E8.toInt()
    )

    /** Returns all themes including the current dynamic theme. Computed so it always reflects the latest dynamic. */
    fun all(): List<AppTheme> = listOf(dark, light, purple, blue, dynamic)

    fun updateDynamicTheme(bmp: Bitmap?) {
        if (bmp == null || bmp.isRecycled) return
        try {
            val palette = Palette.from(bmp).generate()

            // Extract accent swatch: vibrant -> light vibrant -> dark vibrant -> dominant -> pixel sample
            val accCol = palette.vibrantSwatch?.rgb
                ?: palette.lightVibrantSwatch?.rgb
                ?: palette.darkVibrantSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
                ?: bmp.getPixel(bmp.width / 2, bmp.height / 2)

            // Extract background swatch: dark muted -> dark vibrant -> dominant -> pixel sample
            val darkVal: Int? = palette.darkMutedSwatch?.rgb
                ?: palette.darkVibrantSwatch?.rgb
                ?: palette.dominantSwatch?.rgb

            val bgCol = if (darkVal != null) {
                val hsv = FloatArray(3)
                Color.colorToHSV(darkVal, hsv)
                hsv[2] = minOf(hsv[2], 0.18f)
                Color.HSVToColor(hsv)
            } else {
                val p = bmp.getPixel(bmp.width / 2, bmp.height / 2)
                Color.rgb(Color.red(p) / 4, Color.green(p) / 4, Color.blue(p) / 4)
            }

            // Determine whether the background is light or dark using relative luminance
            val luminance = (0.299f * Color.red(bgCol) + 0.587f * Color.green(bgCol) + 0.114f * Color.blue(bgCol)) / 255f
            val isLight = luminance > 0.5f

            val fgCol = if (isLight) 0xFF14181D.toInt() else 0xFFF2F4F7.toInt()
            val muteCol = if (isLight) Color.argb(148, 20, 24, 29) else Color.argb(160, 242, 244, 247)
            val lineCol = if (isLight) Color.argb(51, 20, 24, 29) else Color.argb(45, 242, 244, 247)
            val rowCol = if (isLight) Color.argb(15, 20, 24, 29) else Color.argb(18, 242, 244, 247)
            val swatchTextCol = if (isLight) 0xFF102020.toInt() else 0xFFE8E8E8.toInt()

            dynamic = AppTheme(
                "dynamic", bgCol, fgCol,
                muteCol, lineCol,
                accCol, rowCol,
                accCol, isLight, swatchTextCol
            )
        } catch (_: Exception) { }
    }

    /** Colour shown inside each theme button in Settings. */
    fun swatch(t: AppTheme): Int = when (t.name) {
        "purple" -> 0xFF7A2FD0.toInt()
        "blue" -> 0xFF1A73E8.toInt()
        "dynamic" -> 0xFF00D2FF.toInt()
        else -> t.bg
    }

    fun byName(n: String): AppTheme = all().firstOrNull { it.name == n } ?: dark
}
