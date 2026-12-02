package com.felishash.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.felishash.app.ui.theme.FelisColors

/**
 * Custom geometric Lynx emblem inside a rounded squircle, animated softly when cracking is active.
 */
@Composable
fun FelisLynxLogo(
    isActive: Boolean,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "lynxPulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = if (isActive) 0.45f else 0.15f,
        targetValue = if (isActive) 0.95f else 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lynxGlow"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Ambient aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    FelisColors.LynxAmber.copy(alpha = glowAlpha * 0.42f),
                    Color.Transparent
                )
            ),
            radius = w * 0.62f
        )

        // Geometric lynx head outline with pointed ear tufts
        val head = Path().apply {
            moveTo(w * 0.18f, h * 0.42f)
            lineTo(w * 0.22f, h * 0.10f) // Left ear tip
            lineTo(w * 0.39f, h * 0.28f)
            lineTo(w * 0.61f, h * 0.28f)
            lineTo(w * 0.78f, h * 0.10f) // Right ear tip
            lineTo(w * 0.82f, h * 0.42f)
            lineTo(w * 0.88f, h * 0.58f) // Cheek tuft R
            lineTo(w * 0.64f, h * 0.82f)
            lineTo(w * 0.50f, h * 0.90f) // Chin
            lineTo(w * 0.36f, h * 0.82f)
            lineTo(w * 0.12f, h * 0.58f) // Cheek tuft L
            close()
        }

        drawPath(
            path = head,
            brush = Brush.linearGradient(
                colors = listOf(FelisColors.SlateHigh, FelisColors.ObsidianElevated),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        drawPath(
            path = head,
            brush = Brush.linearGradient(
                colors = listOf(FelisColors.LynxGold, FelisColors.OpenClCyan),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            style = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Sharp cybernetic eyes
        val eyeColor = if (isActive) FelisColors.OpenClCyan else FelisColors.LynxAmber
        drawLine(
            color = eyeColor,
            start = Offset(w * 0.31f, h * 0.49f),
            end = Offset(w * 0.43f, h * 0.54f),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = eyeColor,
            start = Offset(w * 0.69f, h * 0.49f),
            end = Offset(w * 0.57f, h * 0.54f),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )

        // Tiny '#' whisker slash on nose bridge
        drawCircle(
            color = FelisColors.LynxGold,
            radius = w * 0.045f,
            center = Offset(w * 0.50f, h * 0.68f)
        )
    }
}

/**
 * Smooth gradient area sparkline for live GPU hashrate samples.
 */
@Composable
fun HashrateSparkline(
    samples: List<Float>,
    accentColor: Color = FelisColors.OpenClCyan,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxWidth().height(54.dp)) {
        val w = size.width
        val h = size.height
        if (samples.size < 2) {
            drawLine(
                color = FelisColors.SlateStroke.copy(alpha = 0.6f),
                start = Offset(0f, h * 0.72f),
                end = Offset(w, h * 0.72f),
                strokeWidth = 2.dp.toPx()
            )
            return@Canvas
        }

        val maxVal = (samples.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val minVal = (samples.minOrNull() ?: 0f).coerceAtLeast(0f)
        val span = (maxVal - minVal).coerceAtLeast(maxVal * 0.15f).coerceAtLeast(1f)
        val topPad = 6.dp.toPx()
        val usableH = h - topPad * 2

        val points = samples.mapIndexed { idx, value ->
            val x = (idx.toFloat() / (samples.size - 1).coerceAtLeast(1)) * w
            val norm = ((value - minVal) / span).coerceIn(0.05f, 1f)
            val y = h - topPad - (norm * usableH)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.34f), Color.Transparent),
                startY = 0f,
                endY = h
            )
        )
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = FelisColors.LynxGold,
            radius = 4.dp.toPx(),
            center = points.last()
        )
    }
}

@Composable
fun ExpressiveWavyBar(
    progress: Float,
    indeterminate: Boolean,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wavyBar")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val sweepFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "indeterminateSweep"
    )
    val waveAmplitudeFactor by animateFloatAsState(
        targetValue = if (isRunning) 1f else 0f,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.72f),
        label = "waveAmp"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.85f),
        label = "progressSpring"
    )

    val activeColor = if (isRunning) FelisColors.OpenClCyan else FelisColors.LynxAmber
    val trackColor = FelisColors.SlateHigh

    Canvas(modifier = modifier.fillMaxWidth().height(12.dp)) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val strokePx = 4.dp.toPx()
        val amp = (h * 0.28f) * waveAmplitudeFactor
        val wavelength = 28.dp.toPx()

        val startFrac = if (indeterminate && isRunning) (sweepFraction - 0.35f).coerceIn(0f, 0.7f) else 0f
        val endFrac = if (indeterminate && isRunning) (startFrac + 0.35f).coerceIn(0f, 1f) else animatedProgress.coerceAtLeast(0.02f)

        val startX = startFrac * w
        val endX = endFrac * w

        // Unfilled track
        drawLine(
            color = trackColor,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )

        // Expressive animated sine-wave active segment
        if (endX > startX + 2f) {
            val wavePath = Path()
            val step = 3.dp.toPx()
            var x = startX
            var first = true
            while (x <= endX) {
                val y = midY + kotlin.math.sin(((x / wavelength) * 2.0 * Math.PI + phase).toDouble()).toFloat() * amp
                if (first) {
                    wavePath.moveTo(x, y)
                    first = false
                } else {
                    wavePath.lineTo(x, y)
                }
                x += step
            }
            val lastY = midY + kotlin.math.sin(((endX / wavelength) * 2.0 * Math.PI + phase).toDouble()).toFloat() * amp
            wavePath.lineTo(endX, lastY)

            drawPath(
                path = wavePath,
                color = activeColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    containerColor: Color = FelisColors.SlateHigh,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = FelisColors.TextPrimary
            )
        }
    }
}
