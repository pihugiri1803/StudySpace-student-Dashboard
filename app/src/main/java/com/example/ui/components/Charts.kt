package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.StudySubject
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Violet600
import com.example.ui.viewmodel.DailyProductivityPoint
import kotlin.math.max

@Composable
fun WeeklyProductivityBarChart(
    points: List<DailyProductivityPoint>,
    showHours: Boolean = true,
    modifier: Modifier = Modifier
) {
    val barPrimary = MaterialTheme.colorScheme.primary
    val barSecondary = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxTasks = max(1, points.maxOfOrNull { it.completedTasks } ?: 1)
    val maxHours = max(1f, points.maxOfOrNull { it.studyHours } ?: 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = barPrimary, label = "Tasks done")
            if (showHours) {
                ChartLegendDot(color = barSecondary, label = "Study hrs")
            }
        }
        Spacer(Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
        ) {
            val w = size.width
            val h = size.height
            val slotW = if (points.isEmpty()) w else w / points.size.toFloat()

            // Subtle horizontal guide lines
            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            points.forEachIndexed { idx, pt ->
                val centerX = slotW * idx + slotW / 2f
                val barW = if (showHours) (slotW * 0.24f).coerceAtMost(16.dp.toPx()) else (slotW * 0.38f).coerceAtMost(24.dp.toPx())
                val gap = 4.dp.toPx()

                // Tasks bar
                val taskRatio = (pt.completedTasks.toFloat() / maxTasks.toFloat()).coerceIn(0f, 1f)
                val taskLeft = if (showHours) centerX - barW - gap / 2f else centerX - barW / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(taskLeft, 0f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (taskRatio > 0f) {
                    val barH = (h * taskRatio).coerceAtLeast(8.dp.toPx())
                    drawRoundRect(
                        color = if (pt.isToday) Indigo500 else barPrimary.copy(alpha = 0.78f),
                        topLeft = Offset(taskLeft, h - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }

                // Study hours bar
                if (showHours) {
                    val hrsRatio = (pt.studyHours / maxHours).coerceIn(0f, 1f)
                    val hrsLeft = centerX + gap / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(hrsLeft, 0f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    if (hrsRatio > 0f) {
                        val barH = (h * hrsRatio).coerceAtLeast(8.dp.toPx())
                        drawRoundRect(
                            color = if (pt.isToday) Violet600 else barSecondary.copy(alpha = 0.72f),
                            topLeft = Offset(hrsLeft, h - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = "${pt.completedTasks}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

@Composable
fun TaskCompletionDonutChart(
    completedCount: Int,
    pendingCount: Int,
    modifier: Modifier = Modifier
) {
    val total = completedCount + pendingCount
    val completedFraction = if (total == 0) 0f else completedCount.toFloat() / total.toFloat()
    val pendingColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val primaryColor = Emerald500

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier.size(128.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(128.dp)) {
                val stroke = 16.dp.toPx()
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(stroke / 2f, stroke / 2f)

                drawArc(
                    color = pendingColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                if (completedFraction > 0f) {
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * completedFraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${(completedFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChartLegendDot(color = Emerald500, label = "Completed")
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$completedCount",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChartLegendDot(color = MaterialTheme.colorScheme.outline, label = "Pending")
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$pendingCount",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = if (total == 0) "Add tasks to track progress" else "$total total academic tasks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StudyHoursTrendChart(
    points: List<DailyProductivityPoint>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxHours = max(1f, points.maxOfOrNull { it.studyHours } ?: 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val w = size.width
            val h = size.height
            val padTop = 12.dp.toPx()
            val chartH = h - padTop

            for (i in 0..2) {
                val y = padTop + chartH * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.size >= 2) {
                val stepX = w / (points.size - 1).toFloat()
                val coords = points.mapIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = padTop + chartH * (1f - (pt.studyHours / maxHours).coerceIn(0f, 1f))
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val cx = (prev.x + curr.x) / 2f
                        cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                    }
                }

                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent))
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                coords.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = Color.White,
                        radius = if (points[idx].isToday) 6.dp.toPx() else 4.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = if (points[idx].isToday) 4.dp.toPx() else 2.5.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = DateUtils.formatHours(pt.studyHours.toDouble()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

@Composable
fun SubjectProgressList(
    subjects: List<StudySubject>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        subjects.forEach { subject ->
            val color = subjectAccentColor(subject.colorKey)
            val pct = (subject.progressFraction() * 100).toInt()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = subject.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${DateUtils.formatHours(subject.completedHours)} / ${DateUtils.formatHours(subject.targetHoursWeekly)} ($pct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { subject.progressFraction() },
                    color = color,
                    trackColor = color.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
