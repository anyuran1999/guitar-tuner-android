package com.xtgxiso.guitartuner.ui.tuner

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.xtgxiso.guitartuner.ui.theme.TunerViewPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * 参考图两侧的吉他琴头装饰：纯 Canvas 自绘，无图片资源。
 * @param mirror 是否镜像（右琴头），使两组弦钮朝外
 */
@Composable
fun GuitarHeadstock(
    palette: TunerViewPalette,
    mirror: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val flip = if (mirror) -1f else 1f
        fun mx(x: Float) = if (mirror) w - x else x

        // 琴头主体：上宽下窄的圆角轮廓
        val body = Path().apply {
            moveTo(mx(w * 0.18f), h * 0.42f)
            quadraticBezierTo(mx(w * 0.10f), h * 0.16f, mx(w * 0.30f), h * 0.06f)
            quadraticBezierTo(mx(w * 0.72f), h * 0.02f, mx(w * 0.84f), h * 0.22f)
            quadraticBezierTo(mx(w * 0.90f), h * 0.36f, mx(w * 0.78f), h * 0.48f)
            lineTo(mx(w * 0.78f), h * 1.0f)
            lineTo(mx(w * 0.22f), h * 1.0f)
            close()
        }
        drawPath(path = body, color = palette.headstock.copy(alpha = 0.85f))
        drawPath(path = body, color = palette.headstockEdge.copy(alpha = 0.9f), style = Stroke(width = 3f))

        // 琴颈中央木纹分隔
        drawLine(
            color = palette.headstockEdge.copy(alpha = 0.5f),
            start = Offset(mx(w * 0.5f), h * 0.5f),
            end = Offset(mx(w * 0.5f), h),
            strokeWidth = 2f
        )
        for (i in 1..5) {
            val y = h * (0.58f + i * 0.075f)
            drawLine(
                color = palette.headstockEdge.copy(alpha = 0.35f),
                start = Offset(mx(w * 0.24f), y),
                end = Offset(mx(w * 0.76f), y),
                strokeWidth = 1.5f
            )
        }

        // 六根弦：从弦钮延伸到琴颈
        val stringX = listOf(0.30f, 0.40f, 0.50f, 0.60f, 0.70f, 0.78f)
        stringX.forEach { fx ->
            drawLine(
                color = palette.inkSoft.copy(alpha = 0.55f),
                start = Offset(mx(w * fx), h * 0.30f),
                end = Offset(mx(w * fx), h),
                strokeWidth = 1.6f
            )
        }

        // 六个弦钮：左右各三
        val pegY = listOf(0.18f, 0.29f, 0.40f)
        pegY.forEach { fy ->
            listOf(0.16f, 0.88f).forEach { fx ->
                val cx = mx(w * fx)
                val cy = h * fy
                drawLine(
                    color = palette.headstockEdge,
                    start = Offset(cx, cy),
                    end = Offset(cx + (if (flip > 0) -w * 0.09f else w * 0.09f), cy),
                    strokeWidth = 5f
                )
                drawCircle(color = palette.blueDeep.copy(alpha = 0.9f), radius = 9f, center = Offset(cx, cy))
                drawCircle(color = palette.cardBg, radius = 4f, center = Offset(cx, cy))
            }
        }
    }
}
