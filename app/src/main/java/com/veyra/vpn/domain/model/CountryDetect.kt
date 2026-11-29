package com.veyra.vpn.domain.model

/**
 * Detects the country of a server from its display name (providers encode the country in
 * the remark, e.g. "SWEDEN-Taha 4.88TB"). Pure: no network, no guessing beyond keywords.
 * When nothing matches, the server stays "ZZ / Other" and the globe shows no pin.
 */
object CountryDetect {

    data class Country(val code: String, val name: String, val lat: Double, val lon: Double)

    private val COUNTRIES = listOf(
        Country("SE", "Sweden", 60.1, 15.0),
        Country("NL", "Netherlands", 52.2, 5.3),
        Country("DE", "Germany", 51.1, 10.4),
        Country("FI", "Finland", 62.0, 26.0),
        Country("FR", "France", 46.6, 2.4),
        Country("GB", "United Kingdom", 54.0, -2.4),
        Country("US", "United States", 39.8, -98.6),
        Country("CA", "Canada", 56.1, -106.3),
        Country("TR", "Türkiye", 39.0, 35.2),
        Country("AE", "United Arab Emirates", 24.0, 54.0),
        Country("JP", "Japan", 36.2, 138.3),
        Country("SG", "Singapore", 1.35, 103.8),
        Country("RU", "Russia", 56.0, 38.0),
        Country("CH", "Switzerland", 46.8, 8.2),
        Country("RO", "Romania", 45.9, 25.0),
        Country("PL", "Poland", 52.0, 19.0),
        Country("UA", "Ukraine", 49.0, 32.0),
        Country("AM", "Armenia", 40.1, 45.0),
        Country("GE", "Georgia", 42.2, 43.5),
        Country("AZ", "Azerbaijan", 40.3, 47.5),
        Country("IR", "Iran", 32.4, 53.7),
        Country("ES", "Spain", 40.2, -3.7),
        Country("IT", "Italy", 42.8, 12.6),
        Country("AT", "Austria", 47.6, 14.1),
        Country("BR", "Brazil", -10.8, -52.9),
        Country("IN", "India", 21.1, 78.0),
        Country("HK", "Hong Kong", 22.4, 114.1),
        Country("KR", "South Korea", 36.5, 127.9),
        Country("AU", "Australia", -25.3, 133.8),
        Country("MD", "Moldova", 47.2, 28.5),
        Country("RS", "Serbia", 44.1, 20.9),
        Country("BG", "Bulgaria", 42.7, 25.5),
        Country("HU", "Hungary", 47.2, 19.4),
        Country("CZ", "Czechia", 49.8, 15.5),
        Country("SK", "Slovakia", 48.7, 19.7),
        Country("LT", "Lithuania", 55.2, 23.9),
        Country("LV", "Latvia", 56.9, 24.6),
        Country("EE", "Estonia", 58.6, 25.0),
        Country("MX", "Mexico", 23.6, -102.5),
        Country("IQ", "Iraq", 33.2, 43.7),
    )

    // Keywords tried against the upper-cased server name. Multi-word aliases first.
    private val ALIASES: List<Pair<String, String>> = listOf(
        "SWEDEN" to "SE", "SUECIA" to "SE",
        "NETHERLANDS" to "NL", "HOLLAND" to "NL", "AMSTERDAM" to "NL",
        "GERMANY" to "DE", "DEUTSCH" to "DE", "FRANKFURT" to "DE",
        "FINLAND" to "FI", "HELSINKI" to "FI",
        "FRANCE" to "FR", "PARIS" to "FR",
        "UK" to "GB", "UNITED KINGDOM" to "GB", "ENGLAND" to "GB", "BRITAIN" to "GB", "LONDON" to "GB",
        "USA" to "US", "UNITED STATES" to "US", "AMERICA" to "US", "DALLAS" to "US", "ASHBURN" to "US",
        "CANADA" to "CA", "TORONTO" to "CA", "MONTREAL" to "CA",
        "TURKIYE" to "TR", "TURKEY" to "TR", "ISTANBUL" to "TR",
        "UAE" to "AE", "DUBAI" to "AE", "EMIRATES" to "AE",
        "JAPAN" to "JP", "TOKYO" to "JP",
        "SINGAPORE" to "SG",
        "RUSSIA" to "RU", "MOSCOW" to "RU",
        "SWITZERLAND" to "CH", "ZURICH" to "CH",
        "ROMANIA" to "RO", "BUCHAREST" to "RO",
        "POLAND" to "PL", "WARSAW" to "PL",
        "UKRAINE" to "UA", "KYIV" to "UA",
        "ARMENIA" to "AM", "YEREVAN" to "AM",
        "GEORGIA" to "GE", "TBILISI" to "GE",
        "AZERBAIJAN" to "AZ",
        "IRAN" to "IR", "TEHRAN" to "IR",
        "SPAIN" to "ES", "MADRID" to "ES",
        "ITALY" to "IT", "MILAN" to "IT",
        "AUSTRIA" to "AT", "VIENNA" to "AT",
        "BRAZIL" to "BR",
        "INDIA" to "IN", "MUMBAI" to "IN",
        "HONG KONG" to "HK",
        "KOREA" to "KR", "SEOUL" to "KR",
        "AUSTRALIA" to "AU", "SYDNEY" to "AU",
        "MOLDOVA" to "MD",
        "SERBIA" to "RS",
        "BULGARIA" to "BG",
        "HUNGARY" to "HU", "BUDAPEST" to "HU",
        "CZECH" to "CZ", "PRAGUE" to "CZ",
        "SLOVAKIA" to "SK",
        "LITHUANIA" to "LT", "VILNIUS" to "LT",
        "LATVIA" to "LV", "RIGA" to "LV",
        "ESTONIA" to "EE", "TALLINN" to "EE",
        "MEXICO" to "MX",
        "IRAQ" to "IQ", "BAGHDAD" to "IQ",
    )

    fun fromServerName(name: String): Country? {
        val upper = name.uppercase()
        // Prefer the most specific match: country code tokens like "[SE]" or "SE-" too.
        ALIASES.forEach { (keyword, code) ->
            if (keyword in upper) {
                return COUNTRIES.firstOrNull { it.code == code }
            }
        }
        return null
    }

    fun byCode(code: String): Country? = COUNTRIES.firstOrNull { it.code == code }

    fun countryName(code: String): String = byCode(code)?.name ?: "Other"

    /** 🇸🇪-style flag emoji from a 2-letter ISO code. Empty for unknown ("ZZ"). */
    fun flagEmoji(code: String): String {
        if (code.length != 2 || code == "ZZ" || !code.all { it in 'A'..'Z' }) return ""
        val base = 0x1F1E6 - 'A'.code
        val first = Character.toChars(base + code[0].code)
        val second = Character.toChars(base + code[1].code)
        return String(first) + String(second)
    }
}
