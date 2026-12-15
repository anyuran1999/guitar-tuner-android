package com.xtgxiso.guitartuner.ui.tuner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * - 指针从弧内侧向中心延伸一小段，不穿过中央音名
 * - 中央只保留音名与简短副标题，避免长句堆叠造成拥挤
 */
@Composable
fun TuningGauge(
    cents: Float?,
    isInTune: Boolean,
    isStable: Boolean,
    isHolding: Boolean,
    noteName: String,
    detailText: String,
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
            val cy = size.height * 0.82f
            val radius = minOf(size.width * 0.42f, size.height * 0.68f)
            val strokeWidth = (radius * 0.14f).coerceIn(16f, 30f)
            val arcTopLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            val innerRadius = radius - strokeWidth * 1.2f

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

            // 2) 内侧白色细弧，增加层次
            drawArc(
                color = palette.cardBg,
                startAngle = 198f,
                sweepAngle = 144f,
                useCenter = false,
                topLeft = Offset(cx - (radius - strokeWidth * 0.72f), cy - (radius - strokeWidth * 0.72f)),
                size = Size((radius - strokeWidth * 0.72f) * 2f, (radius - strokeWidth * 0.72f) * 2f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            // 3) 中央 ±5 音分绿色准确区
            drawArc(
                color = if (cents != null && isInTune) palette.green else palette.green.copy(alpha = 0.55f),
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
                val tickInner = radius - strokeWidth * 1.05f
                val tickOuter = radius - strokeWidth * 0.55f
                val major = c == 0 || c == -50 || c == 50
                drawLine(
                    color = if (c == 0) palette.green else palette.gaugeTick,
                    start = Offset(cx + tickInner * cos(rad).toFloat(), cy + tickInner * sin(rad).toFloat()),
                    end = Offset(cx + tickOuter * cos(rad).toFloat(), cy + tickOuter * sin(rad).toFloat()),
                    strokeWidth = if (major) 5f else 3f,
                    cap = StrokeCap.Round
                )
            }

            // 5) 指针：从弧内侧向中心延伸短段，止于音名上方
            val angleDeg = if (cents != null) {
                270f + (cents.coerceIn(-50f, 50f) / 50f) * 75f
            } else {
                270f
            }
            val rad = Math.toRadians(angleDeg.toDouble())
            val needleLength = 42.dp.toPx()
            val outerPoint = Offset(
                cx + innerRadius * cos(rad).toFloat(),
                cy + innerRadius * sin(rad).toFloat()
            )
            val innerPoint = Offset(
                cx + (innerRadius - needleLength) * cos(rad).toFloat(),
                cy + (innerRadius - needleLength) * sin(rad).toFloat()
            )
            drawLine(
                color = needleColor,
                start = innerPoint,
                end = outerPoint,
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
            drawCircle(color = needleColor, radius = 7.dp.toPx(), center = innerPoint)
            drawCircle(color = palette.cardBg, radius = 2.5.dp.toPx(), center = innerPoint)

            // 6) 右上三道橙色装饰线（参考图细节）
            for (i in 0..2) {
                val rayAngle = Math.toRadians((318f + i * 9f).toDouble())
                val r1 = radius * 1.04f
                val r2 = radius * 1.18f
                drawLine(
                    color = palette.orange,
                    start = Offset(cx + r1 * cos(rayAngle).toFloat(), cy + r1 * sin(rayAngle).toFloat()),
                    end = Offset(cx + r2 * cos(rayAngle).toFloat(), cy + r2 * sin(rayAngle).toFloat()),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 顶部状态胶囊
        val badgeText = when {
            cents == null -> "LISTENING"
            isInTune && isStable -> "IN TUNE"
            isInTune -> "CLOSE"
            isHolding -> "HOLD"
            else -> "ADJUST"
        }
        val badgeBg = when {
            cents == null -> palette.cardBg
            isInTune -> palette.green
            isHolding -> palette.orange
            else -> palette.red
        }
        val badgeFg = when {
            cents == null -> palette.blueDeep
            isInTune -> androidx.compose.ui.graphics.Color.White
            else -> palette.cardBg
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = badgeText,
                color = badgeFg,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        // 中央读数区：音符 + 大字音名 + 简短副标题；有待测音时才显示状态行
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-14).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "♫", color = palette.blueDeep, fontSize = 24.sp)
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = if (noteName == "--") "--" else noteName,
                color = palette.ink,
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 56.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detailText,
                color = palette.blueDeep,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (cents != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = statusText,
                    color = if (isInTune) palette.green else palette.red,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 音分端点标注
        Text(
            text = "-50\n cents",
            color = palette.blueDeep,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 2.dp)
        )
        Text(
            text = "+50\n cents",
            color = palette.blueDeep,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 2.dp)
        )
    }
}
