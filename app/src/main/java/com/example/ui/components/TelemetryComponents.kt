package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.DriverOrderRecord
import com.example.data.model.OrderDecisionStatus
import com.example.data.model.RuleCheck
import com.example.data.model.RuleVerdict
import com.example.ui.theme.RadarTheme
import com.example.ui.theme.TelemetryTextStyles
import java.util.Locale

@Composable
fun CockpitCard(
  modifier: Modifier = Modifier,
  borderColor: Color = RadarTheme.colors.cardBorder,
  containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    tonalElevation = 1.dp,
  ) {
    Column(modifier = Modifier.padding(16.dp), content = content)
  }
}

@Composable
fun StatusPill(
  text: String,
  color: Color,
  containerColor: Color,
  modifier: Modifier = Modifier,
  leadingDot: Boolean = false,
) {
  Row(
    modifier =
      modifier
        .clip(CircleShape)
        .background(containerColor)
        .padding(horizontal = 10.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (leadingDot) {
      Box(
        modifier = Modifier.size(7.dp).clip(CircleShape).background(color),
      )
    }
    Text(
      text = text.uppercase(Locale.US),
      style = TelemetryTextStyles.BadgeMono,
      color = color,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun RadarPulseOrb(
  armed: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
) {
  val colors = RadarTheme.colors
  val activeColor = if (armed) colors.accept else MaterialTheme.colorScheme.outline
  val transition = rememberInfiniteTransition(label = "radar_pulse")
  val sweepAngle by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2800, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "radar_sweep",
    )
  val pulseProgress by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "pulse_ring",
    )

  Canvas(modifier = modifier.size(size)) {
    val radius = this.size.minDimension / 2f
    val center = Offset(this.size.width / 2f, this.size.height / 2f)

    // Base radar rings
    drawCircle(
      color = activeColor.copy(alpha = if (armed) 0.14f else 0.08f),
      radius = radius,
      center = center,
    )
    drawCircle(
      color = activeColor.copy(alpha = if (armed) 0.35f else 0.2f),
      radius = radius * 0.96f,
      center = center,
      style = Stroke(width = 1.5.dp.toPx()),
    )
    drawCircle(
      color = activeColor.copy(alpha = if (armed) 0.22f else 0.12f),
      radius = radius * 0.56f,
      center = center,
      style = Stroke(width = 1.dp.toPx()),
    )

    if (armed) {
      // Expanding wave ring
      drawCircle(
        color = activeColor.copy(alpha = (1f - pulseProgress) * 0.45f),
        radius = radius * (0.28f + pulseProgress * 0.68f),
        center = center,
        style = Stroke(width = 2.dp.toPx()),
      )
      // Rotating radar sweep arc
      drawArc(
        brush =
          Brush.sweepGradient(
            0f to Color.Transparent,
            0.7f to Color.Transparent,
            0.98f to activeColor.copy(alpha = 0.55f),
            1f to Color.Transparent,
          ),
        startAngle = sweepAngle,
        sweepAngle = 72f,
        useCenter = true,
        topLeft = Offset(center.x - radius * 0.95f, center.y - radius * 0.95f),
        size = Size(radius * 1.9f, radius * 1.9f),
      )
    }

    // Center beacon dot
    drawCircle(
      color = activeColor,
      radius = radius * 0.18f,
      center = center,
    )
  }
}

@Composable
fun CountdownRing(
  fraction: Float,
  secondsLeft: Float,
  color: Color,
  modifier: Modifier = Modifier,
  ringSize: Dp = 54.dp,
) {
  Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = 4.dp.toPx()
      val inset = strokePx / 2f
      drawArc(
        color = color.copy(alpha = 0.18f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokePx, size.height - strokePx),
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      drawArc(
        color = color,
        startAngle = -90f,
        sweepAngle = 360f * fraction.coerceIn(0f, 1f),
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokePx, size.height - strokePx),
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    }
    Text(
      text = String.format(Locale.US, "%.1fs", secondsLeft.coerceAtLeast(0f)),
      style = TelemetryTextStyles.CompactMetric,
      color = color,
    )
  }
}

@Composable
fun TelemetryStatTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
  sublabel: String? = null,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, RadarTheme.colors.subtleBorder),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
        Text(
          text = label.uppercase(Locale.US),
          style = TelemetryTextStyles.BadgeMono,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = TelemetryTextStyles.CardMetric,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (sublabel != null) {
        Text(
          text = sublabel,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun RuleScorecardList(checks: List<RuleCheck>, modifier: Modifier = Modifier) {
  val colors = RadarTheme.colors
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    checks.forEach { check ->
      val tint = if (check.passed) colors.accept else colors.reject
      val container = if (check.passed) colors.acceptContainer else colors.rejectContainer
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(container.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
          contentDescription = if (check.passed) "Passed" else "Failed",
          tint = tint,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = check.label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Rule: ${check.expected}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = check.actual,
          style = TelemetryTextStyles.CompactMetric,
          color = tint,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
fun EarningsSparkBarChart(
  orders: List<DriverOrderRecord>,
  currencySymbol: String,
  modifier: Modifier = Modifier,
) {
  val recent = orders.take(12).reversed()
  val colors = RadarTheme.colors
  val maxPayout = (recent.maxOfOrNull { it.payout } ?: 25.0).coerceAtLeast(10.0)

  Column(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Recent Offer Decisions",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = String.format(Locale.US, "Peak %s%.0f", currencySymbol, maxPayout),
        style = TelemetryTextStyles.BadgeMono,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.height(10.dp))
    if (recent.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxWidth().height(54.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No activity bars yet",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
        val count = recent.size
        val gap = 8.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(6.dp.toPx())
        recent.forEachIndexed { index, order ->
          val ratio = (order.payout / maxPayout).toFloat().coerceIn(0.14f, 1f)
          val barHeight = size.height * ratio
          val left = index * (barWidth + gap)
          val top = size.height - barHeight
          val barColor =
            when {
              order.status.isAccepted -> colors.accept
              order.status.isSkipped -> colors.reject.copy(alpha = 0.7f)
              else -> colors.caution
            }
          drawRoundRect(
            color = barColor,
            topLeft = Offset(left, top),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
          )
        }
      }
    }
  }
}

fun platformIcon(platform: String): ImageVector =
  when (platform) {
    "inDrive", "RideShare" -> Icons.Rounded.DirectionsCar
    "FoodExpress" -> Icons.Rounded.Restaurant
    "FreshCart" -> Icons.Rounded.ShoppingBag
    "ParcelGo" -> Icons.Rounded.Inventory2
    else -> Icons.Rounded.LocalShipping
  }

@Composable
fun verdictAccentColor(verdict: RuleVerdict): Color =
  when (verdict) {
    RuleVerdict.AUTO_ACCEPT -> RadarTheme.colors.accept
    RuleVerdict.MANUAL_REVIEW -> RadarTheme.colors.caution
    RuleVerdict.AUTO_SKIP -> RadarTheme.colors.reject
  }

@Composable
fun verdictContainerColor(verdict: RuleVerdict): Color =
  when (verdict) {
    RuleVerdict.AUTO_ACCEPT -> RadarTheme.colors.acceptContainer
    RuleVerdict.MANUAL_REVIEW -> RadarTheme.colors.cautionContainer
    RuleVerdict.AUTO_SKIP -> RadarTheme.colors.rejectContainer
  }

@Composable
fun decisionAccentColor(status: OrderDecisionStatus): Color =
  when {
    status.isAccepted -> RadarTheme.colors.accept
    status.isSkipped -> RadarTheme.colors.reject
    else -> RadarTheme.colors.caution
  }

@Composable
fun decisionContainerColor(status: OrderDecisionStatus): Color =
  when {
    status.isAccepted -> RadarTheme.colors.acceptContainer
    status.isSkipped -> RadarTheme.colors.rejectContainer
    else -> RadarTheme.colors.cautionContainer
  }
