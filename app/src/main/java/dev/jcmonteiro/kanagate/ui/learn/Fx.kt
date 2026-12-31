package dev.jcmonteiro.kanagate.ui.learn

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** "Pulo" curto de escala quando [trigger] muda. Com [enabled] falso fica parado. O sistema pode reduzir as animações. */
fun Modifier.pop(trigger: Any?, enabled: Boolean = true): Modifier = composed {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(trigger, enabled) {
        if (!enabled) {
            scale.snapTo(1f)
        } else {
            scale.snapTo(0.9f)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

/** Tremor lateral curto quando [trigger] muda: "não foi dessa vez", sem susto. */
fun Modifier.shake(trigger: Any?, enabled: Boolean = true): Modifier = composed {
    val x = remember { Animatable(0f) }
    val density = LocalDensity.current.density
    LaunchedEffect(trigger, enabled) {
        if (enabled) listOf(-12f, 10f, -7f, 4f, 0f).forEach { x.animateTo(it, tween(55)) } else x.snapTo(0f)
    }
    graphicsLayer { translationX = x.value * density }
}

/** Pontos que se abrem do centro e somem: comemoração curta, sem confete por todo lado. */
@Composable
fun Burst(trigger: Any?, colors: List<Color>, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val reach = min(size.width, size.height) / 2f * (0.35f + 0.65f * p)
        val dot = 5.dp.toPx() * (1f - 0.5f * p)
        val n = 18
        repeat(n) { i ->
            val angle = Math.toRadians(i * 360.0 / n + (i % 2) * 9.0)
            val r = reach * (if (i % 3 == 0) 1f else 0.78f)
            drawCircle(
                color = colors[i % colors.size].copy(alpha = 1f - p),
                radius = dot * (if (i % 2 == 0) 1f else 0.7f),
                center = Offset(center.x + (cos(angle) * r).toFloat(), center.y + (sin(angle) * r).toFloat()),
            )
        }
    }
}

/** Vibração curta do sistema: confirmar, rejeitar e comemorar. */
class Haptics(private val view: View) {
    fun right() = view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY,
    )

    fun wrong() = view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS,
    )

    fun celebrate() = view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
