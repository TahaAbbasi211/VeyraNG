package com.veyra.vpn.domain.model

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryResolverTest {

    @Test
    fun `covers all 249 official ISO 3166-1 alpha-2 countries with coordinates and flag`() {
        val official = Locale.getISOCountries().toSet()
        val entries = CountryResolver.allCountries()
        assertEquals(official.size, entries.size)
        assertEquals(official, entries.map { it.code }.toSet())

        official.forEach { iso ->
            val country = CountryResolver.byCode(iso)
            assertNotNull("Missing country for $iso", country)
            assertTrue("Blank English name for $iso", country!!.nameEn.isNotBlank())
            assertTrue("Blank Persian name for $iso", country.nameFa.isNotBlank())
            assertTrue("Invalid lat for $iso: ${country.lat}", country.lat in -90.0..90.0)
            assertTrue("Invalid lon for $iso: ${country.lon}", country.lon in -180.0..180.0)
            val flag = CountryResolver.flagEmoji(iso)
            assertEquals("Expected 4 UTF-16 code units for flag $iso", 4, flag.length)
        }
    }

    @Test
    fun `priority 1 resolves regional indicator flag emoji first`() {
        assertEquals("DE", CountryResolver.resolveCode("🇩🇪 Germany 1"))
        assertEquals("FR", CountryResolver.resolveCode("🇫🇷"))
        assertEquals("NL", CountryResolver.resolveCode("🇳🇱 Fast"))
        assertEquals("TR", CountryResolver.resolveCode("🇹🇷 استانبول"))
        assertEquals("SE", CountryResolver.resolveCode("🇸🇪 Node 1"))
        // Regional flag EU is not an ISO country, so the next valid country flag DE wins.
        assertEquals("DE", CountryResolver.resolveCode("🇪🇺🇩🇪 Europe DE"))
        // Flag emoji takes precedence over conflicting country text.
        assertEquals("JP", CountryResolver.resolveCode("🇯🇵 Germany"))
        // UK unofficial regional indicator maps to GB.
        assertEquals("GB", CountryResolver.resolveCode("\uD83C\uDDFA\uD83C\uDDF0 London"))
    }

    @Test
    fun `priority 2 resolves isolated two-letter ISO tokens`() {
        assertEquals("DE", CountryResolver.resolveCode("DE-01"))
        assertEquals("NL", CountryResolver.resolveCode("[NL] Fast"))
        assertEquals("TR", CountryResolver.resolveCode("(TR) 2"))
        assertEquals("SE", CountryResolver.resolveCode("SE_01"))
        assertEquals("US", CountryResolver.resolveCode("US | West"))
        assertEquals("FR", CountryResolver.resolveCode("FR2"))
        assertEquals("DE", CountryResolver.resolveCode("de-01"))
        assertEquals("SE", CountryResolver.resolveCode("[se]"))
        assertEquals("GB", CountryResolver.resolveCode("UK-01"))
        assertEquals("FI", CountryResolver.resolveCode("EU-FI-01"))
        assertEquals("IT", CountryResolver.resolveCode("[IT] Milan"))
        assertEquals("AT", CountryResolver.resolveCode("AT-01"))
        assertEquals("NO", CountryResolver.resolveCode("NO-02"))
        assertEquals("IN", CountryResolver.resolveCode("IN-01"))
        assertEquals("GB", CountryResolver.resolveCode("GB-01"))
        assertEquals("US", CountryResolver.resolveCode("US Fast"))
        assertEquals("NL", CountryResolver.resolveCode("100GB-NL"))
        assertEquals("NL", CountryResolver.resolveCode("4.88 GB NL"))
        assertEquals("GB", CountryResolver.resolveCode("4.88 GB [GB]"))
    }

    @Test
    fun `avoids false positives on common words, tech abbreviations, units, and substrings`() {
        assertEquals("DE", CountryResolver.resolveCode("Fast in Germany"))
        assertEquals("SE", CountryResolver.resolveCode("Connect to Sweden"))
        assertNull(CountryResolver.resolve("VLESS WS TLS 100 GB"))
        assertEquals("FI", CountryResolver.resolveCode("VLESS WS TLS 100 GB Finland"))
        assertEquals("NL", CountryResolver.resolveCode("SS-2022 Netherlands"))
        assertNull(CountryResolver.resolve("CF-CDN-01"))
        assertEquals("JP", CountryResolver.resolveCode("45 ms Tokyo"))
        assertEquals("DE", CountryResolver.resolveCode("AI ChatGPT Germany"))
        assertEquals("US", CountryResolver.resolveCode("Apple TV US"))
        assertNull(CountryResolver.resolve("My fast server"))
        assertNull(CountryResolver.resolve("No limit VPN"))
        assertNull(CountryResolver.resolve("Server is fast"))
        assertNull(CountryResolver.resolve("join us now"))
        assertNull(CountryResolver.resolve("ALL IN ONE"))
        assertNull(CountryResolver.resolve("Server-NO"))
        assertNull(CountryResolver.resolve("Cloudflare AS13335"))
        assertNull(CountryResolver.resolve("VeyraNG-Test"))
        assertNull(CountryResolver.resolve("Telegram TG Proxy"))
        assertNull(CountryResolver.resolve("Sing-Box SB Node"))
        assertNull(CountryResolver.resolve("Serveur de test"))
        // Substring collisions must never fire across word boundaries.
        assertEquals("UA", CountryResolver.resolveCode("Ukraine-01"))
        assertEquals("RO", CountryResolver.resolveCode("Romania-Fast"))
        assertEquals("SO", CountryResolver.resolveCode("Somalia Node"))
        assertEquals("NG", CountryResolver.resolveCode("Nigeria 1"))
        assertEquals("US", CountryResolver.resolveCode("New Jersey 01"))
        assertNull(CountryResolver.resolve("پروکسی سریع"))
        assertNull(CountryResolver.resolve("ایرانسل پرسرعت"))
        assertEquals("DE", CountryResolver.resolveCode("Irancell-DE"))
    }

    @Test
    fun `priority 3 resolves English, native, Persian names, aliases, and major cities`() {
        assertEquals("SE", CountryResolver.resolveCode("SWEDEN-Taha 4.88TB"))
        assertEquals("SE", CountryResolver.resolveCode("SWEDEN-Taha|📊4.88TB"))
        assertEquals("DE", CountryResolver.resolveCode("Deutschland-01"))
        assertEquals("DE", CountryResolver.resolveCode("آلمان ۱"))
        assertEquals("DE", CountryResolver.resolveCode("المان-2"))
        assertEquals("DE", CountryResolver.resolveCode("سرور آلمان"))
        assertEquals("DE", CountryResolver.resolveCode("فرانکفورت 01"))
        assertEquals("DE", CountryResolver.resolveCode("VIPآلمان"))
        assertEquals("NL", CountryResolver.resolveCode("Holland Edge"))
        assertEquals("NL", CountryResolver.resolveCode("هلند سریع"))
        assertEquals("NL", CountryResolver.resolveCode("آمستردام"))
        assertEquals("AE", CountryResolver.resolveCode("UAE Fast"))
        assertEquals("AE", CountryResolver.resolveCode("امارات"))
        assertEquals("AE", CountryResolver.resolveCode("دبی 01"))
        assertEquals("AE", CountryResolver.resolveCode("دوبی"))
        assertEquals("GB", CountryResolver.resolveCode("UK Fast"))
        assertEquals("GB", CountryResolver.resolveCode("Britain"))
        assertEquals("GB", CountryResolver.resolveCode("انگلیس"))
        assertEquals("GB", CountryResolver.resolveCode("انگلستان"))
        assertEquals("GB", CountryResolver.resolveCode("لندن"))
        assertEquals("TR", CountryResolver.resolveCode("Türkiye 1"))
        assertEquals("TR", CountryResolver.resolveCode("ترکیه-۱"))
        assertEquals("TR", CountryResolver.resolveCode("استانبول"))
        assertEquals("US", CountryResolver.resolveCode("آمریکا"))
        assertEquals("US", CountryResolver.resolveCode("امریکا"))
        assertEquals("US", CountryResolver.resolveCode("لس‌آنجلس"))
        assertEquals("US", CountryResolver.resolveCode("New-York-02"))
        assertEquals("FI", CountryResolver.resolveCode("فنلاند"))
        assertEquals("FR", CountryResolver.resolveCode("فرانسه"))
        assertEquals("CH", CountryResolver.resolveCode("سوئیس"))
        assertEquals("CH", CountryResolver.resolveCode("سوییس"))
        assertEquals("CA", CountryResolver.resolveCode("کانادا"))
        assertEquals("JP", CountryResolver.resolveCode("ژاپن"))
        assertEquals("SG", CountryResolver.resolveCode("سنگاپور"))
        assertEquals("PL", CountryResolver.resolveCode("لهستان"))
        assertEquals("NO", CountryResolver.resolveCode("نروژ"))
        assertEquals("KR", CountryResolver.resolveCode("کره جنوبی"))
        assertEquals("AU", CountryResolver.resolveCode("استرالیا"))
        assertEquals("BR", CountryResolver.resolveCode("برزیل"))
        assertEquals("IN", CountryResolver.resolveCode("هند"))
        // Arabic Yeh / Kaf normalization
        assertEquals("TR", CountryResolver.resolveCode("تركيه"))
        assertEquals("US", CountryResolver.resolveCode("آمريكا"))
        assertEquals("CA", CountryResolver.resolveCode("كانادا"))
        assertEquals("PK", CountryResolver.resolveCode("پاكستان"))
        // Longer multi-word names beat shorter sub-names
        assertEquals("PG", CountryResolver.resolveCode("Papua New Guinea"))
        assertEquals("DO", CountryResolver.resolveCode("Dominican Republic"))
        assertEquals("SS", CountryResolver.resolveCode("South Sudan"))
    }

    @Test
    fun `priority 4 returns null and ZZ for unknown or empty remarks`() {
        listOf("", "   ", "node-17", "V2Ray-VIP-01", "🚀 Fast Server", "100 GB Unlimited").forEach { name ->
            assertNull("Expected null for '$name'", CountryResolver.resolve(name))
            assertEquals(CountryResolver.UNKNOWN_CODE, CountryResolver.resolveCode(name))
        }
    }

    @Test
    fun `effectiveCode recovers previously stored ZZ entries`() {
        assertEquals("DE", CountryResolver.effectiveCode("ZZ", "🇩🇪 Berlin"))
        assertEquals("DE", CountryResolver.effectiveCode("ZZ", "آلمان ۱"))
        assertEquals("NL", CountryResolver.effectiveCode("NL", "node-1"))
        assertEquals("NL", CountryResolver.effectiveCode("nl", "node-1"))
        assertEquals(CountryResolver.UNKNOWN_CODE, CountryResolver.effectiveCode("", "node-1"))
        assertEquals(CountryResolver.UNKNOWN_CODE, CountryResolver.effectiveCode(null, "node-1"))
    }

    @Test
    fun `flagEmoji and displayName behave safely for valid and invalid codes`() {
        assertEquals("\uD83C\uDDF8\uD83C\uDDEA", CountryResolver.flagEmoji("SE"))
        assertEquals("\uD83C\uDDE9\uD83C\uDDEA", CountryResolver.flagEmoji("de"))
        assertEquals("", CountryResolver.flagEmoji("ZZ"))
        assertEquals("", CountryResolver.flagEmoji("XX"))
        assertEquals("", CountryResolver.flagEmoji("s1"))
        assertEquals("", CountryResolver.flagEmoji(null))

        assertEquals("Germany", CountryResolver.displayName("DE", persian = false))
        assertEquals("آلمان", CountryResolver.displayName("DE", persian = true))
        assertNull(CountryResolver.displayName("ZZ", persian = true))

        assertTrue(CountryResolver.matchesQuery("DE", "آلمان"))
        assertTrue(CountryResolver.matchesQuery("DE", "germany"))
        assertTrue(CountryResolver.matchesQuery("DE", "de"))
        assertFalse(CountryResolver.matchesQuery("ZZ", "de"))
    }

    @Test
    fun `numbered iso codes and full country names resolve while prose and units stay guarded`() {
        assertEquals("BE", CountryResolver.resolveCode("BE 1"))
        assertEquals("IT", CountryResolver.resolveCode("IT 2"))
        assertEquals("AT", CountryResolver.resolveCode("AT 01"))
        assertEquals("NO", CountryResolver.resolveCode("NO 3 | Fast"))
        assertEquals("TR", CountryResolver.resolveCode("Turkey 1"))
        assertEquals("AL", CountryResolver.resolveCode("Albania 2"))
        assertEquals("AZ", CountryResolver.resolveCode("Azerbaijan 1"))
        assertEquals("BG", CountryResolver.resolveCode("Bulgaria 1"))
        assertEquals("AE", CountryResolver.resolveCode("UAE 1"))
        assertEquals("GB", CountryResolver.resolveCode("UK 1"))

        assertNull(CountryResolver.resolve("In 2 hours"))
        assertNull(CountryResolver.resolve("AT 5pm"))
        assertNull(CountryResolver.resolve("IN 100GB"))
    }

    @Test
    fun `stripLeadingFlagEmoji removes flag prefix cleanly without emptying flag-only names`() {
        assertEquals("Turkey 1", CountryResolver.stripLeadingFlagEmoji("🇹🇷 Turkey 1"))
        assertEquals("Berlin", CountryResolver.stripLeadingFlagEmoji("🇩🇪 - Berlin"))
        assertEquals("Netherlands 1", CountryResolver.stripLeadingFlagEmoji("Netherlands 1"))
        assertEquals("🇫🇷", CountryResolver.stripLeadingFlagEmoji("🇫🇷"))
        assertEquals("", CountryResolver.stripLeadingFlagEmoji("   "))
    }
}
