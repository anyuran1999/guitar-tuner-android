package com.xtgxiso.guitartuner.ui.tuner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xtgxiso.guitartuner.ui.theme.TunerViewPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * 参考图风格的大号拱形调音表盘。
 * - 淡蓝粗弧为底轨，中央绿色区亮起表示准确
 * - 指针随音分左右摆动：偏低左偏红、偏高右偏红、±5 音分居中变绿
 * - 中央大字显示音名、弦号与音分状态，视觉上远距离也能看清
 *
 * 角度映射（Compose Canvas：270° 为正上）：
 * -50 音分 = 195°（左上），0 = 270°（正上），+50 = 345°（右上）。
 */
@Composable
fun TuningGauge(
    cents: Float?,
    isInTune: Boolean,
    isStable: Boolean,
    isHolding: Boolean,
    noteName: String,
    stringNumber: Int?,
    stringNote: String,
    frequency: Float?,
    pitchText: String,
    statusText: String,
    palette: TunerViewPalette,
    modifier: Modifier = Modifier
) {
    val needleColor = when {
        cents == null -> palette.inkSoft
        isInTune -> palette.green
        else -> palette.red
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.78f
            val radius = minOf(size.width * 0.43f, size.height * 0.66f)
            val strokeWidth = (radius * 0.12f).coerceIn(14f, 30f)
            val arcTopLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // 1) 底轨：195° 起、跨 150° 的拱形弧
            drawArc(
                color = palette.gaugeTrack,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // 2) 内侧细弧，增加层次
            drawArc(
                color = palette.blue.copy(alpha = 0.35f),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - radius * 0.93f, cy - radius * 0.93f),
                size = Size(radius * 1.86f, radius * 1.86f),
                style = Stroke(width = 2f, cap = StrokeCap.Round)
            )

            // 3) 中央 ±5 音分绿色准确区（角度 263°~277°）
            drawArc(
                color = if (cents != null && isInTune) palette.green else palette.green.copy(alpha = 0.45f),
                startAngle = 263f,
                sweepAngle = 14f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )

            // 4) 刻度：每 10 音分一根，0 与两端加粗加长
            for (c in -50..50 step 10) {
                val angleDeg = 270f + (c / 50f) * 75f
                val rad = Math.toRadians(angleDeg.toDouble())
                val inner = radius - strokeWidth * 1.05f
                val outer = radius - strokeWidth * 0.55f
                val major = c == 0 || c == -50 || c == 50
                drawLine(
                    color = if (c == 0) palette.green else palette.gaugeTick,
                    start = Offset(cx + inner * cos(rad).toFloat(), cy + inner * sin(rad).toFloat()),
                    end = Offset(cx + outer * cos(rad).toFloat(), cy + outer * sin(rad).toFloat()),
                    strokeWidth = if (major) 5f else 3f,
                    cap = StrokeCap.Round
                )
            }

            // 5) 指针：只在弧内侧画一小段标记（参考图风格），不穿过中央文字
            val angleDeg = if (cents != null) {
                270f + (cents.coerceIn(-50f, 50f) / 50f) * 75f
            } else {
                270f
            }
            val rad = Math.toRadians(angleDeg.toDouble())
            val outerR = radius - strokeWidth * 1.25f
            val innerR = outerR - radius * 0.22f
            drawLine(
                color = needleColor,
                start = Offset(cx + innerR * cos(rad).toFloat(), cy + innerR * sin(rad).toFloat()),
                end = Offset(cx + outerR * cos(rad).toFloat(), cy + outerR * sin(rad).toFloat()),
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )

            // 6) 中心装饰圆点（不参与指示，纯视觉平衡）
            drawCircle(color = palette.blueDeep, radius = 15f, center = Offset(cx, cy))
            drawCircle(color = palette.cardBg, radius = 7f, center = Offset(cx, cy))
        }

        // 顶部 IN TUNE / 保持提示
        val badgeText = when {
            cents == null -> "LISTENING"
            isInTune && isStable -> "IN TUNE"
            isInTune -> "CLOSE"
            isHolding -> "HOLD"
            else -> "ADJUST"
        }
        val badgeColor = when {
            cents == null -> palette.inkSoft
            isInTune && isStable -> palette.green
            isInTune -> palette.green.copy(alpha = 0.8f)
            isHolding -> palette.orange
            else -> palette.red
        }
        Text(
            text = badgeText,
            color = badgeColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
        )

        // 中央读数区（位于弧内、指针轴上方）
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-30).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "♫", color = palette.blue, fontSize = 30.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (noteName == "--") "--" else noteName,
                color = if (isInTune) palette.green else palette.ink,
                fontSize = 62.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 66.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (stringNumber == null) "等待弹奏" else "${stringNumber} 弦 · ${stringNote}",
                color = palette.inkSoft,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = pitchText,
                color = palette.inkSoft,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = statusText,
                color = if (isInTune) palette.green else if (cents == null) palette.inkSoft else palette.red,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        // 音分端点标注
        Text(
            text = "-50\n cents",
            color = palette.blueDeep,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 8.dp)
        )
        Text(
            text = "+50\n cents",
            color = palette.blueDeep,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 8.dp)
        )
    }
}
