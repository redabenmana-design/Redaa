package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DriverOrderRecord
import com.example.data.model.OrderDecisionStatus
import com.example.data.parser.OrderRuleEvaluator
import com.example.ui.HistoryFilter
import com.example.ui.OrderRadarUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.EarningsSparkBarChart
import com.example.ui.components.RuleScorecardList
import com.example.ui.components.StatusPill
import com.example.ui.components.decisionAccentColor
import com.example.ui.components.decisionContainerColor
import com.example.ui.components.platformIcon
import com.example.ui.theme.RadarTheme
import com.example.ui.theme.TelemetryTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
  uiState: OrderRadarUiState,
  onFilterChange: (HistoryFilter) -> Unit,
  onSearchChange: (String) -> Unit,
  onDeleteOrder: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = RadarTheme.colors
  val currency = uiState.settings.currency.symbol
  var selectedRecord by remember { mutableStateOf<DriverOrderRecord?>(null) }

  val filteredOrders =
    remember(uiState.orders, uiState.historyFilter, uiState.historySearch) {
      val query = uiState.historySearch.trim().lowercase(Locale.ROOT)
      uiState.orders.filter { record ->
        val matchesFilter =
          when (uiState.historyFilter) {
            HistoryFilter.ALL -> true
            HistoryFilter.ACCEPTED -> record.status.isAccepted
            HistoryFilter.SKIPPED -> record.status.isSkipped
            HistoryFilter.AUTO ->
              record.status == OrderDecisionStatus.AUTO_ACCEPTED ||
                record.status == OrderDecisionStatus.AUTO_SKIPPED
          }
        val matchesQuery =
          query.isEmpty() ||
            record.platform.lowercase(Locale.ROOT).contains(query) ||
            record.fromCity.lowercase(Locale.ROOT).contains(query) ||
            record.toCity.lowercase(Locale.ROOT).contains(query) ||
            record.summaryReason.lowercase(Locale.ROOT).contains(query) ||
            record.rawText.lowercase(Locale.ROOT).contains(query)
        matchesFilter && matchesQuery
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "history_header") {
        Column {
          Text(
            text = "Decision Log",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "${uiState.orders.size} evaluated city-to-city orders stored on-device",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "spark_chart") {
        CockpitCard(borderColor = colors.subtleBorder) {
          EarningsSparkBarChart(
            orders = uiState.orders,
            currencySymbol = currency,
          )
        }
      }

      item(key = "search_bar") {
        OutlinedTextField(
          value = uiState.historySearch,
          onValueChange = onSearchChange,
          modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
          singleLine = true,
          placeholder = { Text("Search city, platform, or rule reason") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = stringResource(R.string.cd_search_orders),
            )
          },
          trailingIcon =
            if (uiState.historySearch.isNotEmpty()) {
              {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                  )
                }
              }
            } else null,
          shape = RoundedCornerShape(14.dp),
        )
      }

      item(key = "filter_chips") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(HistoryFilter.entries, key = { it.name }) { filter ->
            val selected = uiState.historyFilter == filter
            FilterChip(
              selected = selected,
              onClick = { onFilterChange(filter) },
              label = { Text(filter.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = colors.scanContainer,
                  selectedLabelColor = colors.scan,
                ),
              modifier = Modifier.height(48.dp).testTag("history_filter_${filter.name}"),
            )
          }
        }
      }

      if (filteredOrders.isEmpty()) {
        item(key = "empty_history") {
          CockpitCard(borderColor = colors.subtleBorder) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp),
              )
              Text(
                text =
                  if (uiState.orders.isEmpty()) stringResource(R.string.empty_history_title)
                  else "No matching orders",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  if (uiState.orders.isEmpty()) stringResource(R.string.empty_history_desc)
                  else "Try clearing your search or switching filter chips.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(filteredOrders, key = { it.id }) { record ->
          OrderHistoryRow(
            record = record,
            currencySymbol = currency,
            onClick = { selectedRecord = record },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  selectedRecord?.let { record ->
    OrderDetailSheet(
      record = record,
      currencySymbol = currency,
      onDelete = {
        onDeleteOrder(record.id)
        selectedRecord = null
      },
      onDismiss = { selectedRecord = null },
    )
  }
}

@Composable
private fun OrderHistoryRow(
  record: DriverOrderRecord,
  currencySymbol: String,
  onClick: () -> Unit,
) {
  val accent = decisionAccentColor(record.status)
  val container = decisionContainerColor(record.status)
  val dateFmt = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault())

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag("history_row_${record.id}"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, RadarTheme.colors.subtleBorder),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.width(4.dp).height(56.dp).clip(CircleShape).background(accent),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = platformIcon(record.platform),
            contentDescription = record.platform,
            tint = accent,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = record.routeLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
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
            text = record.platform,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = "${record.summaryReason} · ${dateFmt.format(Date(record.createdAtMillis))}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = String.format(Locale.US, "%s%.2f", currencySymbol, record.payout),
        style = TelemetryTextStyles.CardMetric,
        color = accent,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailSheet(
  record: DriverOrderRecord,
  currencySymbol: String,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  val accent = decisionAccentColor(record.status)
  val container = decisionContainerColor(record.status)
  val checks = remember(record.checksSerialized) { OrderRuleEvaluator.deserializeChecks(record.checksSerialized) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "${record.platform} · ${record.source.label}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Profile: ${record.profileName} · Score ${record.score}/100",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close_sheet),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = String.format(Locale.US, "%s%.2f", currencySymbol, record.payout),
          style = TelemetryTextStyles.HeroMetric,
          color = accent,
        )
        StatusPill(text = record.status.label, color = accent, containerColor = container, leadingDot = true)
      }

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "FROM",
            style = TelemetryTextStyles.BadgeMono,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = record.fromCity,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
          Text(
            text = "TO",
            style = TelemetryTextStyles.BadgeMono,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = record.toCity,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (checks.isNotEmpty()) {
        HorizontalDivider(color = RadarTheme.colors.subtleBorder)
        Text(
          text = "Rule Evaluation Scorecard",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        RuleScorecardList(checks = checks)
      }

      HorizontalDivider(color = RadarTheme.colors.subtleBorder)
      Text(
        text = "Recognized Raw Text",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = record.rawText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(12.dp),
        )
      }

      OutlinedButton(
        onClick = onDelete,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, RadarTheme.colors.reject.copy(alpha = 0.5f)),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = null,
          tint = RadarTheme.colors.reject,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.action_delete), color = RadarTheme.colors.reject)
      }
    }
  }
}
