package com.akiskounellis.dailytasks.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp

enum class TallyMood { WELCOME, IDLE, EMPTY, DONE, LOADING, ERROR }

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

/** Tally colour roles: light = approved "role" palette, dark = approved "final" palette (same as the prototypes). */
private class TallyColors(
    val card: Color, val line: Color, val fold: Color?, val face: Color, val limb: Color, val clip: Color,
    val box: Color, val boxOn: Color, val boxOff: Color?, val check: Color, val rule: Color, val ruleAlpha: Float,
    val lineW: Float, val limbW: Float, val shadow: Color, val tertiary: Color, val secondary: Color,
)

/**
 * Tally, the notecard mascot, drawn from the shared 120 × 120 artwork.
 * A change in [celebrate] plays the mood's motion once (skipped when system animations are off).
 */
@Composable
fun Tally(mood: TallyMood, size: Dp, modifier: Modifier = Modifier, celebrate: Int = 0) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.surface.luminance() < 0.5f
    val colors = remember(cs, dark) {
        if (!dark) TallyColors(
            card = cs.primaryContainer, line = cs.primary, fold = null, face = cs.onPrimaryContainer, limb = cs.primary,
            clip = cs.tertiary, box = cs.primary, boxOn = cs.primary, boxOff = cs.surfaceContainerLowest, check = cs.onPrimary,
            rule = cs.onPrimaryContainer, ruleAlpha = 0.55f, lineW = 4f, limbW = 5f,
            shadow = cs.onSurface, tertiary = cs.tertiary, secondary = cs.secondary,
        ) else TallyColors(
            card = cs.onPrimaryContainer, line = cs.primary, fold = cs.primary, face = cs.onPrimary, limb = cs.primary,
            clip = cs.tertiary, box = cs.primaryContainer, boxOn = cs.primaryContainer, boxOff = null, check = cs.onPrimaryContainer,
            rule = cs.onPrimary, ruleAlpha = 0.45f, lineW = 3f, limbW = 5.5f,
            shadow = cs.onSurface, tertiary = cs.tertiary, secondary = cs.secondary,
        )
    }

    val context = LocalContext.current
    val lift = remember { Animatable(0f) }
    val wave = remember { Animatable(0f) }
    LaunchedEffect(celebrate) {
        if (celebrate == 0) return@LaunchedEffect
        val animationsOn = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        if (!animationsOn) return@LaunchedEffect
        when (mood) {
            TallyMood.DONE -> {
                lift.animateTo(-8f, tween(300))
                lift.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            TallyMood.WELCOME -> for (a in listOf(-16f, 10f, -8f, 0f)) wave.animateTo(a, tween(200))
            else -> Unit
        }
    }

    Canvas(modifier.size(size).clearAndSetSemantics { }) {
        val s = this.size.width / 120f
        withTransform({
            translate(top = lift.value * s)
            scale(s, s, pivot = Offset.Zero)
        }) {
            drawTally(mood, colors, wave.value)
        }
    }
}

private fun DrawScope.drawTally(mood: TallyMood, c: TallyColors, wave: Float) {
    val w = mood == TallyMood.WELCOME
    val i = mood == TallyMood.IDLE
    val e = mood == TallyMood.EMPTY
    val d = mood == TallyMood.DONE
    val lo = mood == TallyMood.LOADING
    val er = mood == TallyMood.ERROR

    val lx = 50f; val rx = 70f; val ey = 54f; val erx = 4f; val ery = 5f; val my = 67f
    val look = if (e) 2f else if (lo) -1.5f else 0f
    val lookY = if (e) -2f else 0f
    val limb = Stroke(width = c.limbW, cap = StrokeCap.Round)
    val line = Stroke(width = c.lineW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    drawOval(c.shadow, topLeft = Offset(30f, 108f), size = Size(60f, 8f), alpha = 0.1f)

    drawPath(path(if (d) "M28 64 L14 44" else "M28 70 L16 84"), c.limb, style = limb)
    val right = when {
        w -> "M92 66 L106 46"
        e -> "M92 72 L110 66"
        d -> "M92 64 L106 44"
        er -> "M92 70 L106 60"
        else -> "M92 70 L104 84"
    }
    rotate(degrees = if (w) wave else 0f, pivot = Offset(92f, 66f)) {
        drawPath(path(right), c.limb, style = limb)
    }
    drawPath(path("M48 104 L46 114 M72 104 L74 114"), c.limb, style = limb)

    val card = path("M38 26 L78 26 L94 42 L94 96 Q94 106 84 106 L36 106 Q26 106 26 96 L26 38 Q26 26 38 26 Z")
    drawPath(card, c.card)
    drawPath(card, c.line, style = line)
    val fold = path("M78 26 L78 36 Q78 42 84 42 L94 42")
    c.fold?.let { drawPath(fold, it) }
    drawPath(fold, c.line, style = line)
    drawRoundRect(c.clip, topLeft = Offset(44f, 19f), size = Size(24f, 12f), cornerRadius = CornerRadius(4f))

    val box1On = w || i || d || er
    val box2On = d
    for ((y, on) in listOf(78f to box1On, 92f to box2On)) {
        val fill = if (on) c.boxOn else c.boxOff
        if (fill != null) drawRoundRect(fill, topLeft = Offset(36f, y), size = Size(10f, 10f), cornerRadius = CornerRadius(3f))
        drawRoundRect(c.box, topLeft = Offset(36f, y), size = Size(10f, 10f), cornerRadius = CornerRadius(3f), style = Stroke(2.5f))
    }
    val rule = Stroke(width = 3f, cap = StrokeCap.Round)
    drawPath(path("M51 83 L82 83"), c.rule, alpha = c.ruleAlpha, style = rule)
    drawPath(path("M51 97 L74 97"), c.rule, alpha = c.ruleAlpha, style = rule)
    val check = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (box1On) drawPath(path("M38.5 83 L40.5 85.5 L44 80.5"), c.check, style = check)
    if (box2On) drawPath(path("M38.5 97 L40.5 99.5 L44 94.5"), c.check, style = check)

    val feature = Stroke(width = 3.5f, cap = StrokeCap.Round)
    if (d) {
        fun happy(cx: Float) = "M${cx - 6} ${ey + 2} Q$cx ${ey - 7} ${cx + 6} ${ey + 2}"
        drawPath(path(happy(lx) + " " + happy(rx)), c.face, style = feature)
    } else {
        val h = if (i || lo) ery * 0.92f else ery
        for (x in listOf(lx + look, rx + look)) {
            drawOval(c.face, topLeft = Offset(x - erx, ey + lookY - h), size = Size(erx * 2, h * 2))
        }
    }

    if (w || d) {
        val mw = if (w) 9f else 11f
        val md = if (w) 14f else 18f
        val mouth = path("M${60 - mw} ${my - 2} Q60 ${my + md} ${60 + mw} ${my - 2} Z")
        drawPath(mouth, c.face)
        drawPath(mouth, c.face, style = Stroke(width = 2f, join = StrokeJoin.Round))
    } else {
        val (sw, sd) = when {
            lo -> 5f to 3f
            er -> 6f to 5f
            i -> 7f to 6f
            else -> 8f to 8f
        }
        drawPath(path("M${60 - sw} $my Q60 ${my + sd} ${60 + sw} $my"), c.face, style = feature)
    }

    if (e) drawPath(path("M114 46 L114 58 M108 52 L120 52"), c.tertiary, style = Stroke(width = 4f, cap = StrokeCap.Round))
    if (d) {
        rotate(-30f, pivot = Offset(20f, 22f)) {
            drawRoundRect(c.tertiary, topLeft = Offset(16f, 20f), size = Size(8f, 4f), cornerRadius = CornerRadius(2f))
        }
        rotate(35f, pivot = Offset(100f, 32f)) {
            drawRoundRect(c.tertiary, topLeft = Offset(96f, 30f), size = Size(8f, 4f), cornerRadius = CornerRadius(2f))
        }
        drawCircle(c.secondary, radius = 3.5f, center = Offset(100f, 16f))
        drawCircle(c.secondary, radius = 3f, center = Offset(30f, 8f))
    }
}
