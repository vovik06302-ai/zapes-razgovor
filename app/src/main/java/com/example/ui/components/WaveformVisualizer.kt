package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LiveRecordGlow
import com.example.ui.theme.LiveRecordRed
import com.example.util.FormatUtils

@Composable
fun LiveWaveformBars(
    amplitudes: List<Float>,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Индикатор уровня звука"
        }
    ) {
        val bars = amplitudes.ifEmpty { List(32) { 0.14f } }
        val count = bars.size
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f

        bars.forEachIndexed { idx, amp ->
            val h = (amp.coerceIn(0.08f, 1f) * size.height * 0.92f).coerceAtLeast(4.dp.toPx())
            val left = idx * (barWidth + gap)
            val color = if (amp > 0.2f) activeColor else inactiveColor
            drawRoundRect(
                color = color,
                topLeft = Offset(left, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun InteractivePlaybackWaveform(
    samples: List<Float>,
    progressFraction: Float,
    playedColor: Color,
    unplayedColor: Color,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .pointerInput(samples) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .semantics {
                contentDescription = "Звуковая дорожка записи"
            }
    ) {
        val bars = samples.ifEmpty { List(40) { 0.25f } }
        val count = bars.size
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f
        val clampedProgress = progressFraction.coerceIn(0f, 1f)

        bars.forEachIndexed { idx, amp ->
            val barProgress = (idx + 0.5f) / count.toFloat()
            val h = (amp.coerceIn(0.1f, 1f) * size.height * 0.88f).coerceAtLeast(5.dp.toPx())
            val left = idx * (barWidth + gap)
            drawRoundRect(
                color = if (barProgress <= clampedProgress) playedColor else unplayedColor,
                topLeft = Offset(left, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun PulsingLiveDot(
    isActive: Boolean,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val glowScale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = modifier.size(size * 2),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(size * glowScale)
                    .clip(CircleShape)
                    .background(LiveRecordGlow.copy(alpha = 0.35f * (2f - glowScale).coerceIn(0.1f, 1f)))
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    if (isActive) LiveRecordRed.copy(alpha = pulse)
                    else Color.White.copy(alpha = 0.55f)
                )
        )
    }
}

@Composable
fun ContactInitialsAvatar(
    name: String,
    phone: String,
    size: Dp = 46.dp,
    accentIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val gradients = listOf(
        listOf(Color(0xFF0E7C7B), Color(0xFF1A9D96)),
        listOf(Color(0xFF2E5A7B), Color(0xFF3F7E9C)),
        listOf(Color(0xFF6B4C7A), Color(0xFF9368A6)),
        listOf(Color(0xFFC2583D), Color(0xFFE07A5B)),
        listOf(Color(0xFF2D6A4F), Color(0xFF47916F))
    )
    val seed = kotlin.math.abs((name + phone).hashCode() + accentIndex)
    val pair = gradients[seed % gradients.size]
    val initials = FormatUtils.initialsFor(name, phone)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(pair)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}
