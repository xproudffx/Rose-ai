package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.LavenderAccent
import com.example.ui.viewmodel.OrbState

@Composable
fun RoseOrb(
    orbState: OrbState,
    audioPower: Float = 0f,
    modifier: Modifier = Modifier,
    size: Dp = 190.dp,
    onClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "OrbAnimation")

    // Continuous rotation for outer gradient ring
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.THINKING -> 2000
                    OrbState.SPEAKING -> 4000
                    OrbState.LISTENING -> 6000
                    OrbState.IDLE -> 10000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "OrbRotation"
    )

    // Breathing scale pulse
    val breathingPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.LISTENING -> 700
                    OrbState.THINKING -> 500
                    OrbState.SPEAKING -> 750
                    OrbState.IDLE -> 2400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "OrbPulse"
    )

    // Glow intensity pulse
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.LISTENING -> 600
                    OrbState.THINKING -> 450
                    OrbState.SPEAKING -> 700
                    OrbState.IDLE -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowAlpha"
    )

    // Soundwave bar bounce animations
    val bar1Height by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val bar2Height by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val bar3Height by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )
    val bar4Height by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar4"
    )
    val bar5Height by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar5"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2, this.size.height / 2)
            val baseRadius = this.size.minDimension / 2.3f
            val dynamicScale = breathingPulse + (audioPower * 0.25f)
            val currentRadius = baseRadius * dynamicScale

            // 1. Ambient Indigo Glow behind Orb
            val haloColor = when (orbState) {
                OrbState.IDLE -> IndigoAccent.copy(alpha = glowAlpha * 0.3f)
                OrbState.LISTENING -> LavenderAccent.copy(alpha = (glowAlpha + audioPower).coerceAtMost(1f) * 0.6f)
                OrbState.THINKING -> IndigoPrimary.copy(alpha = glowAlpha * 0.7f)
                OrbState.SPEAKING -> LavenderAccent.copy(alpha = glowAlpha * 0.6f)
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(haloColor, Color.Transparent),
                    center = center,
                    radius = currentRadius * 1.6f
                ),
                radius = currentRadius * 1.6f,
                center = center
            )

            // 2. Bold Gradient Ring (from #6750A4 via #D0BCFF to #6750A4)
            rotate(rotationAngle, pivot = center) {
                val ringGradient = Brush.sweepGradient(
                    colors = listOf(
                        IndigoPrimary,
                        LavenderAccent,
                        IndigoAccent,
                        IndigoLight,
                        IndigoPrimary
                    ),
                    center = center
                )

                drawCircle(
                    brush = ringGradient,
                    radius = currentRadius,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
            }

            // 3. Inner Dark Disc (#1C1B1F) with subtle radial Lavender sheen
            drawCircle(
                color = DarkBackground,
                radius = currentRadius - 3.dp.toPx(),
                center = center
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LavenderAccent.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = currentRadius * 0.85f
                ),
                radius = currentRadius * 0.85f,
                center = center
            )

            // 4. Centered Harmonic Soundwave Bars
            val barWidth = 4.dp.toPx()
            val barSpacing = 7.dp.toPx()
            val maxBarHeight = 36.dp.toPx()
            val boost = if (orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING) (1f + audioPower * 1.5f) else 0.7f

            val heights = listOf(
                (bar1Height * maxBarHeight * boost).coerceIn(8.dp.toPx(), maxBarHeight * 1.5f),
                (bar2Height * maxBarHeight * boost).coerceIn(12.dp.toPx(), maxBarHeight * 1.5f),
                (bar3Height * maxBarHeight * boost).coerceIn(6.dp.toPx(), maxBarHeight * 1.5f),
                (bar2Height * 1.1f * maxBarHeight * boost).coerceIn(14.dp.toPx(), maxBarHeight * 1.5f),
                (bar4Height * maxBarHeight * boost).coerceIn(10.dp.toPx(), maxBarHeight * 1.5f),
                (bar5Height * maxBarHeight * boost).coerceIn(8.dp.toPx(), maxBarHeight * 1.5f)
            )

            val barColors = listOf(
                IndigoAccent.copy(alpha = 0.5f),
                IndigoLight,
                IndigoAccent.copy(alpha = 0.7f),
                Color.White,
                LavenderAccent,
                IndigoLight.copy(alpha = 0.6f)
            )

            val totalWaveWidth = (heights.size - 1) * barSpacing
            val startX = center.x - (totalWaveWidth / 2)

            heights.forEachIndexed { index, barH ->
                val x = startX + (index * barSpacing)
                drawLine(
                    color = barColors[index % barColors.size],
                    start = Offset(x, center.y + (barH / 2)),
                    end = Offset(x, center.y - (barH / 2)),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
