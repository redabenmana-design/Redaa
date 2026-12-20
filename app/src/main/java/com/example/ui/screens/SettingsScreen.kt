package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurrencyOption
import com.example.data.model.ThemeMode
import com.example.ui.OrderRadarUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.RadarTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: OrderRadarUiState,
  onCurrencyChange: (CurrencyOption) -> Unit,
  onHapticsChange: (Boolean) -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onClearHistory: () -> Unit,
  onResetDefaults: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = RadarTheme.colors
  var showClearHistoryDialog by remember { mutableStateOf(false) }
  var showResetRulesDialog by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "settings_header") {
        Column {
          Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Currency, cockpit appearance, and compliance controls.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Units & Display
      item(key = "units_card") {
        CockpitCard {
          Text(
            text = "Currency & Appearance",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = "Currency",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CurrencyOption.entries.forEach { option ->
              FilterChip(
                selected = uiState.settings.currency == option,
                onClick = { onCurrencyChange(option) },
                label = { Text("${option.symbol.trim()} ${option.code}") },
                modifier = Modifier.height(48.dp).testTag("currency_chip_${option.code}"),
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "Cockpit Theme",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = uiState.settings.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                label = { Text(mode.label) },
                modifier = Modifier.height(48.dp).testTag("theme_chip_${mode.name}"),
              )
            }
          }
        }
      }

      // Haptics toggle
      item(key = "haptics_card") {
        CockpitCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.Vibration,
                contentDescription = null,
                tint = colors.scan,
              )
              Column {
                Text(
                  text = "Haptic Alerts",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Vibrate briefly when an order is accepted or skipped",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = uiState.settings.hapticsEnabled,
              onCheckedChange = onHapticsChange,
              modifier = Modifier.testTag("haptics_switch"),
            )
          }
        }
      }

      // Share Sheet Workflow
      item(key = "share_workflow") {
        CockpitCard(borderColor = colors.scan.copy(alpha = 0.35f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Share,
              contentDescription = null,
              tint = colors.scan,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.settings_share_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = stringResource(R.string.settings_share_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Privacy & Play Compliance
      item(key = "compliance_card") {
        CockpitCard(borderColor = colors.accept.copy(alpha = 0.4f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = colors.accept,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.settings_compliance_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            StatusPill(
              text = "SAFE",
              color = colors.accept,
              containerColor = colors.acceptContainer,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = stringResource(R.string.settings_compliance_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Data management
      item(key = "data_card") {
        CockpitCard {
          Text(
            text = "Data Management",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { showResetRulesDialog = true },
              modifier = Modifier.weight(1f).height(48.dp).testTag("reset_rules_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(imageVector = Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Reset Rules")
            }
            OutlinedButton(
              onClick = { showClearHistoryDialog = true },
              modifier = Modifier.weight(1f).height(48.dp).testTag("clear_history_button"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, colors.reject.copy(alpha = 0.5f)),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = null,
                tint = colors.reject,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Clear Log", color = colors.reject)
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showClearHistoryDialog) {
    AlertDialog(
      onDismissRequest = { showClearHistoryDialog = false },
      title = { Text(stringResource(R.string.dialog_clear_history_title)) },
      text = { Text(stringResource(R.string.dialog_clear_history_body)) },
      confirmButton = {
        TextButton(
          onClick = {
            showClearHistoryDialog = false
            onClearHistory()
          }
        ) {
          Text(stringResource(R.string.action_clear_all), color = colors.reject)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearHistoryDialog = false }) {
          Text(stringResource(R.string.action_cancel_auto))
        }
      },
    )
  }

  if (showResetRulesDialog) {
    AlertDialog(
      onDismissRequest = { showResetRulesDialog = false },
      title = { Text(stringResource(R.string.dialog_reset_rules_title)) },
      text = { Text(stringResource(R.string.dialog_reset_rules_body)) },
      confirmButton = {
        TextButton(
          onClick = {
            showResetRulesDialog = false
            onResetDefaults()
          }
        ) {
          Text(stringResource(R.string.action_reset_defaults))
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetRulesDialog = false }) {
          Text(stringResource(R.string.action_cancel_auto))
        }
      },
    )
  }
}
