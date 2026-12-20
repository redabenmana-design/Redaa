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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.model.RuleProfile
import com.example.data.parser.OrderTextParser
import com.example.ui.OrderRadarUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.RadarTheme
import com.example.ui.theme.TelemetryTextStyles
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
  uiState: OrderRadarUiState,
  onSelectProfile: (Long) -> Unit,
  onSaveProfile: (RuleProfile, Boolean) -> Unit,
  onDeleteProfile: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = RadarTheme.colors
  val currency = uiState.settings.currency.symbol
  val isMad = uiState.settings.currency == CurrencyOption.MAD
  val activeProfile = uiState.activeProfile

  var minPayout by remember { mutableDoubleStateOf(150.0) }
  var autoAcceptEnabled by remember { mutableStateOf(true) }
  var autoAcceptDelaySec by remember { mutableFloatStateOf(2.5f) }
  var allowedPlatforms by remember { mutableStateOf(OrderTextParser.SUPPORTED_PLATFORMS) }
  var allowedOriginCities by remember { mutableStateOf<List<String>>(emptyList()) }
  var allowedDestCities by remember { mutableStateOf<List<String>>(emptyList()) }
  var blockedText by remember { mutableStateOf("") }
  var boostedText by remember { mutableStateOf("") }

  var showNewProfileDialog by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }

  LaunchedEffect(activeProfile?.id) {
    activeProfile?.let { p ->
      minPayout = p.minPayout
      autoAcceptEnabled = p.autoAcceptEnabled
      autoAcceptDelaySec = p.autoAcceptDelaySec
      allowedPlatforms = p.allowedPlatforms
      allowedOriginCities = p.allowedOriginCities
      allowedDestCities = p.allowedDestCities
      blockedText = p.blockedKeywords.joinToString(", ")
      boostedText = p.boostedKeywords.joinToString(", ")
    }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "rules_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Route & Price Rules",
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Filter orders by origin city, destination city & minimum price.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = { showNewProfileDialog = true },
            modifier = Modifier.testTag("new_profile_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = stringResource(R.string.action_new_profile),
              tint = colors.accept,
            )
          }
        }
      }

      // Profile selector row
      item(key = "profile_selector") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(uiState.profiles, key = { it.id }) { profile ->
            val selected = profile.id == activeProfile?.id
            FilterChip(
              selected = selected,
              onClick = { onSelectProfile(profile.id) },
              label = { Text(profile.name) },
              leadingIcon =
                if (selected) {
                  {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                } else null,
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = colors.acceptContainer,
                  selectedLabelColor = colors.accept,
                  selectedLeadingIconColor = colors.accept,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = colors.cardBorder,
                  selectedBorderColor = colors.accept,
                ),
              modifier = Modifier.height(48.dp).testTag("profile_chip_${profile.id}"),
            )
          }
        }
      }

      // Auto-Accept Mode & Safety Buffer
      item(key = "mode_card") {
        CockpitCard(
          borderColor = if (autoAcceptEnabled) colors.accept.copy(alpha = 0.45f) else colors.cardBorder,
        ) {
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
                imageVector = Icons.Rounded.FlashOn,
                contentDescription = null,
                tint = if (autoAcceptEnabled) colors.accept else colors.caution,
              )
              Column {
                Text(
                  text = if (autoAcceptEnabled) "Auto-Accept Mode" else "Highlight & Review Only",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    if (autoAcceptEnabled) "Triggers countdown when city route & price pass"
                    else "Flags matching routes for manual tap",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = autoAcceptEnabled,
              onCheckedChange = { autoAcceptEnabled = it },
              modifier = Modifier.testTag("auto_accept_mode_switch"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                  checkedTrackColor = colors.accept,
                ),
            )
          }

          Spacer(modifier = Modifier.height(12.dp))
          RuleSliderBlock(
            label = "Safety Cancel Delay",
            valueText = String.format(Locale.US, "%.1fs", autoAcceptDelaySec),
            value = autoAcceptDelaySec,
            range = 1.0f..5.0f,
            accent = colors.scan,
            onValueChange = { autoAcceptDelaySec = ((it * 2f).roundToInt() / 2f) },
          )
        }
      }

      // Minimum Price Threshold
      item(key = "price_card") {
        CockpitCard {
          Text(
            text = "Minimum Price",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(8.dp))
          RuleSliderBlock(
            label = "Accept offers at or above",
            valueText = String.format(Locale.US, "%s%.2f", currency, minPayout),
            value = minPayout.toFloat(),
            range = if (isMad) 20f..1000f else 5f..200f,
            accent = colors.accept,
            onValueChange = {
              minPayout =
                if (isMad) ((it / 5f).roundToInt() * 5).toDouble()
                else ((it * 2f).roundToInt() / 2.0)
            },
          )
        }
      }

      // Origin City filter
      item(key = "origin_cities_card") {
        CityFilterCard(
          title = "Origin Cities (From)",
          subtitle =
            if (allowedOriginCities.isEmpty()) "Accepting pickups from any city"
            else "${allowedOriginCities.size} origin cities allowed",
          selectedCities = allowedOriginCities,
          accent = colors.scan,
          container = colors.scanContainer,
          tagPrefix = "origin_city",
          onCitiesChange = { allowedOriginCities = it },
        )
      }

      // Destination City filter
      item(key = "dest_cities_card") {
        CityFilterCard(
          title = "Destination Cities (To)",
          subtitle =
            if (allowedDestCities.isEmpty()) "Accepting drop-offs to any city"
            else "${allowedDestCities.size} destination cities allowed",
          selectedCities = allowedDestCities,
          accent = colors.accept,
          container = colors.acceptContainer,
          tagPrefix = "dest_city",
          onCitiesChange = { allowedDestCities = it },
        )
      }

      // Platform filters
      item(key = "platform_card") {
        CockpitCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Allowed Driver Platforms",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            StatusPill(
              text = "${allowedPlatforms.size}/${OrderTextParser.SUPPORTED_PLATFORMS.size}",
              color = colors.scan,
              containerColor = colors.scanContainer,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OrderTextParser.SUPPORTED_PLATFORMS.forEach { platform ->
              val selected = allowedPlatforms.contains(platform)
              FilterChip(
                selected = selected,
                onClick = {
                  allowedPlatforms =
                    if (selected) allowedPlatforms - platform else allowedPlatforms + platform
                },
                label = { Text(platform) },
                modifier = Modifier.height(48.dp).testTag("platform_chip_$platform"),
              )
            }
          }
        }
      }

      // Keywords
      item(key = "keywords_card") {
        CockpitCard {
          Text(
            text = "Keyword & City Blocklist",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = blockedText,
            onValueChange = { blockedText = it },
            label = { Text("Auto-skip keywords or cities") },
            placeholder = { Text("toll, airport, no tip, Nador") },
            modifier = Modifier.fillMaxWidth().testTag("blocked_keywords_input"),
            singleLine = true,
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = boostedText,
            onValueChange = { boostedText = it },
            label = { Text("Priority boost keywords") },
            placeholder = { Text("priority, vip, express, surge, tip") },
            modifier = Modifier.fillMaxWidth().testTag("boosted_keywords_input"),
            singleLine = true,
          )
        }
      }

      // Save / Delete actions
      item(key = "save_actions") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (uiState.profiles.size > 1 && activeProfile != null) {
            Surface(
              onClick = { showDeleteDialog = true },
              shape = RoundedCornerShape(14.dp),
              color = colors.rejectContainer,
              border = BorderStroke(1.dp, colors.reject.copy(alpha = 0.4f)),
              modifier = Modifier.size(50.dp).testTag("delete_profile_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = stringResource(R.string.cd_delete_item),
                  tint = colors.reject,
                )
              }
            }
          }
          Button(
            onClick = {
              val current = activeProfile ?: return@Button
              val updated =
                current.copy(
                  minPayout = minPayout,
                  autoAcceptEnabled = autoAcceptEnabled,
                  autoAcceptDelaySec = autoAcceptDelaySec,
                  allowedPlatforms = allowedPlatforms,
                  allowedOriginCities = allowedOriginCities,
                  allowedDestCities = allowedDestCities,
                  blockedKeywords =
                    blockedText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                  boostedKeywords =
                    boostedText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                )
              onSaveProfile(updated, true)
            },
            modifier = Modifier.weight(1f).height(50.dp).testTag("save_rules_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = colors.accept,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Icon(imageVector = Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Active Profile")
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showNewProfileDialog) {
    NewProfileDialog(
      onDismiss = { showNewProfileDialog = false },
      onCreate = { name ->
        showNewProfileDialog = false
        val newProfile =
          RuleProfile(
            name = name,
            minPayout = minPayout,
            autoAcceptEnabled = autoAcceptEnabled,
            autoAcceptDelaySec = autoAcceptDelaySec,
            allowedPlatforms = allowedPlatforms,
            allowedOriginCities = allowedOriginCities,
            allowedDestCities = allowedDestCities,
            blockedKeywords = blockedText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            boostedKeywords = boostedText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            isActive = true,
          )
        onSaveProfile(newProfile, true)
      },
    )
  }

  if (showDeleteDialog && activeProfile != null) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text(stringResource(R.string.dialog_delete_profile_title)) },
      text = { Text("Delete \"${activeProfile.name}\"?") },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDialog = false
            onDeleteProfile(activeProfile.id)
          }
        ) {
          Text(stringResource(R.string.action_delete), color = colors.reject)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(stringResource(R.string.action_cancel_auto))
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CityFilterCard(
  title: String,
  subtitle: String,
  selectedCities: List<String>,
  accent: androidx.compose.ui.graphics.Color,
  container: androidx.compose.ui.graphics.Color,
  tagPrefix: String,
  onCitiesChange: (List<String>) -> Unit,
) {
  var customCity by remember { mutableStateOf("") }

  CockpitCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      StatusPill(
        text = if (selectedCities.isEmpty()) "ANY" else "${selectedCities.size} SET",
        color = accent,
        containerColor = container,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OrderTextParser.POPULAR_CITIES.forEach { city ->
        val selected = selectedCities.any { it.equals(city, ignoreCase = true) }
        FilterChip(
          selected = selected,
          onClick = {
            onCitiesChange(
              if (selected) selectedCities.filterNot { it.equals(city, ignoreCase = true) }
              else selectedCities + city
            )
          },
          label = { Text(city) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = container,
              selectedLabelColor = accent,
            ),
          modifier = Modifier.height(48.dp).testTag("${tagPrefix}_chip_$city"),
        )
      }
    }

    // Show any custom-added cities not in the popular list
    val customSelected =
      selectedCities.filter { sel ->
        OrderTextParser.POPULAR_CITIES.none { it.equals(sel, ignoreCase = true) }
      }
    if (customSelected.isNotEmpty()) {
      Spacer(modifier = Modifier.height(8.dp))
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        customSelected.forEach { city ->
          FilterChip(
            selected = true,
            onClick = {
              onCitiesChange(selectedCities.filterNot { it.equals(city, ignoreCase = true) })
            },
            label = { Text(city) },
            trailingIcon = {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove $city",
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.height(48.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = customCity,
        onValueChange = { customCity = it },
        label = { Text("Add another city") },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("${tagPrefix}_custom_input"),
      )
      Button(
        onClick = {
          val normalized = OrderTextParser.normalizeCityName(customCity)
          if (normalized.isNotBlank() && selectedCities.none { it.equals(normalized, ignoreCase = true) }) {
            onCitiesChange(selectedCities + normalized)
          }
          customCity = ""
        },
        enabled = customCity.isNotBlank(),
        modifier = Modifier.height(48.dp).testTag("${tagPrefix}_add_button"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("Add")
      }
    }
  }
}

@Composable
private fun RuleSliderBlock(
  label: String,
  valueText: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  accent: androidx.compose.ui.graphics.Color,
  onValueChange: (Float) -> Unit,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = valueText,
        style = TelemetryTextStyles.CompactMetric,
        color = accent,
      )
    }
    Slider(
      value = value.coerceIn(range.start, range.endInclusive),
      onValueChange = onValueChange,
      valueRange = range,
      colors =
        SliderDefaults.colors(
          thumbColor = accent,
          activeTrackColor = accent,
          inactiveTrackColor = accent.copy(alpha = 0.2f),
        ),
    )
  }
}

@Composable
private fun NewProfileDialog(
  onDismiss: () -> Unit,
  onCreate: (String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.action_new_profile)) },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Profile name") },
        placeholder = { Text("Marrakech Express") },
        singleLine = true,
        trailingIcon =
          if (name.isNotEmpty()) {
            {
              IconButton(onClick = { name = "" }) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear")
              }
            }
          } else null,
      )
    },
    confirmButton = {
      Button(
        onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
        enabled = name.isNotBlank(),
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel_auto))
      }
    },
  )
}
