package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.MoneyMath
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.numericFontFamily
import kotlin.math.max

data class PairedBarDatum(
  val label: String,
  val primaryValue: Long,
  val secondaryValue: Long,
)

data class SingleSeriesDatum(
  val label: String,
  val value: Long,
)

@Composable
fun PairedBarChartCard(
  title: String,
  primaryLabel: String,
  secondaryLabel: String,
  primaryColor: Color,
  secondaryColor: Color,
  data: List<PairedBarDatum>,
  peakLabelText: String,
  language: AppLanguage,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
  val maxVal = data.maxOfOrNull { max(it.primaryValue, it.secondaryValue) } ?: 0L

  Card(
    modifier = modifier.fillMaxWidth().testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (maxVal > 0L) {
          Text(
            text = peakLabelText,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = numericFontFamily(language),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        ChartLegendDot(label = primaryLabel, color = primaryColor)
        ChartLegendDot(label = secondaryLabel, color = secondaryColor)
      }

      if (maxVal <= 0L) {
        Box(
          modifier = Modifier.fillMaxWidth().height(112.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = strings.noDataTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Canvas(modifier = Modifier.fillMaxWidth().height(148.dp)) {
          val w = size.width
          val h = size.height
          val topPad = 8.dp.toPx()
          val bottomPad = 4.dp.toPx()
          val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

          // Horizontal reference grid lines
          for (i in 0..3) {
            val y = topPad + chartH * (i / 3f)
            drawLine(
              color = gridColor,
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = 1.dp.toPx(),
            )
          }

          val groupCount = data.size.coerceAtLeast(1)
          val slotW = w / groupCount
          val gap = (slotW * 0.12f).coerceIn(1.dp.toPx(), 6.dp.toPx())
          val barW = ((slotW - gap * 3f) / 2f).coerceAtLeast(2.dp.toPx())
          val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

          data.forEachIndexed { idx, item ->
            val groupStart = idx * slotW + gap
            val pFrac = (item.primaryValue.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val sFrac = (item.secondaryValue.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)

            val pH = chartH * pFrac
            if (pH > 0.5f) {
              drawRoundRect(
                color = primaryColor,
                topLeft = Offset(groupStart, topPad + chartH - pH),
                size = Size(barW, pH),
                cornerRadius = radius,
              )
            }
            val sH = chartH * sFrac
            if (sH > 0.5f) {
              drawRoundRect(
                color = secondaryColor,
                topLeft = Offset(groupStart + barW + gap * 0.6f, topPad + chartH - sH),
                size = Size(barW, sH),
                cornerRadius = radius,
              )
            }
          }
        }

        ChartAxisLabels(labels = data.map { it.label })
      }
    }
  }
}

@Composable
fun SingleBarChartCard(
  title: String,
  barColor: Color,
  data: List<SingleSeriesDatum>,
  peakLabelText: String,
  language: AppLanguage,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
  val maxVal = data.maxOfOrNull { it.value } ?: 0L

  Card(
    modifier = modifier.fillMaxWidth().testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (maxVal > 0L) {
          Text(
            text = peakLabelText,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = numericFontFamily(language),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (maxVal <= 0L) {
        Box(
          modifier = Modifier.fillMaxWidth().height(104.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = strings.noDataTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Canvas(modifier = Modifier.fillMaxWidth().height(138.dp)) {
          val w = size.width
          val h = size.height
          val topPad = 8.dp.toPx()
          val bottomPad = 4.dp.toPx()
          val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

          for (i in 0..3) {
            val y = topPad + chartH * (i / 3f)
            drawLine(
              color = gridColor,
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = 1.dp.toPx(),
            )
          }

          val count = data.size.coerceAtLeast(1)
          val slotW = w / count
          val barW = (slotW * 0.56f).coerceIn(3.dp.toPx(), 24.dp.toPx())
          val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

          data.forEachIndexed { idx, item ->
            val frac = (item.value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val bH = chartH * frac
            if (bH > 0.5f) {
              val x = idx * slotW + (slotW - barW) / 2f
              drawRoundRect(
                color = barColor,
                topLeft = Offset(x, topPad + chartH - bH),
                size = Size(barW, bH),
                cornerRadius = radius,
              )
            }
          }
        }

        ChartAxisLabels(labels = data.map { it.label })
      }
    }
  }
}

@Composable
fun TrendLineChartCard(
  title: String,
  lineColor: Color,
  data: List<SingleSeriesDatum>,
  peakLabelText: String,
  language: AppLanguage,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
  val surfaceColor = MaterialTheme.colorScheme.surface
  val hasAny = data.any { it.value != 0L }
  val minVal = minOf(0L, data.minOfOrNull { it.value } ?: 0L)
  val maxVal = maxOf(1L, data.maxOfOrNull { it.value } ?: 0L)
  val span = (maxVal - minVal).coerceAtLeast(1L)

  Card(
    modifier = modifier.fillMaxWidth().testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (hasAny) {
          Text(
            text = peakLabelText,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = numericFontFamily(language),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (!hasAny || data.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().height(104.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = strings.noDataTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Canvas(modifier = Modifier.fillMaxWidth().height(138.dp)) {
          val w = size.width
          val h = size.height
          val padX = 10.dp.toPx()
          val topPad = 12.dp.toPx()
          val bottomPad = 8.dp.toPx()
          val chartW = (w - padX * 2f).coerceAtLeast(1f)
          val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

          for (i in 0..3) {
            val y = topPad + chartH * (i / 3f)
            drawLine(
              color = gridColor,
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = 1.dp.toPx(),
            )
          }

          val points =
            data.mapIndexed { idx, item ->
              val x =
                if (data.size == 1) padX + chartW / 2f
                else padX + chartW * (idx.toFloat() / (data.size - 1).toFloat())
              val norm = ((item.value - minVal).toFloat() / span.toFloat()).coerceIn(0f, 1f)
              val y = topPad + chartH * (1f - norm)
              Offset(x, y)
            }

          if (points.size >= 2) {
            val areaPath =
              Path().apply {
                moveTo(points.first().x, topPad + chartH)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, topPad + chartH)
                close()
              }
            drawPath(
              path = areaPath,
              brush =
                Brush.verticalGradient(
                  colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
                  startY = topPad,
                  endY = topPad + chartH,
                ),
            )

            val linePath =
              Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
              }
            drawPath(
              path = linePath,
              color = lineColor,
              style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }

          points.forEach { pt ->
            drawCircle(color = surfaceColor, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = lineColor, radius = 3.dp.toPx(), center = pt)
          }
        }

        ChartAxisLabels(labels = data.map { it.label })
      }
    }
  }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ChartAxisLabels(labels: List<String>) {
  if (labels.isEmpty()) return
  val stride =
    when {
      labels.size > 16 -> 4
      labels.size > 12 -> 3
      labels.size > 8 -> 2
      else -> 1
    }
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    labels.forEachIndexed { idx, lbl ->
      if (idx % stride == 0 || idx == labels.lastIndex) {
        Text(
          text = lbl,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          maxLines = 1,
        )
      }
    }
  }
}
