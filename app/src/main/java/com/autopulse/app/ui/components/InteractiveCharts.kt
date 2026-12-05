package com.autopulse.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autopulse.app.R
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.theme.PulseTheme
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

data class BarSegment(val value: Double, val color: Color, val label: String = "")

data class ChartSeries(
    val name: String,
    val points: List<Pair<Long, Double>>,
    val color: Color,
    val strokeWidth: Dp = 2.5.dp,
    val showDots: Boolean = true,
    val fillArea: Boolean = false,
)

@Composable
fun ChartLegend(items: List<Pair<String, Color>>) {
    val c = PulseTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (label, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).background(color, CircleShape))
                Spacer(Modifier.width(5.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
        }
    }
}

/**
 * Touch-interactive stacked monthly bar chart.
 * Tapping any bar selects it and reveals a detailed breakdown strip above the chart.
 */
@Composable
fun InteractiveMonthBarChart(
    months: List<YearMonth>,
    segments: List<List<BarSegment>>,
    valueLabels: List<String?>,
    tooltipFormatter: (Int) -> String,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 200.dp,
) {
    val c = PulseTheme.colors
    if (months.isEmpty()) {
        Text(stringResource(R.string.no_data), color = c.textSecondary, modifier = modifier.padding(vertical = 16.dp))
        return
    }

    var selectedIndex by remember(months.size) { mutableStateOf<Int?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }

    val barWidth = 28.dp
    val gap = 14.dp
    val maxValue = segments.maxOfOrNull { stack -> stack.sumOf { it.value } }?.takeIf { it > 0 } ?: 1.0
    val labelStyle = TextStyle(color = c.textSecondary, fontSize = 10.sp)
    val selectedLabelStyle = TextStyle(color = c.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    val valueStyle = TextStyle(color = c.textPrimary, fontSize = 10.sp)
    val totalWidth = (barWidth + gap) * months.size + gap

    Column(modifier = modifier.fillMaxWidth()) {
        selectedIndex?.takeIf { it in months.indices }?.let { idx ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.cardHigh, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = tooltipFormatter(idx),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        Box(modifier = Modifier.fillMaxWidth().horizontalScroll(scroll)) {
            Canvas(
                modifier = Modifier
                    .width(totalWidth)
                    .height(chartHeight)
                    .pointerInput(months.size) {
                        detectTapGestures { offset ->
                            val stepPx = (barWidth + gap).toPx()
                            val gapPx = gap.toPx()
                            val idx = ((offset.x - gapPx / 2f) / stepPx).toInt().coerceIn(0, months.lastIndex)
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                    },
            ) {
                val top = 20.dp.toPx()
                val bottom = size.height - 20.dp.toPx()
                val chartH = bottom - top
                val bw = barWidth.toPx()
                val step = (barWidth + gap).toPx()

                drawLine(
                    color = c.border,
                    start = Offset(0f, bottom),
                    end = Offset(size.width, bottom),
                    strokeWidth = 1.dp.toPx(),
                )

                months.forEachIndexed { i, month ->
                    val x = gap.toPx() + i * step
                    val isSelected = selectedIndex == i

                    if (isSelected) {
                        drawRoundRect(
                            color = c.accent.copy(alpha = 0.12f),
                            topLeft = Offset(x - 4.dp.toPx(), top - 4.dp.toPx()),
                            size = Size(bw + 8.dp.toPx(), chartH + 4.dp.toPx()),
                            cornerRadius = CornerRadius(8.dp.toPx()),
                        )
                    }

                    var y = bottom
                    segments.getOrNull(i).orEmpty().forEach { seg ->
                        val h = (seg.value / maxValue * chartH).toFloat()
                        if (h > 0f) {
                            drawRoundRect(
                                color = if (selectedIndex != null && !isSelected) seg.color.copy(alpha = 0.45f) else seg.color,
                                topLeft = Offset(x, y - h),
                                size = Size(bw, h),
                                cornerRadius = CornerRadius(5.dp.toPx()),
                            )
                            y -= h
                        }
                    }

                    valueLabels.getOrNull(i)?.let { text ->
                        val layout = textMeasurer.measure(text, valueStyle)
                        drawText(
                            layout,
                            topLeft = Offset(
                                (x + bw / 2 - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width),
                                (y - layout.size.height - 3.dp.toPx()).coerceAtLeast(0f),
                            ),
                        )
                    }

                    val label = if (month.monthValue == 1 || i == 0) {
                        "${Fmt.monthShort(month)} ${(month.year % 100).toString().padStart(2, '0')}"
                    } else {
                        Fmt.monthShort(month)
                    }
                    val layout = textMeasurer.measure(label, if (isSelected) selectedLabelStyle else labelStyle)
                    drawText(
                        layout,
                        topLeft = Offset(x + bw / 2 - layout.size.width / 2f, bottom + 4.dp.toPx()),
                    )
                }
            }
        }
    }
}

/**
 * Touch-interactive time-series line chart with tap/drag crosshair readout.
 */
@Composable
fun InteractiveTimeSeriesChart(
    series: List<ChartSeries>,
    valueFormatter: (Double) -> String,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 200.dp,
) {
    val c = PulseTheme.colors
    val allPoints = remember(series) { series.flatMap { it.points } }
    if (allPoints.size < 2) {
        Text(stringResource(R.string.no_data), color = c.textSecondary, modifier = modifier.padding(vertical = 16.dp))
        return
    }

    var selectedTimestamp by remember(series) { mutableStateOf<Long?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = c.textSecondary, fontSize = 10.sp)

    val firstT = remember(allPoints) { allPoints.minOf { it.first } }
    val lastT = remember(allPoints) { allPoints.maxOf { it.first } }
    val minT = firstT.toDouble()
    val maxT = lastT.toDouble().let { if (it > minT) it else minT + 1.0 }

    val (minV, maxV) = remember(allPoints) {
        val lo = allPoints.minOf { it.second }
        val hi = allPoints.maxOf { it.second }
        val pad = ((hi - lo) * 0.12).coerceAtLeast(0.5)
        (lo - pad) to (hi + pad)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        selectedTimestamp?.let { selT ->
            val readout = buildString {
                append(Fmt.date(selT))
                series.forEach { s ->
                    val nearest = s.points.minByOrNull { abs(it.first - selT) }
                    if (nearest != null) {
                        append(" · ")
                        append(s.name)
                        append(": ")
                        append(valueFormatter(nearest.second))
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.cardHigh, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = readout,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .pointerInput(allPoints) {
                    val leftPx = 38.dp.toPx()
                    val rightPx = size.width - 10.dp.toPx()
                    fun pickAt(x: Float) {
                        val frac = ((x - leftPx) / (rightPx - leftPx)).coerceIn(0f, 1f)
                        val targetT = (minT + frac * (maxT - minT)).toLong()
                        val nearest = allPoints.minByOrNull { abs(it.first - targetT) }?.first
                        selectedTimestamp = nearest
                    }
                    detectTapGestures { offset -> pickAt(offset.x) }
                }
                .pointerInput(allPoints) {
                    val leftPx = 38.dp.toPx()
                    val rightPx = size.width - 10.dp.toPx()
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = ((change.position.x - leftPx) / (rightPx - leftPx)).coerceIn(0f, 1f)
                        val targetT = (minT + frac * (maxT - minT)).toLong()
                        selectedTimestamp = allPoints.minByOrNull { abs(it.first - targetT) }?.first
                    }
                },
        ) {
            val left = 38.dp.toPx()
            val right = size.width - 10.dp.toPx()
            val top = 10.dp.toPx()
            val bottom = size.height - 22.dp.toPx()

            fun xOf(t: Long): Float = (left + (t - minT) / (maxT - minT) * (right - left)).toFloat()
            fun yOf(v: Double): Float = (bottom - (v - minV) / (maxV - minV) * (bottom - top)).toFloat()

            // Horizontal dashed grid
            for (k in 0..3) {
                val v = minV + (maxV - minV) * k / 3.0
                val y = yOf(v)
                drawLine(
                    color = c.border,
                    start = Offset(left, y),
                    end = Offset(right, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )
                val txt = if (maxV - minV < 10.0) Fmt.number1(v) else v.roundToInt().toString()
                val layout = textMeasurer.measure(txt, labelStyle)
                drawText(layout, topLeft = Offset((left - layout.size.width - 6.dp.toPx()).coerceAtLeast(0f), y - layout.size.height / 2f))
            }

            series.forEach { s ->
                val offsets = s.points.map { Offset(xOf(it.first), yOf(it.second)) }
                if (offsets.size >= 2) {
                    if (s.fillArea) {
                        val area = Path().apply {
                            moveTo(offsets.first().x, bottom)
                            offsets.forEach { lineTo(it.x, it.y) }
                            lineTo(offsets.last().x, bottom)
                            close()
                        }
                        drawPath(
                            path = area,
                            brush = Brush.verticalGradient(
                                colors = listOf(s.color.copy(alpha = 0.25f), Color.Transparent),
                                startY = top,
                                endY = bottom,
                            ),
                        )
                    }
                    val line = Path().apply {
                        moveTo(offsets.first().x, offsets.first().y)
                        offsets.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(line, color = s.color, style = Stroke(width = s.strokeWidth.toPx(), cap = StrokeCap.Round))
                }
                if (s.showDots) {
                    offsets.forEach { pt ->
                        drawCircle(color = s.color, radius = 3.2.dp.toPx(), center = pt)
                    }
                }
            }

            // Crosshair for selected timestamp
            selectedTimestamp?.let { selT ->
                val cx = xOf(selT)
                drawLine(
                    color = c.accent.copy(alpha = 0.7f),
                    start = Offset(cx, top),
                    end = Offset(cx, bottom),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
                )
                series.forEach { s ->
                    s.points.minByOrNull { abs(it.first - selT) }?.let { pt ->
                        val pos = Offset(xOf(pt.first), yOf(pt.second))
                        drawCircle(color = c.card, radius = 6.dp.toPx(), center = pos)
                        drawCircle(color = s.color, radius = 4.dp.toPx(), center = pos)
                    }
                }
            }

            val firstLayout = textMeasurer.measure(Fmt.date(firstT), labelStyle)
            drawText(firstLayout, topLeft = Offset(left, bottom + 5.dp.toPx()))
            val lastLayout = textMeasurer.measure(Fmt.date(lastT), labelStyle)
            drawText(lastLayout, topLeft = Offset(right - lastLayout.size.width, bottom + 5.dp.toPx()))
        }
    }
}
