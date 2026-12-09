package com.solarsearch.ui.common

import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.solarsearch.core.astro.MoonPosition
import com.solarsearch.ui.theme.SunColors
import kotlin.math.abs

/**
 * Partie éclairée du disque lunaire, centrée en ([cx], [cy]).
 * Vue de l'hémisphère nord, la lune croissante est éclairée à droite ; c'est l'inverse au sud.
 */
fun moonLitPath(cx: Float, cy: Float, r: Float, moon: MoonPosition, southern: Boolean): Path {
    val k = moon.illumination.toFloat().coerceIn(0f, 1f)
    // +1 : éclairée à droite, −1 : à gauche.
    val side = if (moon.waxing != southern) 1f else -1f
    val a = r * abs(1 - 2 * k)
    val path = Path()
    if (k < 0.005f) return path
    // Bord éclairé : demi-cercle du haut vers le bas, côté éclairé.
    path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), -90f, 180f * side, true)
    // Terminateur : demi-ellipse du bas vers le haut, bombée du côté éclairé (croissant) ou sombre (gibbeuse).
    val bulgeLit = k < 0.5f
    val sweep = if (bulgeLit) -180f * side else 180f * side
    path.arcTo(RectF(cx - a, cy - r, cx + a, cy + r), 90f, sweep, false)
    path.close()
    return path
}

/** Disque lunaire avec sa phase ; [hidden] l'atténue quand il est caché par le relief ou sous l'horizon. */
fun DrawScope.drawMoonDisk(
    center: Offset,
    radius: Float,
    moon: MoonPosition,
    southern: Boolean,
    hidden: Boolean,
) {
    val alpha = if (hidden) 0.45f else 1f
    drawCircle(SunColors.Moon.copy(alpha = 0.18f * alpha), radius * 1.7f, center)
    drawCircle(SunColors.MoonDark.copy(alpha = 0.9f * alpha), radius, center)
    drawPath(
        moonLitPath(center.x, center.y, radius, moon, southern).asComposePath(),
        SunColors.Moon.copy(alpha = alpha),
    )
    drawCircle(
        Color.White.copy(alpha = 0.7f * alpha),
        radius,
        center,
        style = Stroke(width = 1.5f),
    )
}
