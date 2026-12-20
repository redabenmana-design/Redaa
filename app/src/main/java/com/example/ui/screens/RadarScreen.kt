package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DriverOrderRecord
import com.example.data.model.OrderSource
import com.example.data.model.RuleVerdict
import com.example.data.parser.OrderTextParser
import com.example.ui.ActiveOfferUiState
import com.example.ui.OrderRadarUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.CountdownRing
import com.example.ui.components.RadarPulseOrb
import com.example.ui.components.RuleScorecardList
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryStatTile
import com.example.ui.components.decisionAccentColor
import com.example.ui.components.decisionContainerColor
import com.example.ui.components.platformIcon
import com.example.ui.components.verdictAccentColor
import com.example.ui.components.verdictContainerColor
import com.example.ui.theme.RadarTheme
import com.example.ui.theme.TelemetryTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RadarScreen(
  uiState: OrderRadarUiState,
  onToggleEngine: (Boolean) -> Unit,
  onSimulateOffer: () -> Unit,
  onToggleAutoFeed: () -> Unit,
  onOpenParseSheet: () -> Unit,
  onCloseParseSheet: () -> Unit,
  onUpdateParseDraft: (String) -> Unit,
  onSubmitParseDraft: () -> Unit,
  onAcceptOffer: () -> Unit,
  onSkipOffer: () -> Unit,
  onCancelAutoCountdown: () -> Unit,
  onNavigateToRules: () -> Unit,
  onNavigateToHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = RadarTheme.colors
  val currency = uiState.settings.currency.symbol
  val armed = uiState.settings.engineArmed

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Hero Command Banner
      item(key = "hero_banner") {
        EngineHeroCard(
          armed = armed,
          activeProfileName = uiState.activeProfile?.name ?: "Default",
          autoAcceptEnabled = uiState.activeProfile?.autoAcceptEnabled == true,
          onToggleEngine = onToggleEngine,
          onNavigateToRules = onNavigateToRules,
        )
      }

      // Live Incoming Offer Deck
      item(key = "live_offer_deck") {
        AnimatedContent(
          targetState = uiState.activeOffer,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "incoming_offer_transition",
        ) { activeOffer ->
          if (activeOffer != null) {
            IncomingOfferCard(
              offerState = activeOffer,
              currencySymbol = currency,
              onAccept = onAcceptOffer,
              onSkip = onSkipOffer,
              onCancelAuto = onCancelAutoCountdown,
            )
          } else {
            WaitingOfferCard(
              armed = armed,
              isAutoFeedRunning = uiState.isAutoFeedRunning,
              onSimulate = onSimulateOffer,
              onOpenParse = onOpenParseSheet,
            )
          }
        }
      }

      // Action Control Row
      item(key = "action_controls") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onOpenParseSheet,
            modifier = Modifier.weight(1f).height(50.dp).testTag("parse_text_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Icon(
              imageVector = Icons.Rounded.DocumentScanner,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.action_parse_text),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          FilledTonalButton(
            onClick = onSimulateOffer,
            modifier = Modifier.weight(1f).height(50.dp).testTag("simulate_offer_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.action_simulate),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Auto-feed toggle strip
      item(key = "autofeed_strip") {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable(onClick = onToggleAutoFeed)
              .testTag("auto_feed_toggle"),
          shape = RoundedCornerShape(14.dp),
          color =
            if (uiState.isAutoFeedRunning) colors.scanContainer
            else MaterialTheme.colorScheme.surfaceContainer,
          border =
            BorderStroke(
              1.dp,
              if (uiState.isAutoFeedRunning) colors.scan else colors.subtleBorder,
            ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(36.dp)
                  .clip(CircleShape)
                  .background(
                    if (uiState.isAutoFeedRunning) colors.scan.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector =
                  if (uiState.isAutoFeedRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (uiState.isAutoFeedRunning) colors.scan else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  if (uiState.isAutoFeedRunning) "Live Simulator Feed Active"
                  else "Run Live Simulator Feed",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  if (uiState.isAutoFeedRunning) "Streaming city-to-city offers to test your rules"
                  else "Automatically sends mock city-to-city offers",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusPill(
              text = if (uiState.isAutoFeedRunning) "STOP" else "START",
              color = if (uiState.isAutoFeedRunning) colors.scan else MaterialTheme.colorScheme.onSurface,
              containerColor =
                if (uiState.isAutoFeedRunning) colors.scan.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            )
          }
        }
      }

      // KPI Grid (2x2)
      item(key = "kpi_grid") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TelemetryStatTile(
              label = "Est. Earnings",
              value = String.format(Locale.US, "%s%.2f", currency, uiState.stats.totalEarnings),
              sublabel = "${uiState.stats.acceptedCount} accepted",
              accent = colors.accept,
              modifier = Modifier.weight(1f),
            )
            TelemetryStatTile(
              label = "Avg Price",
              value = String.format(Locale.US, "%s%.2f", currency, uiState.stats.avgPrice),
              sublabel = "Accepted orders",
              accent = colors.scan,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TelemetryStatTile(
              label = "Evaluated",
              value = uiState.stats.totalEvaluated.toString(),
              sublabel = "${uiState.stats.skippedCount} skipped",
              accent = colors.caution,
              modifier = Modifier.weight(1f),
            )
            TelemetryStatTile(
              label = "Auto-Skip Rate",
              value = "${uiState.stats.skipRatePercent}%",
              sublabel = "Filtered out",
              accent = colors.reject,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Recent Decisions preview
      item(key = "recent_header") {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Recent Decisions",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          if (uiState.orders.isNotEmpty()) {
            Surface(
              onClick = onNavigateToHistory,
              color = Color.Transparent,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("view_all_history_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "View All",
                  style = MaterialTheme.typography.labelLarge,
                  color = colors.accept,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = colors.accept,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      if (uiState.orders.isEmpty()) {
        item(key = "recent_empty") {
          CockpitCard(borderColor = colors.subtleBorder) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Radar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
              )
              Column {
                Text(
                  text = stringResource(R.string.empty_history_title),
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Detected city-to-city routes and prices appear here.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      } else {
        items(uiState.orders.take(3), key = { "recent_${it.id}" }) { record ->
          CompactRecentOrderRow(
            record = record,
            currencySymbol = currency,
            onClick = onNavigateToHistory,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (uiState.showParseSheet) {
    ParseOrderSheet(
      draft = uiState.parseDraftText,
      onDraftChange = onUpdateParseDraft,
      onSubmit = onSubmitParseDraft,
      onDismiss = onCloseParseSheet,
    )
  }
}

@Composable
private fun EngineHeroCard(
  armed: Boolean,
  activeProfileName: String,
  autoAcceptEnabled: Boolean,
  onToggleEngine: (Boolean) -> Unit,
  onNavigateToRules: () -> Unit,
) {
  val colors = RadarTheme.colors
  val statusColor = if (armed) colors.accept else MaterialTheme.colorScheme.onSurfaceVariant
  val borderColor = if (armed) colors.accept.copy(alpha = 0.45f) else colors.cardBorder

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    border = BorderStroke(1.dp, borderColor),
    color = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_radar_banner),
        contentDescription = stringResource(R.string.cd_radar_visual),
        contentScale = ContentScale.Crop,
        alpha = if (armed) 0.55f else 0.22f,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.horizontalGradient(
                0f to MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                0.65f to MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                1f to MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.35f),
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            RadarPulseOrb(armed = armed, size = 50.dp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text =
                  stringResource(
                    if (armed) R.string.engine_armed else R.string.engine_standby
                  ),
                style = MaterialTheme.typography.titleLarge,
                color = statusColor,
              )
              Text(
                text = stringResource(R.string.compliant_badge),
                style = TelemetryTextStyles.BadgeMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Switch(
            checked = armed,
            onCheckedChange = onToggleEngine,
            modifier = Modifier.testTag("engine_arm_switch"),
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = colors.accept,
              ),
          )
        }

        Text(
          text =
            stringResource(
              if (armed) R.string.engine_armed_desc else R.string.engine_paused_desc
            ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = onNavigateToRules,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.testTag("active_profile_chip"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = colors.scan,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = activeProfileName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (autoAcceptEnabled) "· AUTO" else "· REVIEW",
                style = TelemetryTextStyles.BadgeMono,
                color = if (autoAcceptEnabled) colors.accept else colors.caution,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = null,
              tint = colors.accept,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "IN-APP SAFE",
              style = TelemetryTextStyles.BadgeMono,
              color = colors.accept,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WaitingOfferCard(
  armed: Boolean,
  isAutoFeedRunning: Boolean,
  onSimulate: () -> Unit,
  onOpenParse: () -> Unit,
) {
  val colors = RadarTheme.colors
  CockpitCard(borderColor = if (armed) colors.scan.copy(alpha = 0.35f) else colors.subtleBorder) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Speed,
        contentDescription = null,
        tint = if (isAutoFeedRunning) colors.scan else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(34.dp),
      )
      Text(
        text =
          if (isAutoFeedRunning) "Scanning city-to-city feed..."
          else stringResource(R.string.empty_incoming_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.empty_incoming_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp),
      )
      Spacer(modifier = Modifier.height(2.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = onOpenParse,
          modifier = Modifier.height(48.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Paste Offer")
        }
        OutlinedButton(
          onClick = onSimulate,
          modifier = Modifier.height(48.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Test Now")
        }
      }
    }
  }
}

@Composable
private fun IncomingOfferCard(
  offerState: ActiveOfferUiState,
  currencySymbol: String,
  onAccept: () -> Unit,
  onSkip: () -> Unit,
  onCancelAuto: () -> Unit,
) {
  val eval = offerState.evaluation
  val order = eval.order
  val colors = RadarTheme.colors
  val accent = verdictAccentColor(eval.verdict)
  val container = verdictContainerColor(eval.verdict)

  val verdictLabel =
    when (eval.verdict) {
      RuleVerdict.AUTO_ACCEPT ->
        if (offerState.isAutoCountingDown) "AUTO-ACCEPTING" else "MATCH · ACCEPT"
      RuleVerdict.MANUAL_REVIEW -> "REVIEW MANUALLY"
      RuleVerdict.AUTO_SKIP ->
        if (offerState.isAutoCountingDown) "AUTO-SKIPPING" else "BELOW RULES · SKIP"
    }

  CockpitCard(
    borderColor = accent,
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(container),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = platformIcon(order.platform),
            contentDescription = order.platform,
            tint = accent,
            modifier = Modifier.size(20.dp),
          )
        }
        Column {
          Text(
            text = order.platform,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${order.source.label} · ${order.parseConfidence}% confidence",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (offerState.isAutoCountingDown) {
        CountdownRing(
          fraction = offerState.remainingFraction,
          secondsLeft = offerState.remainingSeconds,
          color = accent,
        )
      } else {
        StatusPill(text = "${eval.score} SCORE", color = accent, containerColor = container)
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Prominent Detected Price
    Text(
      text = "DETECTED PRICE",
      style = TelemetryTextStyles.BadgeMono,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = String.format(Locale.US, "%s%.2f", currencySymbol, order.payout),
      style = TelemetryTextStyles.HeroMetric,
      color = accent,
    )

    Spacer(modifier = Modifier.height(12.dp))

    // Prominent City-to-City Route Card
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.TripOrigin,
              contentDescription = null,
              tint = colors.scan,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "FROM CITY",
              style = TelemetryTextStyles.BadgeMono,
              color = colors.scan,
            )
          }
          Text(
            text = order.fromCity,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Box(
          modifier =
            Modifier.padding(horizontal = 8.dp)
              .size(32.dp)
              .clip(CircleShape)
              .background(container),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = "to",
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "TO CITY",
              style = TelemetryTextStyles.BadgeMono,
              color = accent,
            )
            Icon(
              imageVector = Icons.Rounded.LocationOn,
              contentDescription = null,
              tint = accent,
              modifier = Modifier.size(14.dp),
            )
          }
          Text(
            text = order.toCity,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    StatusPill(
      text = "$verdictLabel · ${eval.summaryReason}",
      color = accent,
      containerColor = container,
      leadingDot = true,
    )

    Spacer(modifier = Modifier.height(12.dp))
    RuleScorecardList(checks = eval.checks)
    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onSkip,
        modifier = Modifier.weight(1f).height(48.dp).testTag("skip_offer_button"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.reject.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.reject),
      ) {
        Icon(imageVector = Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.action_skip))
      }

      if (offerState.isAutoCountingDown) {
        FilledTonalButton(
          onClick = onCancelAuto,
          modifier = Modifier.weight(1f).height(48.dp).testTag("cancel_auto_button"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(stringResource(R.string.action_cancel_auto))
        }
      }

      Button(
        onClick = onAccept,
        modifier = Modifier.weight(1f).height(48.dp).testTag("accept_offer_button"),
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.accept,
            contentColor = Color(0xFF002114),
          ),
      ) {
        Icon(imageVector = Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.action_accept))
      }
    }
  }
}

@Composable
private fun CompactRecentOrderRow(
  record: DriverOrderRecord,
  currencySymbol: String,
  onClick: () -> Unit,
) {
  val accent = decisionAccentColor(record.status)
  val container = decisionContainerColor(record.status)
  val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

  Surface(
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, RadarTheme.colors.subtleBorder),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.width(4.dp).height(42.dp).clip(CircleShape).background(accent),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = record.routeLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StatusPill(text = record.status.label, color = accent, containerColor = container)
          Text(
            text = "${record.platform} · ${timeFormat.format(Date(record.createdAtMillis))}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = String.format(Locale.US, "%s%.2f", currencySymbol, record.payout),
        style = TelemetryTextStyles.CompactMetric,
        color = accent,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParseOrderSheet(
  draft: String,
  onDraftChange: (String) -> Unit,
  onSubmit: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.parse_sheet_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close_sheet),
          )
        }
      }

      Text(
        text = stringResource(R.string.parse_sheet_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = draft,
        onValueChange = onDraftChange,
        modifier = Modifier.fillMaxWidth().testTag("parse_order_input"),
        minLines = 3,
        maxLines = 5,
        label = { Text("Offer text") },
        placeholder = { Text("RideShare 280 MAD · Casablanca → Rabat · Priority") },
        trailingIcon = {
          IconButton(
            onClick = {
              val clipboard =
                context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
              val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
              if (!clipText.isNullOrBlank()) {
                onDraftChange(clipText)
              }
            },
            modifier = Modifier.testTag("paste_clipboard_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentPaste,
              contentDescription = stringResource(R.string.cd_paste_clipboard),
            )
          }
        },
      )

      Text(
        text = "Quick City-to-City Templates",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OrderTextParser.sampleTemplates().take(3).forEachIndexed { idx, sample ->
          Surface(
            onClick = { onDraftChange(sample) },
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().testTag("sample_template_$idx"),
          ) {
            Text(
              text = sample,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            )
          }
        }
      }

      HorizontalDivider(color = RadarTheme.colors.subtleBorder)

      Button(
        onClick = onSubmit,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("recognize_submit_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(imageVector = Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Recognize Route & Price (${OrderSource.PASTE.label})")
      }
    }
  }
}
