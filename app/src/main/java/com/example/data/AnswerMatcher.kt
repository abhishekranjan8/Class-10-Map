package com.example.data

import kotlin.math.min

/**
 * Smart offline fuzzy matcher for CBSE Identification typing quiz answers.
 * Accepts short names, alternate historical/modern spellings, simplified soil/crop names,
 * and allows minor 1-character typos on longer words.
 */
object AnswerMatcher {

    private val ALT_ALIASES: Map<String, List<String>> = mapOf(
        "hist_calcutta_1920" to listOf("calcutta", "kolkata", "calcutta session", "calcutta sep 1920", "calcutta september 1920"),
        "hist_nagpur_1920" to listOf("nagpur", "nagpur session", "nagpur dec 1920", "nagpur december 1920"),
        "hist_madras_1927" to listOf("madras", "chennai", "madras session", "madras 1927"),
        "hist_kheda" to listOf("kheda", "kheda satyagraha", "kaira"),
        "hist_champaran" to listOf("champaran", "champaran satyagraha"),
        "hist_ahmedabad" to listOf("ahmedabad", "ahmedabad mill", "ahmedabad mill workers", "ahmedabad mill strike", "ahmedabad satyagraha"),
        "hist_jallianwala_bagh" to listOf("jallianwala bagh", "jallianwala", "jallianwalla bagh", "amritsar", "jallianwala bagh amritsar"),
        "hist_dandi" to listOf("dandi", "dandi march", "salt march", "navsari"),
        "geo_soil_forest" to listOf("forest and mountainous soil", "forest and mountain soil", "forest soil", "mountain soil", "mountainous soil", "forest", "mountain", "mountainous", "forest mountainous"),
        "geo_soil_alluvial" to listOf("alluvial", "alluvial soil", "alluvium"),
        "geo_soil_red_yellow" to listOf("red and yellow soil", "red and yellow", "red yellow soil", "red yellow", "red soil", "yellow soil"),
        "geo_soil_black" to listOf("black", "black soil", "regur", "regur soil", "cotton soil", "black cotton soil"),
        "geo_soil_laterite" to listOf("laterite", "laterite soil"),
        "geo_soil_arid" to listOf("arid", "arid soil", "desert", "desert soil"),
        "geo_agri_rice" to listOf("rice", "paddy", "major areas of rice", "major area of rice", "rice belt", "rice area"),
        "geo_agri_wheat" to listOf("wheat", "major areas of wheat", "major area of wheat", "wheat belt", "wheat area"),
        "geo_agri_sugarcane" to listOf("sugarcane", "sugar cane", "sugar"),
        "geo_agri_tea" to listOf("tea"),
        "geo_agri_coffee" to listOf("coffee"),
        "geo_agri_rubber" to listOf("rubber"),
        "geo_agri_cotton" to listOf("cotton"),
        "geo_agri_jute" to listOf("jute"),
        "geo_iron_mayurbhanj" to listOf("mayurbhanj", "mayurbhanj mine", "mayurbhanj iron ore"),
        "geo_iron_durg" to listOf("durg", "durg mine", "durg iron ore"),
        "geo_iron_bailadila" to listOf("bailadila", "bailadella", "bailadila mine"),
        "geo_iron_bellary" to listOf("bellary", "ballari", "bellari", "balari"),
        "geo_iron_kudremukh" to listOf("kudremukh", "kudremuk", "kudremukh mine"),
        "geo_coal_raniganj" to listOf("raniganj", "raniganj coal", "ranigunj"),
        "geo_coal_bokaro" to listOf("bokaro", "bokaro coal"),
        "geo_coal_talcher" to listOf("talcher", "talchir", "talcher coal"),
        "geo_coal_neyveli" to listOf("neyveli", "naiveli", "neyveli coal"),
        "geo_oil_digboi" to listOf("digboi", "digboi oil", "digboi oil field"),
        "geo_oil_naharkatia" to listOf("naharkatia", "naharkatiya", "nahorkatiya"),
        "geo_oil_mumbai_high" to listOf("mumbai high", "bombay high"),
        "geo_oil_bassien" to listOf("bassein", "bassien", "vasai", "bassein oil field"),
        "geo_oil_kalol" to listOf("kalol", "kalol oil field"),
        "geo_oil_ankaleshwar" to listOf("ankleshwar", "ankaleshwar", "ankleshvar"),
        "geo_port_kandla" to listOf("kandla", "deendayal", "deendayal port", "kandla port"),
        "geo_port_marmagao" to listOf("marmagao", "mormugao", "marmagoa"),
        "geo_port_tuticorin" to listOf("tuticorin", "thoothukudi", "tuticorn"),
        "geo_port_kochchi" to listOf("kochi", "cochin", "kochchi"),
        "geo_port_haldia" to listOf("haldia", "kolkata", "calcutta"),
        "geo_port_mumbai" to listOf("mumbai", "bombay"),
        "geo_port_chennai" to listOf("chennai", "madras"),
        "geo_port_vishakhapatnam" to listOf("vishakhapatnam", "visakhapatnam", "vizag"),
        "geo_port_new_mangalore" to listOf("new mangalore", "mangalore", "mangaluru"),
        "geo_port_paradwip" to listOf("paradwip", "paradip", "paradeep"),
        "geo_air_amritsar" to listOf("amritsar", "raja sansi", "sri guru ram dass jee", "sri guru ram das jee"),
        "geo_air_delhi" to listOf("delhi", "new delhi", "indira gandhi", "indira gandhi international", "igi"),
        "geo_air_mumbai" to listOf("mumbai", "chhatrapati shivaji", "chhatrapati shivaji maharaj", "bombay"),
        "geo_air_chennai" to listOf("chennai", "meenam bakkam", "meenambakkam", "madras"),
        "geo_air_kolkata" to listOf("kolkata", "netaji subhash chandra bose", "netaji", "dum dum", "calcutta"),
        "geo_air_hyderabad" to listOf("hyderabad", "rajiv gandhi", "rajiv gandhi international", "shamshabad")
    )

    fun isMatch(rawInput: String, point: MapPoint): Boolean {
        val input = normalize(rawInput)
        if (input.length < 2) return false

        val candidates = buildCandidates(point)
        if (candidates.any { it == input }) return true

        // Allow minor typo tolerance (edit distance <= 1 for 5..8 chars, <= 2 for >= 9 chars)
        val maxDist = when {
            input.length >= 9 -> 2
            input.length >= 5 -> 1
            else -> 0
        }
        if (maxDist > 0 && candidates.any { cand ->
                cand.length >= 5 && kotlin.math.abs(cand.length - input.length) <= maxDist &&
                    levenshtein(input, cand) <= maxDist
            }
        ) {
            return true
        }

        // Accept if user entered a meaningful multi-word phrase containing an exact alias (e.g. "it is black soil")
        if (point.interactionMode != InteractionMode.PIN_DROP &&
            candidates.any { cand -> cand.length >= 4 && input.split(" ").contains(cand) && input.length <= cand.length + 14 }
        ) {
            return true
        }
        return false
    }

    /** Helpful non-spoiling Practice hint for Identification questions. */
    fun hintText(point: MapPoint): String {
        val firstLetter = point.shortName.firstOrNull()?.uppercaseChar()?.toString() ?: ""
        return when {
            point.subGroup == "Major Soil Types" -> "Hint: Starts with '$firstLetter' • Soil type found in shaded belt"
            point.subGroup == "Major Crop Areas" -> "Hint: Starts with '$firstLetter' • Major food crop belt"
            point.subGroup == "Major Producer States" -> "Hint: Starts with '$firstLetter' • Major crop grown in ${point.state}"
            point.subGroup == "Iron Ore Mines" -> "Hint: Starts with '$firstLetter' • Iron ore mine in ${point.state}"
            point.subGroup == "Coal Mines" -> "Hint: Starts with '$firstLetter' • Coal mine in ${point.state}"
            point.subGroup == "Oil Fields" -> "Hint: Starts with '$firstLetter' • Oil field in ${point.state}"
            else -> "Hint: Starts with '$firstLetter' • Located in ${point.state}"
        }
    }

    /** Clear short question prompt shown above the map during Identification questions. */
    fun promptTitle(point: MapPoint): String = when {
        point.subGroup == "Major Soil Types" -> "Identify this shaded soil type"
        point.subGroup == "Major Crop Areas" -> "Identify this major crop belt"
        point.subGroup == "Major Producer States" -> "Which crop is majorly produced here?"
        point.subGroup == "Iron Ore Mines" -> "Identify this Iron Ore Mine"
        point.subGroup == "Coal Mines" -> "Identify this Coal Mine"
        point.subGroup == "Oil Fields" -> "Identify this Oil Field"
        point.subGroup == "Congress Sessions" -> "Identify this INC Session"
        point.subGroup == "Satyagraha Movements" -> "Identify this Satyagraha centre"
        point.subGroup == "Jallianwala Bagh" -> "Identify this historic site"
        point.subGroup == "Dandi March" -> "Identify this coastal march site"
        point.subGroup == "Major Dams" -> "Identify this Dam"
        point.subGroup == "Thermal Power Plants" -> "Identify this Thermal Plant"
        point.subGroup == "Nuclear Power Plants" -> "Identify this Nuclear Plant"
        point.subGroup == "Cotton Textile Industries" -> "Identify this Cotton Textile centre"
        point.subGroup == "Iron and Steel Plants" -> "Identify this Steel Plant"
        point.subGroup == "Software Technology Parks" -> "Identify this Software Tech Park"
        point.subGroup == "Major Sea Ports" -> "Identify this Sea Port"
        point.subGroup == "International Airports" -> "Identify this International Airport"
        else -> "Identify the marked location"
    }

    fun placeholderText(point: MapPoint): String = when {
        point.subGroup == "Major Soil Types" -> "e.g., Black Soil, Alluvial…"
        point.subGroup == "Major Crop Areas" -> "e.g., Rice or Wheat"
        point.subGroup == "Major Producer States" -> "e.g., Tea, Coffee, Cotton…"
        else -> "Type the name here…"
    }

    private fun buildCandidates(point: MapPoint): Set<String> {
        val out = mutableSetOf<String>()
        out.add(normalize(point.name))
        out.add(normalize(point.shortName))
        // Add text inside parentheses if present (e.g., Ballari, Amritsar)
        val paren = Regex("\\(([^)]+)\\)").find(point.name)?.groupValues?.getOrNull(1)
        if (!paren.isNullOrBlank() && !paren.contains("19") && !paren.contains("major", ignoreCase = true) && !paren.contains("sep", ignoreCase = true) && !paren.contains("dec", ignoreCase = true)) {
            out.add(normalize(paren))
        }
        ALT_ALIASES[point.id]?.forEach { out.add(normalize(it)) }
        out.removeAll { it.isBlank() }
        return out
    }

    private fun normalize(raw: String): String =
        raw.lowercase()
            .replace("&", " and ")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            for (j in 0..b.length) prev[j] = curr[j]
        }
        return prev[b.length]
    }
}
