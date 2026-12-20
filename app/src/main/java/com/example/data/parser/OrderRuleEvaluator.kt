package com.example.data.parser

import com.example.data.model.OrderEvaluation
import com.example.data.model.ParsedOrder
import com.example.data.model.RuleCheck
import com.example.data.model.RuleProfile
import com.example.data.model.RuleVerdict
import java.util.Locale

object OrderRuleEvaluator {

  fun evaluate(
    order: ParsedOrder,
    profile: RuleProfile,
    currencySymbol: String,
  ): OrderEvaluation {
    val checks = mutableListOf<RuleCheck>()
    val lowerRaw = order.rawText.lowercase(Locale.ROOT)
    val lowerFrom = order.fromCity.lowercase(Locale.ROOT)
    val lowerTo = order.toCity.lowercase(Locale.ROOT)

    // 1. Platform allowed check
    val platformAllowed =
      profile.allowedPlatforms.isEmpty() ||
        profile.allowedPlatforms.any { it.equals(order.platform, ignoreCase = true) }
    checks.add(
      RuleCheck(
        label = "App Platform",
        expected =
          if (profile.allowedPlatforms.isEmpty()) "Any app"
          else "${profile.allowedPlatforms.size} allowed",
        actual = order.platform,
        passed = platformAllowed,
        isHardBlock = true,
      )
    )

    // 2. City-to-city route recognized check
    checks.add(
      RuleCheck(
        label = "City Route",
        expected = "Origin → Destination",
        actual = if (order.routeDetected) order.routeLabel else "Incomplete",
        passed = order.routeDetected,
        isHardBlock = false,
      )
    )

    // 3. Origin city filter
    val originPass =
      profile.allowedOriginCities.isEmpty() ||
        profile.allowedOriginCities.any { allowed ->
          val normAllowed = OrderTextParser.normalizeCityName(allowed).lowercase(Locale.ROOT)
          lowerFrom == normAllowed || lowerFrom.contains(normAllowed)
        }
    checks.add(
      RuleCheck(
        label = "Origin City",
        expected =
          if (profile.allowedOriginCities.isEmpty()) "Any city"
          else profile.allowedOriginCities.take(3).joinToString(", "),
        actual = order.fromCity,
        passed = originPass,
        isHardBlock = true,
      )
    )

    // 4. Destination city filter
    val destPass =
      profile.allowedDestCities.isEmpty() ||
        profile.allowedDestCities.any { allowed ->
          val normAllowed = OrderTextParser.normalizeCityName(allowed).lowercase(Locale.ROOT)
          lowerTo == normAllowed || lowerTo.contains(normAllowed)
        }
    checks.add(
      RuleCheck(
        label = "Destination City",
        expected =
          if (profile.allowedDestCities.isEmpty()) "Any city"
          else profile.allowedDestCities.take(3).joinToString(", "),
        actual = order.toCity,
        passed = destPass,
        isHardBlock = true,
      )
    )

    // 5. Minimum price check
    val payoutPass = order.payout >= profile.minPayout
    checks.add(
      RuleCheck(
        label = "Min Price",
        expected = String.format(Locale.US, "≥ %s%.2f", currencySymbol, profile.minPayout),
        actual = String.format(Locale.US, "%s%.2f", currencySymbol, order.payout),
        passed = payoutPass,
      )
    )

    // 6. Keyword / city blocklist check
    val blockHits =
      profile.blockedKeywords
        .map { it.trim() }
        .filter { term ->
          term.isNotEmpty() &&
            (lowerRaw.contains(term.lowercase(Locale.ROOT)) ||
              lowerFrom.contains(term.lowercase(Locale.ROOT)) ||
              lowerTo.contains(term.lowercase(Locale.ROOT)))
        }
    checks.add(
      RuleCheck(
        label = "Blocklist Filter",
        expected = "No blocked terms",
        actual = if (blockHits.isEmpty()) "Clean" else blockHits.joinToString(", "),
        passed = blockHits.isEmpty(),
        isHardBlock = true,
      )
    )

    // 7. Boost keywords bonus
    val boostHits =
      profile.boostedKeywords
        .map { it.trim() }
        .filter { it.isNotEmpty() && lowerRaw.contains(it.lowercase(Locale.ROOT)) }

    val coreChecks = listOf(order.routeDetected, originPass, destPass, payoutPass)
    val passedCoreCount = coreChecks.count { it }
    val hardBlocked = !platformAllowed || !originPass || !destPass || blockHits.isNotEmpty()

    var score = ((passedCoreCount / coreChecks.size.toDouble()) * 78.0).toInt()
    if (!hardBlocked) score += 14
    if (boostHits.isNotEmpty() || order.hasBoostTag) score += 8
    score = score.coerceIn(0, 100)

    val verdict =
      when {
        hardBlocked -> RuleVerdict.AUTO_SKIP
        order.routeDetected && payoutPass && profile.autoAcceptEnabled -> RuleVerdict.AUTO_ACCEPT
        order.routeDetected && payoutPass -> RuleVerdict.MANUAL_REVIEW
        payoutPass -> RuleVerdict.MANUAL_REVIEW
        else -> RuleVerdict.AUTO_SKIP
      }

    val summaryReason =
      when {
        !platformAllowed -> "Platform ${order.platform} disabled"
        !originPass -> "Origin not allowed: ${order.fromCity}"
        !destPass -> "Destination not allowed: ${order.toCity}"
        blockHits.isNotEmpty() -> "Blocked term: ${blockHits.first()}"
        order.routeDetected && payoutPass && profile.autoAcceptEnabled ->
          if (boostHits.isNotEmpty()) "${order.routeLabel} · Boost (${boostHits.first()})"
          else "${order.routeLabel} matched"
        order.routeDetected && payoutPass -> "${order.routeLabel} · Manual mode"
        !order.routeDetected -> "City-to-city route incomplete"
        else -> String.format(Locale.US, "Below min price (%s%.2f)", currencySymbol, order.payout)
      }

    return OrderEvaluation(
      order = order,
      profileName = profile.name,
      verdict = verdict,
      score = score,
      checks = checks,
      summaryReason = summaryReason,
      boostHits = boostHits,
      blockHits = blockHits,
    )
  }

  fun serializeChecks(checks: List<RuleCheck>): String =
    checks.joinToString(separator = ";;") { check ->
      listOf(
        check.label.replace("|", "/"),
        check.expected.replace("|", "/"),
        check.actual.replace("|", "/"),
        check.passed.toString(),
        check.isHardBlock.toString(),
      ).joinToString("|")
    }

  fun deserializeChecks(serialized: String): List<RuleCheck> {
    if (serialized.isBlank()) return emptyList()
    return serialized.split(";;").mapNotNull { entry ->
      val parts = entry.split("|")
      if (parts.size < 4) null
      else
        RuleCheck(
          label = parts[0],
          expected = parts[1],
          actual = parts[2],
          passed = parts[3].toBoolean(),
          isHardBlock = parts.getOrNull(4)?.toBoolean() ?: false,
        )
    }
  }
}
