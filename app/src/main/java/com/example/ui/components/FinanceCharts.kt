package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.Formatters.formatCompactINR
import com.example.engine.Formatters.formatINR
import com.example.engine.Formatters.formatPercent
import com.example.model.MonthlyDashboardRow
import com.example.model.TypeBreakdownItem
import com.example.ui.theme.BgElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

/**
 * Pure Compose Canvas Donut Chart for Period Expense Breakdown by Type.
 * Crash-proof with 0 transactions; supports tap-to-inspect slice selection.
 */
@Composable
fun ExpenseDonutChart(
    items: List<TypeBreakdownItem>,
    totalExpense: Double,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(items) { mutableIntStateOf(-1) }
    val selectedItem = items.getOrNull(selectedIndex)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(210.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(204.dp)
                    .pointerInput(items) {
                        detectTapGestures { tapOffset ->
                            if (items.isEmpty() || totalExpense <= 0.0) return@detectTapGestures
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = tapOffset.x - cx
                            val dy = tapOffset.y - cy
                            val dist = hypot(dx, dy)
                            val radius = minOf(cx, cy)
                            if (dist < radius * 0.48f || dist > radius) {
                                selectedIndex = -1
                                return@detectTapGestures
                            }
                            var angle = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI + 90.0)
                            if (angle < 0.0) angle += 360.0
                            var acc = 0.0
                            var hit = -1
                            items.forEachIndexed { idx, item ->
                                val sweep = item.percentage * 360.0
                                if (angle >= acc && angle <= acc + sweep) {
                                    hit = idx
                                }
                                acc += sweep
                            }
                            selectedIndex = if (selectedIndex == hit) -1 else hit
                        }
                    }
            ) {
                val strokeWidth = 28.dp.toPx()
                val pad = strokeWidth / 2f + 6.dp.toPx()
                val diameter = minOf(size.width, size.height) - pad * 2f
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                // Background ring track
                drawArc(
                    color = SubtleBorder.copy(alpha = 0.45f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                if (items.isNotEmpty() && totalExpense > 0.0) {
                    var startAngle = -90f
                    val gapDegrees = if (items.size > 1) 2.2f else 0f
                    items.forEachIndexed { idx, item ->
                        val rawSweep = (item.percentage * 360.0).toFloat()
                        val sweep = (rawSweep - gapDegrees).coerceAtLeast(1.2f)
                        val color = ChartPalette[idx % ChartPalette.size]
                        val isSelected = selectedIndex == idx
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) strokeWidth + 5.dp.toPx() else strokeWidth,
                                cap = StrokeCap.Butt
                            )
                        )
                        startAngle += rawSweep
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = selectedItem?.typeName ?: "Total Expense",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = formatINR(selectedItem?.amount ?: totalExpense, showDecimals = false),
                    style = MonoAmountLarge.copy(fontSize = 17.sp),
                    color = if (selectedItem != null) {
                        ChartPalette[selectedIndex % ChartPalette.size]
                    } else {
                        TextPrimary
                    },
                    maxLines = 1
                )
                if (selectedItem != null) {
                    Text(
                        text = "${formatPercent(selectedItem.percentage)} • ${selectedItem.count} txn",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                } else if (items.isEmpty()) {
                    Text(
                        text = "No expenses",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

/**
 * Pure Compose Canvas Grouped Monthly Bar Chart (Jan–Dec)
 * comparing Income (Green), Expense (Red), and Savings (+) (Sky Blue).
 */
@Composable
fun YearlyGroupedBarChart(
    rows: List<MonthlyDashboardRow>,
    modifier: Modifier = Modifier
) {
    var selectedMonthIdx by remember(rows) { mutableIntStateOf(-1) }
    val maxVal = remember(rows) {
        val rawMax = rows.maxOfOrNull { max(it.income, max(it.expense, it.savings)) } ?: 0.0
        if (rawMax <= 0.0) 10000.0 else rawMax * 1.12
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        // Legend Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Monthly Cash Flow",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LegendDot(color = IncomeGreen, label = "Inc")
                LegendDot(color = ExpenseRed, label = "Exp")
                LegendDot(color = SavingsBlue, label = "Sav (+)")
            }
        }

        Spacer(Modifier.height(10.dp))

        // Interactive Tooltip if month tapped
        val inspected = rows.getOrNull(selectedMonthIdx)
        if (inspected != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgElevated)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = inspected.monthLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = formatCompactINR(inspected.income),
                        style = MonoAmountSmall,
                        color = IncomeGreen
                    )
                    Text(
                        text = formatCompactINR(inspected.expense),
                        style = MonoAmountSmall,
                        color = ExpenseRed
                    )
                    Text(
                        text = "+${formatCompactINR(inspected.savings)}",
                        style = MonoAmountSmall,
                        color = SavingsBlue
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Chart Area with Y-axis ticks + Canvas bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            // Y-axis ticks
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .height(152.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(formatCompactINR(maxVal), style = MonoAmountSmall.copy(fontSize = 9.sp), color = TextMuted)
                Text(formatCompactINR(maxVal * 0.5), style = MonoAmountSmall.copy(fontSize = 9.sp), color = TextMuted)
                Text("₹0", style = MonoAmountSmall.copy(fontSize = 9.sp), color = TextMuted)
            }

            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .pointerInput(rows) {
                            detectTapGestures { offset ->
                                if (rows.isEmpty()) return@detectTapGestures
                                val groupWidth = size.width / rows.size.toFloat()
                                val tapped = (offset.x / groupWidth).toInt().coerceIn(0, rows.lastIndex)
                                selectedMonthIdx = if (selectedMonthIdx == tapped) -1 else tapped
                            }
                        }
                ) {
                    val h = size.height
                    val w = size.width
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                    // Horizontal reference lines
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = h * frac
                        drawLine(
                            color = SubtleBorder.copy(alpha = if (frac == 1f) 0.9f else 0.45f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (frac == 1f) null else dashEffect
                        )
                    }

                    if (rows.isNotEmpty()) {
                        val groupW = w / rows.size.toFloat()
                        val barGap = 1.5.dp.toPx()
                        val groupPad = (groupW * 0.14f).coerceAtLeast(2.dp.toPx())
                        val barW = ((groupW - groupPad * 2f - barGap * 2f) / 3f).coerceAtLeast(2.dp.toPx())
                        val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())

                        rows.forEachIndexed { idx, row ->
                            val baseX = idx * groupW
                            if (idx == selectedMonthIdx) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.06f),
                                    topLeft = Offset(baseX + 1.dp.toPx(), 0f),
                                    size = Size(groupW - 2.dp.toPx(), h),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }

                            val x0 = baseX + groupPad
                            val values = listOf(
                                row.income to IncomeGreen,
                                row.expense to ExpenseRed,
                                row.savings to SavingsBlue
                            )
                            values.forEachIndexed { bIdx, (value, color) ->
                                val ratio = (value / maxVal).coerceIn(0.0, 1.0).toFloat()
                                val barH = if (value > 0.0) (h * ratio).coerceAtLeast(3.dp.toPx()) else 0f
                                if (barH > 0f) {
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(x0 + bIdx * (barW + barGap), h - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = corner
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Month x-axis labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    rows.forEachIndexed { idx, row ->
                        val isSelected = idx == selectedMonthIdx
                        Text(
                            text = row.monthLabel.take(1),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) TextPrimary else TextMuted,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}
