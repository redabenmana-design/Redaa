package com.example.data.parser

import com.example.data.model.OrderSource
import com.example.data.model.ParsedOrder
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

object OrderTextParser {
  val SUPPORTED_PLATFORMS =
    listOf("inDrive", "RideShare", "FoodExpress", "QuickDrop", "FreshCart", "ParcelGo")

  val POPULAR_CITIES =
    listOf(
      "Casablanca",
      "Rabat",
      "Marrakech",
      "Tangier",
      "Fes",
      "Agadir",
      "Meknes",
      "Kenitra",
      "Tetouan",
      "Oujda",
      "Mohammedia",
      "El Jadida",
    )

  private val platformAliases =
    mapOf(
      "inDrive" to listOf("indrive", "in drive", "indriver"),
      "ParcelGo" to listOf("parcelgo", "parcel", "amazon flex", "flex", "package", "relay", "spark"),
      "FreshCart" to listOf("freshcart", "instacart", "shipt", "grocery", "market", "gopuff"),
      "QuickDrop" to listOf("quickdrop", "courier", "postmates", "stuart"),
      "FoodExpress" to
        listOf("foodexpress", "doordash", "ubereats", "uber eats", "grubhub", "deliveroo", "glovo", "just eat", "food"),
      "RideShare" to
        listOf("rideshare", "heetch", "yango", "careem", "uber", "lyft", "bolt", "taxi", "cab", "ride"),
    )

  // Canonical city names mapped from common English, French & local shorthand aliases
  private val cityAliases: Map<String, List<String>> =
    mapOf(
      "Casablanca" to listOf("casablanca", "casa blanche", "casa", "dar el beida", "dar beida"),
      "Rabat" to listOf("rabat", "rbt"),
      "Salé" to listOf("salé", "sale"),
      "Marrakech" to listOf("marrakech", "marrakesh", "kech"),
      "Tangier" to listOf("tangier", "tanger", "tng"),
      "Fes" to listOf("fes", "fès", "fez"),
      "Meknes" to listOf("meknes", "meknès"),
      "Agadir" to listOf("agadir", "aga"),
      "Oujda" to listOf("oujda"),
      "Kenitra" to listOf("kenitra", "kénitra"),
      "Tetouan" to listOf("tetouan", "tétouan", "tetwan"),
      "Mohammedia" to listOf("mohammedia", "mohamedia", "fedala"),
      "El Jadida" to listOf("el jadida", "eljadida", "jadida"),
      "Safi" to listOf("safi"),
      "Essaouira" to listOf("essaouira", "mogador"),
      "Beni Mellal" to listOf("beni mellal", "béni mellal"),
      "Nador" to listOf("nador"),
      "Settat" to listOf("settat"),
      "Khouribga" to listOf("khouribga"),
      "Berrechid" to listOf("berrechid"),
      "Taza" to listOf("taza"),
      "Ouarzazate" to listOf("ouarzazate"),
      "Laayoune" to listOf("laayoune", "laâyoune"),
      "Dakhla" to listOf("dakhla"),
      "Larache" to listOf("larache"),
      "Chefchaouen" to listOf("chefchaouen", "chaouen"),
      "Ifrane" to listOf("ifrane"),
      "Temara" to listOf("temara", "témara"),
      "Khemisset" to listOf("khemisset", "khémisset"),
      "Al Hoceima" to listOf("al hoceima", "hoceima"),
      "Errachidia" to listOf("errachidia"),
      "Paris" to listOf("paris"),
      "Lyon" to listOf("lyon"),
      "Marseille" to listOf("marseille"),
      "Madrid" to listOf("madrid"),
      "Barcelona" to listOf("barcelona"),
      "London" to listOf("london"),
      "Manchester" to listOf("manchester"),
    )

  private val payoutPatterns =
    listOf(
      Regex("""[$€£]\s*(\d+(?:[.,]\d{1,2})?)"""),
      Regex("""(?:MAD|Dhs?|DH)\s*(\d+(?:[.,]\d{1,2})?)""", RegexOption.IGNORE_CASE),
      Regex("""(\d+(?:[.,]\d{1,2})?)\s*(?:usd|eur|gbp|mad|dhs?|dh|\$|€|£)""", RegexOption.IGNORE_CASE),
      Regex(
        """(?:price|prix|tarif|payout|pay|total|earn|fare|offer)[:\s]*(\d+(?:[.,]\d{1,2})?)""",
        RegexOption.IGNORE_CASE,
      ),
    )

  private val explicitRoutePatterns =
    listOf(
      // Matches: "De Casablanca à Rabat", "from Casa to Tanger", "Rabat vers Fes"
      Regex(
        """\b(?:de|from)\s+([A-Za-zÀ-ÿ' -]{2,26}?)\s+(?:à|a|to|vers)\s+([A-Za-zÀ-ÿ' -]{2,26})(?=\s*(?:[·|,;\n0-9\$€£]|$))""",
        RegexOption.IGNORE_CASE,
      ),
      // Matches: "Casablanca → Rabat", "Casa -> Tanger", "Rabat to Fes", "Casa - Rabat"
      Regex(
        """([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ' ]{1,24}?)\s*(?:→|->|=>|—|–|\bvers\b|\bto\b|\bà\b|\s-\s)\s*([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ' ]{1,24})(?=\s*(?:[·|,;\n0-9\$€£]|$))""",
        RegexOption.IGNORE_CASE,
      ),
    )

  private val boostKeywords = listOf("surge", "peak", "boost", "tip", "bonus", "priority", "vip", "express")

  fun parse(rawInput: String, source: OrderSource): ParsedOrder {
    val clean = rawInput.trim().replace(Regex("\\s+"), " ")
    val lower = clean.lowercase(Locale.ROOT)

    // 1. Detect platform
    val detectedPlatform =
      platformAliases.entries.firstOrNull { (_, aliases) ->
        aliases.any { alias -> lower.contains(alias) }
      }?.key ?: "RideShare"
    val platformFound = platformAliases.values.flatten().any { lower.contains(it) }

    // 2. Detect price (supports MAD / DH / Dhs / $ / € / £)
    var payout = 0.0
    var payoutFound = false
    for (pattern in payoutPatterns) {
      val match = pattern.find(clean)
      if (match != null) {
        val parsed = match.groupValues[1].replace(',', '.').toDoubleOrNull()
        if (parsed != null && parsed in 1.0..10000.0) {
          payout = parsed
          payoutFound = true
          break
        }
      }
    }

    // 3. Detect City → City route & normalize city names
    val (fromCity, toCity, routeDetected) = extractCities(clean)

    val hasBoost = boostKeywords.any { lower.contains(it) }

    var confidence = 15
    if (payoutFound) confidence += 35
    if (routeDetected) confidence += 35
    if (platformFound) confidence += 10
    if (fromCity.isNotBlank() && toCity.isNotBlank() && fromCity != "Unknown") confidence += 5

    return ParsedOrder(
      platform = detectedPlatform,
      payout = (payout * 100.0).roundToInt() / 100.0,
      fromCity = fromCity,
      toCity = toCity,
      routeDetected = routeDetected,
      rawText = clean,
      hasBoostTag = hasBoost,
      parseConfidence = confidence.coerceIn(15, 100),
      source = source,
    )
  }

  private fun extractCities(clean: String): Triple<String, String, Boolean> {
    // Strategy A: Scan for explicit route arrow/preposition pattern in the text
    for (pattern in explicitRoutePatterns) {
      val matches = pattern.findAll(clean).toList()
      for (match in matches) {
        val rawFrom = stripNoiseWords(match.groupValues[1])
        val rawTo = stripNoiseWords(match.groupValues[2])
        if (rawFrom.length >= 2 && rawTo.length >= 2) {
          val fromNorm = normalizeCityName(rawFrom)
          val toNorm = normalizeCityName(rawTo)
          if (!fromNorm.equals(toNorm, ignoreCase = true)) {
            return Triple(fromNorm, toNorm, true)
          }
        }
      }
    }

    // Strategy B: Order-of-appearance lookup against known city dictionary
    val foundHits = mutableListOf<Pair<Int, String>>()
    val lower = clean.lowercase(Locale.ROOT)
    cityAliases.forEach { (canonical, aliases) ->
      var earliestIndex = Int.MAX_VALUE
      for (alias in aliases) {
        val regex = Regex("""\b${Regex.escape(alias)}\b""", RegexOption.IGNORE_CASE)
        val hit = regex.find(lower)
        if (hit != null && hit.range.first < earliestIndex) {
          earliestIndex = hit.range.first
        }
      }
      if (earliestIndex != Int.MAX_VALUE) {
        foundHits.add(earliestIndex to canonical)
      }
    }

    val orderedCities = foundHits.sortedBy { it.first }.map { it.second }.distinct()
    if (orderedCities.size >= 2) {
      return Triple(orderedCities[0], orderedCities[1], true)
    }
    if (orderedCities.size == 1) {
      return Triple(orderedCities[0], "Unspecified", false)
    }

    return Triple("Unknown", "Unknown", false)
  }

  private fun stripNoiseWords(segment: String): String {
    var result = segment.trim()
    val noisePrefixes =
      listOf(
        "rideshare",
        "foodexpress",
        "quickdrop",
        "freshcart",
        "parcelgo",
        "indrive",
        "heetch",
        "yango",
        "uber",
        "bolt",
        "careem",
        "glovo",
        "route",
        "trajet",
        "city",
        "ville",
        "from",
        "de",
      )
    noisePrefixes.forEach { noise ->
      result = result.replace(Regex("""^\b$noise\b[\s:·|-]*""", RegexOption.IGNORE_CASE), "")
    }
    val noiseSuffixes =
      listOf("priority", "surge", "vip", "express", "tip", "bonus", "standard", "offer", "boost")
    noiseSuffixes.forEach { noise ->
      result = result.replace(Regex("""[\s:·|-]*\b$noise\b.*$""", RegexOption.IGNORE_CASE), "")
    }
    result = result.replace(Regex("""[$€£]|(?:\b(?:mad|dhs?|dh|usd|eur|gbp)\b)""", RegexOption.IGNORE_CASE), "")
    result = result.replace(Regex("""\d+(?:[.,]\d{1,2})?"""), "")
    return result.trim(' ', '·', '|', ',', ';', ':', '-', '→')
  }

  fun normalizeCityName(raw: String): String {
    val trimmed = raw.trim()
    val lower = trimmed.lowercase(Locale.ROOT)
    cityAliases.forEach { (canonical, aliases) ->
      if (aliases.any { alias -> lower == alias || Regex("""\b${Regex.escape(alias)}\b""").containsMatchIn(lower) }) {
        return canonical
      }
    }
    return trimmed
      .split(Regex("\\s+"))
      .filter { it.isNotBlank() }
      .joinToString(" ") { word ->
        word.lowercase(Locale.ROOT).replaceFirstChar { ch ->
          if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }
      }
      .take(24)
  }

  fun sampleTemplates(): List<String> =
    listOf(
      "inDrive 280 MAD · Casablanca → Rabat · Priority",
      "ParcelGo 450 DH · Marrakech → Agadir · Express",
      "QuickDrop 190 DH · De Tangier à Tetouan · Tip included",
      "RideShare 120 MAD · Rabat → Mohammedia · Standard",
      "inDrive 650 MAD · Casa to Tangier · VIP airport",
    )

  private val simulatedRoutes =
    listOf(
      "Casablanca" to "Rabat",
      "Rabat" to "Casablanca",
      "Casablanca" to "Marrakech",
      "Marrakech" to "Agadir",
      "Tangier" to "Tetouan",
      "Fes" to "Meknes",
      "Rabat" to "Kenitra",
      "Casablanca" to "Mohammedia",
      "Casablanca" to "El Jadida",
      "Marrakech" to "Essaouira",
      "Tangier" to "Rabat",
      "Oujda" to "Nador",
    )

  private val simulatedExtras =
    listOf(
      "Priority dispatch",
      "VIP express",
      "Tip included",
      "Standard offer",
      "Surge active",
      "Toll road",
    )

  fun generateSimulatedOrder(currencySymbol: String = "DH "): ParsedOrder {
    val platform = SUPPORTED_PLATFORMS.random()
    val (fromCity, toCity) = simulatedRoutes.random()
    val extra = simulatedExtras.random()
    val isMad =
      currencySymbol.trim().equals("DH", ignoreCase = true) ||
        currencySymbol.trim().equals("MAD", ignoreCase = true)
    val basePrice =
      when (fromCity to toCity) {
        "Casablanca" to "Rabat", "Rabat" to "Casablanca" -> Random.nextInt(180, 360).toDouble()
        "Casablanca" to "Marrakech", "Marrakech" to "Agadir" -> Random.nextInt(380, 780).toDouble()
        "Tangier" to "Rabat" -> Random.nextInt(420, 720).toDouble()
        "Casablanca" to "Mohammedia", "Rabat" to "Kenitra", "Fes" to "Meknes" ->
          Random.nextInt(90, 210).toDouble()
        else -> Random.nextInt(120, 480).toDouble()
      }
    val payout = if (isMad) basePrice else ((basePrice / 10.0) * 100.0).roundToInt() / 100.0
    val raw =
      "$platform $currencySymbol${String.format(Locale.US, "%.2f", payout)} · " +
        "$fromCity → $toCity · $extra"
    return parse(raw, source = OrderSource.SIMULATOR)
  }
}
