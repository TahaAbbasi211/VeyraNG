package com.veyra.vpn.domain.model

/**
 * Compatibility facade over [CountryResolver]. Kept so existing callers and tests referencing
 * `CountryDetect` continue to work without duplicating country tables or detection rules.
 */
object CountryDetect {

    data class Country(val code: String, val name: String, val lat: Double, val lon: Double)

    private fun CountryResolver.Country.toLegacy(): Country =
        Country(code = code, name = nameEn, lat = lat, lon = lon)

    fun fromServerName(name: String): Country? =
        CountryResolver.resolve(name)?.toLegacy()

    fun byCode(code: String): Country? =
        CountryResolver.byCode(code)?.toLegacy()

    fun countryName(code: String): String =
        CountryResolver.byCode(code)?.nameEn ?: "Other"

    /** Regional-indicator flag emoji from a 2-letter ISO code. Empty for unknown ("ZZ"). */
    fun flagEmoji(code: String): String = CountryResolver.flagEmoji(code)
}
