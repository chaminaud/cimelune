package com.solarsearch.ui.common

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText

/**
 * Texte placé sur un point projeté. Ignoré hors de l'écran : un point proche du plan de la caméra
 * peut être projeté à des coordonnées énormes, que `drawText` refuse (exception).
 */
fun DrawScope.drawLabel(tm: TextMeasurer, text: String, topLeft: Offset, style: TextStyle) {
    if (topLeft.x.isNaN() || topLeft.y.isNaN()) return
    if (topLeft.x < -size.width || topLeft.x > size.width - 1f) return
    if (topLeft.y < -size.height || topLeft.y > size.height - 1f) return
    drawText(tm, text, topLeft, style)
}
