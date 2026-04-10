package com.infaithlife.android.presentation.bible.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Thin track with [StrokeCap.Round] caps, orange active segment, contrasting inactive segment,
 * and a solid circular thumb. Replaces Material [Slider] where a minimal “sleek” look is required.
 */
@Composable
fun SleekSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    activeTrackColor: Color = MaterialTheme.colorScheme.primary,
    inactiveTrackColor: Color = Color.Black,
    trackHeight: Dp = 3.dp,
    thumbRadius: Dp = 7.dp,
    /** When set (e.g. 0.05f for playback speed), values snap to this grid inside [valueRange]. */
    snapStep: Float? = null,
    touchHeight: Dp = 24.dp
) {
    val rangeSpan = valueRange.endInclusive - valueRange.start
    require(rangeSpan > 0f) { "valueRange must have positive span" }

    fun mapXToValue(xInTouchArea: Float, touchWidth: Float, horizontalPaddingPx: Float): Float {
        val drawW = (touchWidth - 2f * horizontalPaddingPx).coerceAtLeast(1f)
        val fraction = ((xInTouchArea - horizontalPaddingPx) / drawW).coerceIn(0f, 1f)
        val raw = valueRange.start + fraction * rangeSpan
        return snapToStep(raw, valueRange, snapStep)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .then(
                if (enabled) {
                    Modifier.pointerInput(valueRange, enabled, thumbRadius, snapStep) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val w = size.width.toFloat()
                            val padPx = thumbRadius.toPx()
                            onValueChange(mapXToValue(down.position.x, w, padPx))
                            horizontalDrag(down.id) { change ->
                                onValueChange(mapXToValue(change.position.x, w, padPx))
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val padPx = thumbRadius.toPx()
        val trackY = size.height / 2f
        val trackH = trackHeight.toPx()
        val thumbR = thumbRadius.toPx()

        val drawLeft = padPx
        val drawRight = size.width - padPx
        val drawWidth = (drawRight - drawLeft).coerceAtLeast(1f)

        val fraction = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)
        val thumbCenterX = drawLeft + fraction * drawWidth

        drawLine(
            color = inactiveTrackColor,
            start = Offset(thumbCenterX, trackY),
            end = Offset(drawRight, trackY),
            strokeWidth = trackH,
            cap = StrokeCap.Round
        )
        drawLine(
            color = activeTrackColor,
            start = Offset(drawLeft, trackY),
            end = Offset(thumbCenterX, trackY),
            strokeWidth = trackH,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = activeTrackColor,
            radius = thumbR,
            center = Offset(thumbCenterX, trackY)
        )
    }
}

private fun snapToStep(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float?
): Float {
    val clamped = value.coerceIn(range.start, range.endInclusive)
    if (step == null || step <= 0f) return clamped
    val n = ((clamped - range.start) / step).roundToInt()
    return (range.start + n * step).coerceIn(range.start, range.endInclusive)
}
