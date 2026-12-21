package com.financaspessoais.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.financaspessoais.app.domain.CategorySlice
import com.financaspessoais.app.domain.MonthTotals
import com.financaspessoais.app.ui.theme.FinanceTheme
import java.time.format.TextStyle

/** Rosca com um pequeno espaço entre as fatias. */
@Composable
fun DonutChart(
    slices: List<CategorySlice>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 16.dp,
    description: String = "Gráfico de rosca das despesas por categoria",
) {
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier.semantics { contentDescription = description }) {
        val stroke = strokeWidth.toPx()
        val diameter = size.minDimension - stroke
        val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
        val arcSize = Size(diameter, diameter)
        if (slices.isEmpty()) {
            drawArc(empty, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            return@Canvas
        }
        val gap = if (slices.size > 1) 1.5f else 0f
        var start = -90f
        for (slice in slices) {
            val sweep = slice.fraction * 360f
            drawArc(
                color = Color(slice.color),
                startAngle = start + gap / 2,
                sweepAngle = (sweep - gap).coerceAtLeast(0.5f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke),
            )
            start += sweep
        }
    }
}

/** Barras lado a lado de receitas e despesas por mês, com o nome do mês embaixo. */
@Composable
fun MonthlyBarChart(
    months: List<MonthTotals>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 150.dp,
) {
    val colors = FinanceTheme.colors
    val axis = MaterialTheme.colorScheme.outlineVariant
    val max = months.maxOfOrNull { maxOf(it.incomeCents, it.expenseCents) }?.coerceAtLeast(1) ?: 1
    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .semantics { contentDescription = "Barras de receitas e despesas por mês" }
        ) {
            val slot = size.width / months.size.coerceAtLeast(1)
            val barWidth = (slot * 0.28f).coerceAtMost(14.dp.toPx())
            val inner = 3.dp.toPx()
            val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            months.forEachIndexed { index, m ->
                val center = slot * index + slot / 2
                val incomeH = size.height * m.incomeCents / max
                val expenseH = size.height * m.expenseCents / max
                drawRoundRect(
                    colors.incomeBar,
                    Offset(center - inner / 2 - barWidth, size.height - incomeH),
                    Size(barWidth, incomeH),
                    radius,
                )
                drawRoundRect(
                    colors.expenseBar,
                    Offset(center + inner / 2, size.height - expenseH),
                    Size(barWidth, expenseH),
                    radius,
                )
            }
            drawLine(axis, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            months.forEach {
                Text(
                    shortMonthName(it.month),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun LineChart(
    values: List<Long>,
    color: Color,
    modifier: Modifier = Modifier,
    description: String = "Linha do saldo acumulado",
) {
    val axis = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.semantics { contentDescription = description }) {
        if (values.isEmpty()) return@Canvas
        val min = minOf(0L, values.min())
        val max = maxOf(1L, values.max())
        val pad = 6.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2
        fun point(i: Int): Offset {
            val x = pad + if (values.size == 1) w / 2 else w * i / (values.size - 1)
            val y = pad + h - h * (values[i] - min).toFloat() / (max - min)
            return Offset(x, y)
        }
        val zeroY = pad + h - h * (0 - min).toFloat() / (max - min)
        drawLine(axis, Offset(0f, zeroY), Offset(size.width, zeroY), 1.dp.toPx())
        val path = Path().apply {
            values.indices.forEach { i ->
                val p = point(i)
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
        }
        drawPath(path, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(color, 4.dp.toPx(), point(values.lastIndex))
    }
}
