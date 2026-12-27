package com.aurex.browser

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/** Night-sky button colours taken from the chosen pictures: blossom pink, lavender cloud, galaxy blue. */
internal object Night {
    val Accent = Color(0xFFD46A94)
    private val Pink = Color(0xFFFF9EC0)
    private val Lavender = Color(0xFFA98BF5)
    private val Blue = Color(0xFF6FB4FF)

    val rim = Brush.linearGradient(listOf(Pink, Lavender.copy(alpha = 0.55f), Blue))
    val rimSoft = Brush.linearGradient(listOf(Pink.copy(alpha = 0.75f), Color.White.copy(alpha = 0.10f), Blue.copy(alpha = 0.70f)))
    val fill = Brush.linearGradient(listOf(Color(0xFF574696), Color(0xFF263A78)))
    val glow = Brush.linearGradient(listOf(Color(0xFFEE74AA), Color(0xFF9468E0), Color(0xFF4F86E8)))
}

/** A small four-point star in the top right corner. Static, so it costs no battery. */
internal fun Modifier.nightSparkle(): Modifier = drawWithContent {
    drawContent()
    val r = size.height * 0.11f
    val c = Offset(size.width - size.height * 0.40f, size.height * 0.28f)
    val star = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticBezierTo(c.x, c.y, c.x + r, c.y)
        quadraticBezierTo(c.x, c.y, c.x, c.y + r)
        quadraticBezierTo(c.x, c.y, c.x - r, c.y)
        quadraticBezierTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(star, Color.White.copy(alpha = 0.85f))
}
