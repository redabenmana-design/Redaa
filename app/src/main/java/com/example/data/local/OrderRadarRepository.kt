package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.CurrencyOption
import com.example.data.model.DriverOrderRecord
import com.example.data.model.OrderDecisionStatus
import com.example.data.model.OrderEvaluation
import com.example.data.model.OrderSource
import com.example.data.model.RuleProfile
import com.example.data.model.ThemeMode
import com.example.data.parser.OrderRuleEvaluator
import com.example.data.parser.OrderTextParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "order_radar_settings")

class OrderRadarRepository(
  private val profileDao: RuleProfileDao,
  private val orderDao: OrderRecordDao,
) {
  val profiles: Flow<List<RuleProfile>> =
    profileDao.observeProfiles().map { list -> list.map { it.toDomain() } }

  val orders: Flow<List<DriverOrderRecord>> =
    orderDao.observeOrders().map { list -> list.map { it.toDomain() } }

  suspend fun ensureDefaultProfiles() {
    if (profileDao.countProfiles() == 0) {
      profileDao.insertAll(defaultProfiles().map { it.toEntity() })
    }
  }

  suspend fun resetDefaultProfiles() {
    profileDao.clearAll()
    profileDao.insertAll(defaultProfiles().map { it.toEntity() })
  }

  suspend fun saveProfile(profile: RuleProfile): Long =
    if (profile.id == 0L) {
      profileDao.insert(profile.toEntity())
    } else {
      profileDao.update(profile.toEntity())
      profile.id
    }

  suspend fun setActiveProfile(id: Long) {
    profileDao.setActiveProfile(id)
  }

  suspend fun deleteProfile(id: Long) {
    profileDao.deleteById(id)
  }

  suspend fun logDecision(
    evaluation: OrderEvaluation,
    status: OrderDecisionStatus,
  ): Long {
    val entity =
      OrderRecordEntity(
        platform = evaluation.order.platform,
        payout = evaluation.order.payout,
        fromCity = evaluation.order.fromCity,
        toCity = evaluation.order.toCity,
        rawText = evaluation.order.rawText,
        source = evaluation.order.source.name,
        status = status.name,
        profileName = evaluation.profileName,
        score = evaluation.score,
        summaryReason = evaluation.summaryReason,
        checksSerialized = OrderRuleEvaluator.serializeChecks(evaluation.checks),
        createdAtMillis = System.currentTimeMillis(),
      )
    return orderDao.insert(entity)
  }

  suspend fun deleteOrder(id: Long) {
    orderDao.deleteById(id)
  }

  suspend fun clearAllOrders() {
    orderDao.clearAll()
  }

  companion object {
    fun defaultProfiles(): List<RuleProfile> =
      listOf(
        RuleProfile(
          name = "All Intercity",
          minPayout = 150.0,
          autoAcceptEnabled = true,
          autoAcceptDelaySec = 2.5f,
          allowedPlatforms = OrderTextParser.SUPPORTED_PLATFORMS,
          allowedOriginCities = emptyList(),
          allowedDestCities = emptyList(),
          blockedKeywords = listOf("no tip"),
          boostedKeywords = listOf("priority", "vip", "express", "surge", "tip"),
          isActive = true,
        ),
        RuleProfile(
          name = "Casa–Rabat Axis",
          minPayout = 180.0,
          autoAcceptEnabled = true,
          autoAcceptDelaySec = 2.5f,
          allowedPlatforms = OrderTextParser.SUPPORTED_PLATFORMS,
          allowedOriginCities = listOf("Casablanca", "Rabat", "Mohammedia"),
          allowedDestCities = listOf("Casablanca", "Rabat", "Kenitra", "Mohammedia"),
          blockedKeywords = listOf("toll"),
          boostedKeywords = listOf("priority", "vip"),
          isActive = false,
        ),
        RuleProfile(
          name = "High Fare Review",
          minPayout = 350.0,
          autoAcceptEnabled = false,
          autoAcceptDelaySec = 3.5f,
          allowedPlatforms = listOf("inDrive", "RideShare", "ParcelGo"),
          allowedOriginCities = emptyList(),
          allowedDestCities = emptyList(),
          blockedKeywords = emptyList(),
          boostedKeywords = listOf("vip", "express", "airport"),
          isActive = false,
        ),
      )
  }
}

class SettingsRepository(private val context: Context) {
  private val keyArmed = booleanPreferencesKey("engine_armed")
  private val keyCurrency = stringPreferencesKey("currency")
  private val keyHaptics = booleanPreferencesKey("haptics_enabled")
  private val keyTheme = stringPreferencesKey("theme_mode")

  val settings: Flow<AppSettings> =
    context.settingsDataStore.data.map { prefs ->
      AppSettings(
        engineArmed = prefs[keyArmed] ?: true,
        currency =
          prefs[keyCurrency]?.let { runCatching { CurrencyOption.valueOf(it) }.getOrNull() }
            ?: CurrencyOption.MAD,
        hapticsEnabled = prefs[keyHaptics] ?: true,
        themeMode =
          prefs[keyTheme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.DARK,
      )
    }

  suspend fun setEngineArmed(armed: Boolean) {
    context.settingsDataStore.edit { it[keyArmed] = armed }
  }

  suspend fun setCurrency(currency: CurrencyOption) {
    context.settingsDataStore.edit { it[keyCurrency] = currency.name }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[keyHaptics] = enabled }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.settingsDataStore.edit { it[keyTheme] = mode.name }
  }
}

private fun RuleProfileEntity.toDomain() =
  RuleProfile(
    id = id,
    name = name,
    minPayout = minPayout,
    autoAcceptEnabled = autoAcceptEnabled,
    autoAcceptDelaySec = autoAcceptDelaySec,
    allowedPlatforms =
      allowedPlatformsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    allowedOriginCities =
      allowedOriginCitiesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    allowedDestCities =
      allowedDestCitiesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    blockedKeywords =
      blockedKeywordsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    boostedKeywords =
      boostedKeywordsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    isActive = isActive,
  )

private fun RuleProfile.toEntity() =
  RuleProfileEntity(
    id = id,
    name = name,
    minPayout = minPayout,
    autoAcceptEnabled = autoAcceptEnabled,
    autoAcceptDelaySec = autoAcceptDelaySec,
    allowedPlatformsCsv = allowedPlatforms.joinToString(","),
    allowedOriginCitiesCsv = allowedOriginCities.joinToString(","),
    allowedDestCitiesCsv = allowedDestCities.joinToString(","),
    blockedKeywordsCsv = blockedKeywords.joinToString(","),
    boostedKeywordsCsv = boostedKeywords.joinToString(","),
    isActive = isActive,
  )

private fun OrderRecordEntity.toDomain() =
  DriverOrderRecord(
    id = id,
    platform = platform,
    payout = payout,
    fromCity = fromCity,
    toCity = toCity,
    rawText = rawText,
    source = runCatching { OrderSource.valueOf(source) }.getOrDefault(OrderSource.SIMULATOR),
    status =
      runCatching { OrderDecisionStatus.valueOf(status) }
        .getOrDefault(OrderDecisionStatus.PENDING),
    profileName = profileName,
    score = score,
    summaryReason = summaryReason,
    checksSerialized = checksSerialized,
    createdAtMillis = createdAtMillis,
  )
