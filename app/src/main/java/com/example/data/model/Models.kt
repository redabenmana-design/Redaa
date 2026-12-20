package com.example.data.model

import androidx.compose.runtime.Immutable

enum class CurrencyOption(val symbol: String, val code: String) {
  USD("$", "USD"),
  EUR("€", "EUR"),
  GBP("£", "GBP"),
  MAD("DH ", "MAD"),
}

enum class OrderDecisionStatus(val label: String) {
  AUTO_ACCEPTED("Auto-Accepted"),
  ACCEPTED("Accepted"),
  SKIPPED("Skipped"),
  AUTO_SKIPPED("Auto-Skipped"),
  PENDING("Pending");

  val isAccepted: Boolean
    get() = this == AUTO_ACCEPTED || this == ACCEPTED

  val isSkipped: Boolean
    get() = this == SKIPPED || this == AUTO_SKIPPED
}

enum class OrderSource(val label: String) {
  SIMULATOR("Simulator"),
  PASTE("Manual Paste"),
  SHARED("Share Sheet"),
}

enum class RuleVerdict {
  AUTO_ACCEPT,
  MANUAL_REVIEW,
  AUTO_SKIP,
}

enum class ThemeMode(val label: String) {
  DARK("Cockpit Dark"),
  LIGHT("Daylight"),
}

@Immutable
data class RuleProfile(
  val id: Long = 0,
  val name: String,
  val minPayout: Double,
  val autoAcceptEnabled: Boolean,
  val autoAcceptDelaySec: Float,
  val allowedPlatforms: List<String>,
  val allowedOriginCities: List<String>,
  val allowedDestCities: List<String>,
  val blockedKeywords: List<String>,
  val boostedKeywords: List<String>,
  val isActive: Boolean = false,
)

@Immutable
data class ParsedOrder(
  val platform: String,
  val payout: Double,
  val fromCity: String,
  val toCity: String,
  val routeDetected: Boolean,
  val rawText: String,
  val hasBoostTag: Boolean,
  val parseConfidence: Int, // 0..100
  val source: OrderSource,
  val detectedAtMillis: Long = System.currentTimeMillis(),
) {
  val routeLabel: String
    get() = "$fromCity → $toCity"
}

@Immutable
data class RuleCheck(
  val label: String,
  val expected: String,
  val actual: String,
  val passed: Boolean,
  val isHardBlock: Boolean = false,
)

@Immutable
data class OrderEvaluation(
  val order: ParsedOrder,
  val profileName: String,
  val verdict: RuleVerdict,
  val score: Int, // 0..100 match score
  val checks: List<RuleCheck>,
  val summaryReason: String,
  val boostHits: List<String>,
  val blockHits: List<String>,
  val evaluatedAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class DriverOrderRecord(
  val id: Long = 0,
  val platform: String,
  val payout: Double,
  val fromCity: String,
  val toCity: String,
  val rawText: String,
  val source: OrderSource,
  val status: OrderDecisionStatus,
  val profileName: String,
  val score: Int,
  val summaryReason: String,
  val checksSerialized: String,
  val createdAtMillis: Long,
) {
  val routeLabel: String
    get() = "$fromCity → $toCity"
}

@Immutable
data class AppSettings(
  val engineArmed: Boolean = true,
  val currency: CurrencyOption = CurrencyOption.MAD,
  val hapticsEnabled: Boolean = true,
  val themeMode: ThemeMode = ThemeMode.DARK,
)

@Immutable
data class DashboardStats(
  val acceptedCount: Int = 0,
  val skippedCount: Int = 0,
  val totalEvaluated: Int = 0,
  val totalEarnings: Double = 0.0,
  val avgPrice: Double = 0.0,
  val skipRatePercent: Int = 0,
)
