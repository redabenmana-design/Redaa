package com.example

import com.example.data.local.OrderRadarRepository
import com.example.data.model.OrderSource
import com.example.data.model.RuleVerdict
import com.example.data.parser.OrderRuleEvaluator
import com.example.data.parser.OrderTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderRadarParserTest {

  @Test
  fun parseArrowCityRouteAndMadPrice() {
    val raw = "RideShare 280 MAD · Casablanca → Rabat · Priority"
    val parsed = OrderTextParser.parse(raw, OrderSource.PASTE)

    assertEquals("RideShare", parsed.platform)
    assertEquals(280.0, parsed.payout, 0.01)
    assertEquals("Casablanca", parsed.fromCity)
    assertEquals("Rabat", parsed.toCity)
    assertTrue(parsed.routeDetected)
    assertTrue(parsed.hasBoostTag)
    assertTrue(parsed.parseConfidence >= 90)
  }

  @Test
  fun parseFrenchDeARouteWithAliasesAndDhPrice() {
    val raw = "inDrive De casa à tanger 620.00 DH"
    val parsed = OrderTextParser.parse(raw, OrderSource.SHARED)

    assertEquals("inDrive", parsed.platform)
    assertEquals(620.0, parsed.payout, 0.01)
    assertEquals("Casablanca", parsed.fromCity)
    assertEquals("Tangier", parsed.toCity)
    assertTrue(parsed.routeDetected)
  }

  @Test
  fun parseOrderOfAppearanceCitiesWithoutArrow() {
    val raw = "ParcelGo Marrakech, Agadir 450 dhs express"
    val parsed = OrderTextParser.parse(raw, OrderSource.PASTE)

    assertEquals("ParcelGo", parsed.platform)
    assertEquals(450.0, parsed.payout, 0.01)
    assertEquals("Marrakech", parsed.fromCity)
    assertEquals("Agadir", parsed.toCity)
    assertTrue(parsed.routeDetected)
  }

  @Test
  fun evaluatorAutoAcceptsMatchingCityRouteAndPrice() {
    val profile = OrderRadarRepository.defaultProfiles()[1] // Casa–Rabat Axis (min 180 DH)
    val order =
      OrderTextParser.parse(
        "RideShare 250 DH · Casa → Rabat · VIP",
        OrderSource.SIMULATOR,
      )

    val result = OrderRuleEvaluator.evaluate(order, profile, "DH ")

    assertEquals(RuleVerdict.AUTO_ACCEPT, result.verdict)
    assertTrue(result.score >= 90)
    assertTrue(result.blockHits.isEmpty())
  }

  @Test
  fun evaluatorAutoSkipsDisallowedDestinationCity() {
    val profile = OrderRadarRepository.defaultProfiles()[1] // Casa–Rabat Axis
    val order =
      OrderTextParser.parse(
        "RideShare 600 DH · Casablanca → Agadir",
        OrderSource.PASTE,
      )

    val result = OrderRuleEvaluator.evaluate(order, profile, "DH ")

    assertEquals(RuleVerdict.AUTO_SKIP, result.verdict)
    assertTrue(result.summaryReason.contains("Agadir"))
  }

  @Test
  fun evaluatorAutoSkipsBelowMinPrice() {
    val profile = OrderRadarRepository.defaultProfiles().first() // All Intercity (min 150 DH)
    val order =
      OrderTextParser.parse(
        "QuickDrop 95 MAD · Rabat → Mohammedia",
        OrderSource.PASTE,
      )

    val result = OrderRuleEvaluator.evaluate(order, profile, "DH ")

    assertEquals(RuleVerdict.AUTO_SKIP, result.verdict)
    assertTrue(result.summaryReason.contains("Below min price"))
  }

  @Test
  fun serializeAndDeserializeChecksRoundTripsCleanly() {
    val profile = OrderRadarRepository.defaultProfiles().first()
    val order = OrderTextParser.generateSimulatedOrder("DH ")
    val result = OrderRuleEvaluator.evaluate(order, profile, "DH ")

    val serialized = OrderRuleEvaluator.serializeChecks(result.checks)
    val restored = OrderRuleEvaluator.deserializeChecks(serialized)

    assertEquals(result.checks.size, restored.size)
    assertEquals(result.checks.first().label, restored.first().label)
    assertEquals(result.checks.first().passed, restored.first().passed)
  }
}
