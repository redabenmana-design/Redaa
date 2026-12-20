package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OrderRadarDatabase
import com.example.data.local.OrderRadarRepository
import com.example.data.local.SettingsRepository
import com.example.data.model.AppSettings
import com.example.data.model.CurrencyOption
import com.example.data.model.DashboardStats
import com.example.data.model.DriverOrderRecord
import com.example.data.model.OrderDecisionStatus
import com.example.data.model.OrderEvaluation
import com.example.data.model.OrderSource
import com.example.data.model.RuleProfile
import com.example.data.model.RuleVerdict
import com.example.data.model.ThemeMode
import com.example.data.parser.OrderRuleEvaluator
import com.example.data.parser.OrderTextParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String) {
  ALL("All"),
  ACCEPTED("Accepted"),
  SKIPPED("Skipped"),
  AUTO("Auto"),
}

sealed interface RadarEvent {
  data class Message(val text: String) : RadarEvent
  data object HapticConfirm : RadarEvent
  data object HapticReject : RadarEvent
}

data class ActiveOfferUiState(
  val evaluation: OrderEvaluation,
  val remainingFraction: Float, // 1f -> 0f during auto-accept countdown
  val remainingSeconds: Float,
  val isAutoCountingDown: Boolean,
  val countdownCancelled: Boolean = false,
)

data class OrderRadarUiState(
  val settings: AppSettings = AppSettings(),
  val profiles: List<RuleProfile> = emptyList(),
  val activeProfile: RuleProfile? = null,
  val orders: List<DriverOrderRecord> = emptyList(),
  val stats: DashboardStats = DashboardStats(),
  val activeOffer: ActiveOfferUiState? = null,
  val isAutoFeedRunning: Boolean = false,
  val historyFilter: HistoryFilter = HistoryFilter.ALL,
  val historySearch: String = "",
  val showParseSheet: Boolean = false,
  val parseDraftText: String = "",
)

class OrderRadarViewModel(application: Application) : AndroidViewModel(application) {
  private val database = OrderRadarDatabase.getInstance(application)
  private val repository =
    OrderRadarRepository(database.ruleProfileDao(), database.orderRecordDao())
  private val settingsRepository = SettingsRepository(application)

  private val _activeOffer = MutableStateFlow<ActiveOfferUiState?>(null)
  private val _isAutoFeedRunning = MutableStateFlow(false)
  private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
  private val _historySearch = MutableStateFlow("")
  private val _showParseSheet = MutableStateFlow(false)
  private val _parseDraftText = MutableStateFlow("")

  private val _events = MutableSharedFlow<RadarEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<RadarEvent> = _events.asSharedFlow()

  private var countdownJob: Job? = null
  private var autoFeedJob: Job? = null

  private val liveSliceFlow =
    combine(_activeOffer, _isAutoFeedRunning, _historyFilter) { offer, autoFeed, filter ->
      Triple(offer, autoFeed, filter)
    }

  private val inputSliceFlow =
    combine(_historySearch, _showParseSheet, _parseDraftText) { search, showSheet, draft ->
      Triple(search, showSheet, draft)
    }

  private val localUiFlow =
    combine(liveSliceFlow, inputSliceFlow) { live, input ->
      LocalUiSlice(
        activeOffer = live.first,
        isAutoFeedRunning = live.second,
        historyFilter = live.third,
        historySearch = input.first,
        showParseSheet = input.second,
        parseDraftText = input.third,
      )
    }

  val uiState: StateFlow<OrderRadarUiState> =
    combine(
        settingsRepository.settings,
        repository.profiles,
        repository.orders,
        localUiFlow,
      ) { settings, profiles, orders, local ->
        val activeProfile = profiles.firstOrNull { it.isActive } ?: profiles.firstOrNull()
        OrderRadarUiState(
          settings = settings,
          profiles = profiles,
          activeProfile = activeProfile,
          orders = orders,
          stats = computeStats(orders),
          activeOffer = local.activeOffer,
          isAutoFeedRunning = local.isAutoFeedRunning,
          historyFilter = local.historyFilter,
          historySearch = local.historySearch,
          showParseSheet = local.showParseSheet,
          parseDraftText = local.parseDraftText,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OrderRadarUiState(),
      )

  init {
    viewModelScope.launch { repository.ensureDefaultProfiles() }
  }

  private fun computeStats(orders: List<DriverOrderRecord>): DashboardStats {
    if (orders.isEmpty()) return DashboardStats()
    val accepted = orders.filter { it.status.isAccepted }
    val skipped = orders.filter { it.status.isSkipped }
    val totalEarnings = accepted.sumOf { it.payout }
    val avgPrice =
      if (accepted.isNotEmpty()) accepted.map { it.payout }.average() else 0.0
    val skipRate = ((skipped.size / orders.size.toDouble()) * 100.0).toInt()
    return DashboardStats(
      acceptedCount = accepted.size,
      skippedCount = skipped.size,
      totalEvaluated = orders.size,
      totalEarnings = totalEarnings,
      avgPrice = avgPrice,
      skipRatePercent = skipRate,
    )
  }

  fun toggleEngineArmed(armed: Boolean) {
    viewModelScope.launch {
      settingsRepository.setEngineArmed(armed)
      if (!armed) {
        stopAutoFeed()
        cancelCountdown()
      }
      _events.tryEmit(
        RadarEvent.Message(
          if (armed) "OrderRadar armed for in-app evaluation" else "OrderRadar paused"
        )
      )
    }
  }

  fun simulateNextOffer() {
    val state = uiState.value
    val simulated = OrderTextParser.generateSimulatedOrder(state.settings.currency.symbol)
    evaluateIncomingOrder(simulated)
  }

  fun toggleAutoFeed() {
    if (_isAutoFeedRunning.value) {
      stopAutoFeed()
    } else {
      startAutoFeed()
    }
  }

  private fun startAutoFeed() {
    if (autoFeedJob?.isActive == true) return
    _isAutoFeedRunning.value = true
    viewModelScope.launch { settingsRepository.setEngineArmed(true) }
    autoFeedJob =
      viewModelScope.launch {
        while (_isAutoFeedRunning.value) {
          if (_activeOffer.value == null) {
            val state = uiState.value
            val order = OrderTextParser.generateSimulatedOrder(state.settings.currency.symbol)
            evaluateIncomingOrder(order)
          }
          delay(2_600L)
        }
      }
  }

  private fun stopAutoFeed() {
    _isAutoFeedRunning.value = false
    autoFeedJob?.cancel()
    autoFeedJob = null
  }

  fun openParseSheet(initialText: String = "") {
    _parseDraftText.value = initialText
    _showParseSheet.value = true
  }

  fun closeParseSheet() {
    _showParseSheet.value = false
  }

  fun updateParseDraft(text: String) {
    _parseDraftText.value = text
  }

  fun submitPastedText(source: OrderSource = OrderSource.PASTE) {
    val text = _parseDraftText.value.trim()
    if (text.isEmpty()) {
      _events.tryEmit(RadarEvent.Message("Paste or enter order text first"))
      return
    }
    _showParseSheet.value = false
    _parseDraftText.value = ""
    val parsed = OrderTextParser.parse(text, source)
    evaluateIncomingOrder(parsed)
  }

  fun handleSharedText(sharedText: String) {
    val clean = sharedText.trim()
    if (clean.isEmpty()) return
    val parsed = OrderTextParser.parse(clean, OrderSource.SHARED)
    evaluateIncomingOrder(parsed)
    _events.tryEmit(RadarEvent.Message("Shared offer recognized from ${parsed.platform}"))
  }

  private fun evaluateIncomingOrder(order: com.example.data.model.ParsedOrder) {
    val state = uiState.value
    val profile =
      state.activeProfile ?: OrderRadarRepository.defaultProfiles().first()
    val evaluation =
      OrderRuleEvaluator.evaluate(
        order = order,
        profile = profile,
        currencySymbol = state.settings.currency.symbol,
      )

    countdownJob?.cancel()

    val shouldAutoAct = state.settings.engineArmed && evaluation.verdict != RuleVerdict.MANUAL_REVIEW
    if (shouldAutoAct) {
      val delaySec = profile.autoAcceptDelaySec.coerceIn(0.8f, 6.0f)
      _activeOffer.value =
        ActiveOfferUiState(
          evaluation = evaluation,
          remainingFraction = 1f,
          remainingSeconds = delaySec,
          isAutoCountingDown = true,
        )
      startCountdown(evaluation, delaySec)
    } else {
      _activeOffer.value =
        ActiveOfferUiState(
          evaluation = evaluation,
          remainingFraction = 0f,
          remainingSeconds = 0f,
          isAutoCountingDown = false,
        )
      if (state.settings.hapticsEnabled) {
        _events.tryEmit(RadarEvent.HapticConfirm)
      }
    }
  }

  private fun startCountdown(evaluation: OrderEvaluation, totalSeconds: Float) {
    countdownJob =
      viewModelScope.launch {
        val totalMs = (totalSeconds * 1000f).toLong().coerceAtLeast(800L)
        val stepMs = 50L
        var elapsed = 0L
        while (elapsed < totalMs) {
          delay(stepMs)
          elapsed += stepMs
          val remFraction = (1f - elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
          val remSec = ((totalMs - elapsed) / 1000f).coerceAtLeast(0f)
          _activeOffer.value =
            _activeOffer.value?.copy(
              remainingFraction = remFraction,
              remainingSeconds = remSec,
            )
        }
        val finalStatus =
          if (evaluation.verdict == RuleVerdict.AUTO_ACCEPT) {
            OrderDecisionStatus.AUTO_ACCEPTED
          } else {
            OrderDecisionStatus.AUTO_SKIPPED
          }
        finalizeActiveOffer(finalStatus)
      }
  }

  fun cancelCountdown() {
    countdownJob?.cancel()
    countdownJob = null
    _activeOffer.value =
      _activeOffer.value?.copy(
        isAutoCountingDown = false,
        countdownCancelled = true,
      )
  }

  fun acceptCurrentOffer() {
    finalizeActiveOffer(OrderDecisionStatus.ACCEPTED)
  }

  fun skipCurrentOffer() {
    finalizeActiveOffer(OrderDecisionStatus.SKIPPED)
  }

  private fun finalizeActiveOffer(status: OrderDecisionStatus) {
    countdownJob?.cancel()
    countdownJob = null
    val current = _activeOffer.value ?: return
    _activeOffer.value = null
    viewModelScope.launch {
      repository.logDecision(current.evaluation, status)
      if (uiState.value.settings.hapticsEnabled) {
        if (status.isAccepted) _events.tryEmit(RadarEvent.HapticConfirm)
        else _events.tryEmit(RadarEvent.HapticReject)
      }
      val sym = uiState.value.settings.currency.symbol
      val amt = String.format(java.util.Locale.US, "%s%.2f", sym, current.evaluation.order.payout)
      _events.tryEmit(RadarEvent.Message("${status.label}: ${current.evaluation.order.platform} $amt"))
    }
  }

  fun selectProfile(profileId: Long) {
    viewModelScope.launch {
      repository.setActiveProfile(profileId)
      _events.tryEmit(RadarEvent.Message("Rule profile switched"))
    }
  }

  fun saveProfile(profile: RuleProfile, makeActive: Boolean = false) {
    viewModelScope.launch {
      val id = repository.saveProfile(profile)
      if (makeActive) {
        repository.setActiveProfile(id)
      }
      _events.tryEmit(RadarEvent.Message("Saved \"${profile.name}\""))
    }
  }

  fun deleteProfile(profileId: Long) {
    viewModelScope.launch {
      val currentProfiles = uiState.value.profiles
      if (currentProfiles.size <= 1) {
        _events.tryEmit(RadarEvent.Message("Keep at least one rule profile"))
        return@launch
      }
      val wasActive = currentProfiles.firstOrNull { it.id == profileId }?.isActive == true
      repository.deleteProfile(profileId)
      if (wasActive) {
        currentProfiles.firstOrNull { it.id != profileId }?.let { next ->
          repository.setActiveProfile(next.id)
        }
      }
      _events.tryEmit(RadarEvent.Message("Profile deleted"))
    }
  }

  fun updateHistoryFilter(filter: HistoryFilter) {
    _historyFilter.value = filter
  }

  fun updateHistorySearch(query: String) {
    _historySearch.value = query
  }

  fun deleteOrder(id: Long) {
    viewModelScope.launch { repository.deleteOrder(id) }
  }

  fun clearHistory() {
    viewModelScope.launch {
      repository.clearAllOrders()
      _events.tryEmit(RadarEvent.Message("Order history cleared"))
    }
  }

  fun resetDefaultProfiles() {
    viewModelScope.launch {
      repository.resetDefaultProfiles()
      _events.tryEmit(RadarEvent.Message("Default profiles restored"))
    }
  }

  fun setCurrency(currency: CurrencyOption) {
    viewModelScope.launch { settingsRepository.setCurrency(currency) }
  }

  fun setHapticsEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsRepository.setThemeMode(mode) }
  }

  override fun onCleared() {
    stopAutoFeed()
    countdownJob?.cancel()
    super.onCleared()
  }

  private data class LocalUiSlice(
    val activeOffer: ActiveOfferUiState?,
    val isAutoFeedRunning: Boolean,
    val historyFilter: HistoryFilter,
    val historySearch: String,
    val showParseSheet: Boolean,
    val parseDraftText: String,
  )
}
