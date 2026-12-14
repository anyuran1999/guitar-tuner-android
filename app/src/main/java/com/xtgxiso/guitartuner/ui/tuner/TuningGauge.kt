package com.xtgxiso.guitartuner.ui.tuner

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.xtgxiso.guitartuner.ui.theme.OffRed
import com.xtgxiso.guitartuner.ui.theme.TuneGreen
import com.xtgxiso.guitartuner.ui.theme.TuneGreenBright
import kotlin.math.cos
import kotlin.math.sin

/**
 * 经典指针式调音表盘（纯 Canvas 自绘，无图片资源，包体更小）。
 * - 音偏低：指针左偏、红色
 * - 音偏高：指针右偏、红色
 * - ±5 音分：中央绿色区亮起、指针居中偏绿
 *
 * 角度映射：0 音分 = 270°（正上），-50 音分 = 225°（左上），+50 音分 = 315°（右上）。
 */
@Composable
fun TuningGauge(
    cents: Float?,
    isInTune: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val needleColor = when {
        cents == null -> scheme.onSurfaceVariant
        isInTune -> TuneGreen
        else -> OffRed
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.88f
        val radius = minOf(size.width * 0.46f, size.height * 0.80f)
        val strokeWidth = (radius * 0.11f).coerceIn(10f, 28f)
        val arcTopLeft = Offset(cx - radius, cy - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        // 1. 表盘底轨（上半圆）
        drawArc(
            color = scheme.surfaceVariant,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // 2. ±5 音分绿色准确区（略加宽到 ±7° 便于看清）
        drawArc(
            color = if (cents != null && isInTune) {
                TuneGreenBright
            } else {
                TuneGreenBright.copy(alpha = 0.35f)
            },
            startAngle = 263f,
            sweepAngle = 14f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )

        // 3. 刻度：每 10 音分一格，0 与两端加粗
        for (c in -50..50 step 10) {
            val angleDeg = 270f + (c / 50f) * 45f
            val rad = Math.toRadians(angleDeg.toDouble())
            val inner = radius - strokeWidth * 0.90f
            val outer = radius - strokeWidth * 0.15f
            val major = c == 0 || c == -50 || c == 50
            drawLine(
                color = if (c == 0) TuneGreen else scheme.outline,
                start = Offset(cx + inner * cos(rad).toFloat(), cy + inner * sin(rad).toFloat()),
                end = Offset(cx + outer * cos(rad).toFloat(), cy + outer * sin(rad).toFloat()),
                strokeWidth = if (major) 4f else 2f,
                cap = StrokeCap.Round
            )
        }

        // 4. 指针：无读数时归中显示灰色
        val angleDeg = if (cents != null) {
            270f + (cents.coerceIn(-50f, 50f) / 50f) * 45f
        } else {
            270f
        }
        val rad = Math.toRadians(angleDeg.toDouble())
        val tipRadius = radius - strokeWidth * 1.35f
        drawLine(
            color = needleColor,
            start = Offset(cx, cy),
            end = Offset(cx + tipRadius * cos(rad).toFloat(), cy + tipRadius * sin(rad).toFloat()),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )

        // 5. 中心轴
        drawCircle(color = needleColor, radius = 13f, center = Offset(cx, cy))
        drawCircle(color = scheme.surface, radius = 5f, center = Offset(cx, cy))
    }
}
