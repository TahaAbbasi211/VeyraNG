package com.veyra.vpn.domain.model

import java.text.Normalizer
import java.util.Locale

/**
 * Pure, offline, deterministic country resolver for V2Ray/Xray server names.
 *
 * Resolution priority:
 * 1. Flag emoji in the server name / remark (Unicode regional indicator pairs)
 * 2. Two-letter ISO 3166-1 alpha-2 code as a separate token (avoiding normal words, VPN terms, and units)
 * 3. Country name in English or Persian, aliases/abbreviations, and common VPN datacenter cities
 * 4. Unknown ([UNKNOWN_CODE] / null), never guessing blindly and never crashing
 */
object CountryResolver {

    const val UNKNOWN_CODE = "ZZ"

    data class Country(
        val code: String,
        val nameEn: String,
        val nameFa: String,
        val lat: Double,
        val lon: Double,
    ) {
        val name: String get() = nameEn
    }

    private data class KeywordEntry(
        val normalizedKeyword: String,
        val code: String,
        val isPersian: Boolean,
    )

    private const val RI_START = 0x1F1E6
    private const val RI_END = 0x1F1FF
    private const val BLACK_FLAG = 0x1F3F4
    private const val TAG_BASE = 0xE0000

    private val BY_CODE: Map<String, Country> = IsoCountries.ALL.associateBy { it.code }

    private val LATIN_TOKEN_REGEX = Regex("[A-Za-z]+")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val PERSIAN_DIACRITICS_REGEX = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
    private val COMBINING_MARKS_REGEX = Regex("\\p{Mn}+")

    private val STRONG_DELIMS = charArrayOf('-', '_', '|', '/')
    private val OPEN_BRACKETS = mapOf('[' to ']', '(' to ')', '{' to '}', '<' to '>')

    /**
     * Two-letter codes skipped in Priority 2 because they frequently collide with VPN protocols,
     * transports, CDN providers, units, or common tech abbreviations.
     * These countries still resolve via flag emoji (Priority 1) or full country name (Priority 3).
     */
    private val BLOCKED_TECH_TOKENS = setOf(
        "AD", "AI", "AS", "CC", "CD", "CF", "CM", "DJ", "DM", "FM",
        "GG", "IM", "IO", "KG", "KM", "LA", "MG", "MM", "MS", "NA",
        "NG", "PM", "PR", "RE", "SB", "SH", "SS", "TG", "TK", "TV",
        "WS",
    )

    /**
     * Two-letter codes whose spelling matches common English/Latin short words.
     * Accepted in Priority 2 only when uppercase AND clearly marked as a server code
     * (bracketed like `[IT]`, followed by digits like `AT1`/`IN-01`, or leading like `NO - Oslo`).
     */
    private val AMBIGUOUS_WORD_CODES = setOf(
        "AG", "AM", "AT", "AX", "BE", "BY", "CO", "DO", "ER", "ET",
        "HR", "ID", "IN", "IS", "IT", "MA", "ME", "MO", "MY", "NO",
        "PA", "SI", "SO", "ST", "TH", "TO",
    )

    /**
     * Valid uppercase ISO tokens (`US`, `GB`, `UK`) whose lowercase forms (`us`, `gb`, `uk`) are
     * common words or units (`100 GB`).
     */
    private val UNIT_AFTER_SPACE_CODES = setOf("GB", "TH", "ST", "AM", "HR", "MO", "MS")

    private val ALIAS_PAIRS: List<Pair<String, String>> = listOf(
        // Sweden
        "sverige" to "SE", "suecia" to "SE", "stockholm" to "SE",
        "سوئد" to "SE", "استکهلم" to "SE",
        // Netherlands
        "holland" to "NL", "nederland" to "NL", "amsterdam" to "NL", "rotterdam" to "NL",
        "eindhoven" to "NL", "the hague" to "NL", "naaldwijk" to "NL",
        "هلند" to "NL", "آمستردام" to "NL", "روتردام" to "NL",
        // Germany
        "deutschland" to "DE", "deutsch" to "DE", "alemania" to "DE", "allemagne" to "DE",
        "frankfurt" to "DE", "falkenstein" to "DE", "nuremberg" to "DE", "nuernberg" to "DE",
        "munich" to "DE", "muenchen" to "DE", "berlin" to "DE", "dusseldorf" to "DE",
        "duesseldorf" to "DE", "hamburg" to "DE", "cologne" to "DE", "stuttgart" to "DE",
        "آلمان" to "DE", "المان" to "DE", "ژرمنی" to "DE", "فرانکفورت" to "DE",
        "مونیخ" to "DE", "برلین" to "DE", "نورنبرگ" to "DE", "فالکنشتاین" to "DE",
        "هامبورگ" to "DE", "دوسلدورف" to "DE",
        // United Kingdom
        "great britain" to "GB", "britain" to "GB", "england" to "GB", "scotland" to "GB",
        "wales" to "GB", "uk" to "GB", "london" to "GB", "manchester" to "GB",
        "coventry" to "GB", "birmingham" to "GB", "edinburgh" to "GB", "glasgow" to "GB",
        "بریتانیا" to "GB", "انگلیس" to "GB", "انگلستان" to "GB", "لندن" to "GB", "منچستر" to "GB",
        // United States
        "usa" to "US", "america" to "US", "new york" to "US", "nyc" to "US",
        "los angeles" to "US", "san jose" to "US", "san francisco" to "US",
        "silicon valley" to "US", "dallas" to "US", "ashburn" to "US", "chicago" to "US",
        "miami" to "US", "seattle" to "US", "atlanta" to "US", "phoenix" to "US",
        "newark" to "US", "new jersey" to "US", "buffalo" to "US", "las vegas" to "US",
        "denver" to "US", "houston" to "US", "boston" to "US", "virginia" to "US",
        "oregon" to "US", "washington dc" to "US", "kansas city" to "US",
        "آمریکا" to "US", "امریکا" to "US", "نیویورک" to "US", "لس آنجلس" to "US",
        "سان فرانسیسکو" to "US", "سن خوزه" to "US", "شیکاگو" to "US", "دالاس" to "US",
        "میامی" to "US", "سیاتل" to "US", "اشبرن" to "US", "نیوجرسی" to "US", "آتلانتا" to "US",
        // France
        "frankreich" to "FR", "paris" to "FR", "marseille" to "FR", "gravelines" to "FR",
        "roubaix" to "FR", "strasbourg" to "FR", "lyon" to "FR",
        "فرانسه" to "FR", "پاریس" to "FR", "مارسی" to "FR",
        // Finland
        "suomi" to "FI", "helsinki" to "FI", "tuusula" to "FI", "espoo" to "FI",
        "فنلاند" to "FI", "هلسینکی" to "FI",
        // Switzerland
        "schweiz" to "CH", "suisse" to "CH", "zurich" to "CH", "zuerich" to "CH",
        "geneva" to "CH", "basel" to "CH", "bern" to "CH", "lugano" to "CH",
        "سوئیس" to "CH", "سوییس" to "CH", "زوریخ" to "CH", "ژنو" to "CH",
        // Türkiye
        "turkey" to "TR", "istanbul" to "TR", "ankara" to "TR", "izmir" to "TR",
        "bursa" to "TR", "antalya" to "TR",
        "ترکیه" to "TR", "استانبول" to "TR", "آنکارا" to "TR", "ازمیر" to "TR",
        // UAE
        "uae" to "AE", "emirates" to "AE", "dubai" to "AE", "abu dhabi" to "AE",
        "sharjah" to "AE", "fujairah" to "AE",
        "امارات" to "AE", "دبی" to "AE", "دوبی" to "AE", "ابوظبی" to "AE",
        // Canada
        "toronto" to "CA", "montreal" to "CA", "vancouver" to "CA", "ottawa" to "CA",
        "calgary" to "CA", "beauharnois" to "CA",
        "کانادا" to "CA", "تورنتو" to "CA", "مونترال" to "CA", "ونکوور" to "CA",
        // Japan
        "nippon" to "JP", "tokyo" to "JP", "osaka" to "JP", "yokohama" to "JP", "fukuoka" to "JP",
        "ژاپن" to "JP", "توکیو" to "JP", "اوساکا" to "JP",
        // Singapore
        "jurong" to "SG", "سنگاپور" to "SG",
        // Hong Kong & Taiwan & Macao
        "hongkong" to "HK", "هنگ کنگ" to "HK",
        "taipei" to "TW", "taichung" to "TW", "kaohsiung" to "TW", "تایوان" to "TW", "تایپه" to "TW",
        "macau" to "MO", "ماکائو" to "MO",
        // South Korea
        "korea" to "KR", "seoul" to "KR", "busan" to "KR", "chuncheon" to "KR",
        "کره جنوبی" to "KR", "سئول" to "KR",
        // Australia & New Zealand
        "sydney" to "AU", "melbourne" to "AU", "brisbane" to "AU", "perth" to "AU", "adelaide" to "AU",
        "استرالیا" to "AU", "سیدنی" to "AU", "ملبورن" to "AU",
        "auckland" to "NZ", "wellington" to "NZ", "christchurch" to "NZ",
        "نیوزیلند" to "NZ", "نیوزلند" to "NZ", "اوکلند" to "NZ",
        // Russia & Ukraine & Belarus
        "russian federation" to "RU", "moscow" to "RU", "moskva" to "RU",
        "saint petersburg" to "RU", "st petersburg" to "RU", "novosibirsk" to "RU", "kazan" to "RU",
        "روسیه" to "RU", "مسکو" to "RU", "سن پترزبورگ" to "RU",
        "kyiv" to "UA", "kiev" to "UA", "kharkiv" to "UA", "odessa" to "UA", "lviv" to "UA",
        "اوکراین" to "UA", "کیف" to "UA",
        "minsk" to "BY", "بلاروس" to "BY",
        // Central & Eastern Europe
        "polska" to "PL", "warsaw" to "PL", "warszawa" to "PL", "krakow" to "PL", "gdansk" to "PL",
        "لهستان" to "PL", "ورشو" to "PL",
        "bucharest" to "RO", "bucuresti" to "RO", "cluj" to "RO", "رومانی" to "RO", "بخارست" to "RO",
        "osterreich" to "AT", "oesterreich" to "AT", "vienna" to "AT", "wien" to "AT",
        "اتریش" to "AT", "وین" to "AT",
        "italia" to "IT", "milan" to "IT", "milano" to "IT", "rome" to "IT", "roma" to "IT",
        "palermo" to "IT", "turin" to "IT", "ایتالیا" to "IT", "میلان" to "IT",
        "espana" to "ES", "madrid" to "ES", "barcelona" to "ES", "valencia" to "ES",
        "اسپانیا" to "ES", "مادرید" to "ES", "بارسلونا" to "ES", "بارسلون" to "ES",
        "lisbon" to "PT", "lisboa" to "PT", "porto" to "PT", "پرتغال" to "PT", "لیسبون" to "PT",
        "belgie" to "BE", "belgique" to "BE", "brussels" to "BE", "antwerp" to "BE",
        "بلژیک" to "BE", "بروکسل" to "BE",
        "danmark" to "DK", "copenhagen" to "DK", "kobenhavn" to "DK", "دانمارک" to "DK", "کپنهاگ" to "DK",
        "norge" to "NO", "oslo" to "NO", "bergen" to "NO", "نروژ" to "NO", "اسلو" to "NO",
        "dublin" to "IE", "cork" to "IE", "ایرلند" to "IE", "دوبلین" to "IE",
        "hellas" to "GR", "athens" to "GR", "thessaloniki" to "GR", "یونان" to "GR", "آتن" to "GR",
        "czech republic" to "CZ", "czech" to "CZ", "prague" to "CZ", "praha" to "CZ",
        "چک" to "CZ", "پراگ" to "CZ",
        "bratislava" to "SK", "اسلواکی" to "SK",
        "magyarorszag" to "HU", "budapest" to "HU", "مجارستان" to "HU", "بوداپست" to "HU",
        "sofia" to "BG", "بلغارستان" to "BG", "صوفیه" to "BG",
        "belgrade" to "RS", "beograd" to "RS", "صربستان" to "RS", "بلگراد" to "RS",
        "zagreb" to "HR", "کرواسی" to "HR",
        "ljubljana" to "SI", "اسلوونی" to "SI",
        "vilnius" to "LT", "siauliai" to "LT", "لیتوانی" to "LT",
        "riga" to "LV", "لتونی" to "LV",
        "tallinn" to "EE", "استونی" to "EE",
        "chisinau" to "MD", "مولداوی" to "MD",
        "nicosia" to "CY", "limassol" to "CY", "قبرس" to "CY",
        "valletta" to "MT", "مالت" to "MT",
        "reykjavik" to "IS", "ایسلند" to "IS",
        "tirana" to "AL", "آلبانی" to "AL",
        "bosnia" to "BA", "sarajevo" to "BA",
        "macedonia" to "MK", "skopje" to "MK",
        "podgorica" to "ME",
        // Caucasus & Middle East
        "yerevan" to "AM", "ارمنستان" to "AM", "ایروان" to "AM",
        "tbilisi" to "GE", "گرجستان" to "GE", "تفلیس" to "GE",
        "baku" to "AZ", "آذربایجان" to "AZ", "باکو" to "AZ",
        "tehran" to "IR", "shiraz" to "IR", "mashhad" to "IR", "isfahan" to "IR",
        "tabriz" to "IR", "karaj" to "IR", "ایران" to "IR", "تهران" to "IR",
        "baghdad" to "IQ", "erbil" to "IQ", "basra" to "IQ", "عراق" to "IQ", "بغداد" to "IQ", "اربیل" to "IQ",
        "ksa" to "SA", "riyadh" to "SA", "jeddah" to "SA", "dammam" to "SA",
        "عربستان" to "SA", "ریاض" to "SA", "جده" to "SA",
        "doha" to "QA", "قطر" to "QA", "دوحه" to "QA",
        "kuwait city" to "KW", "کویت" to "KW",
        "muscat" to "OM", "عمان" to "OM", "مسقط" to "OM",
        "manama" to "BH", "بحرین" to "BH", "منامه" to "BH",
        "amman" to "JO", "اردن" to "JO",
        "beirut" to "LB", "لبنان" to "LB",
        "tel aviv" to "IL", "jerusalem" to "IL", "haifa" to "IL", "اسرائیل" to "IL", "تل آویو" to "IL",
        "cairo" to "EG", "alexandria" to "EG", "مصر" to "EG", "قاهره" to "EG",
        // South & Southeast & Central Asia
        "mumbai" to "IN", "bangalore" to "IN", "bengaluru" to "IN", "new delhi" to "IN",
        "delhi" to "IN", "chennai" to "IN", "hyderabad" to "IN", "pune" to "IN",
        "هند" to "IN", "هندوستان" to "IN", "بمبئی" to "IN", "دهلی" to "IN", "بنگلور" to "IN",
        "karachi" to "PK", "lahore" to "PK", "islamabad" to "PK",
        "پاکستان" to "PK", "کراچی" to "PK", "لاهور" to "PK", "اسلام آباد" to "PK",
        "dhaka" to "BD", "بنگلادش" to "BD",
        "viet nam" to "VN", "ho chi minh" to "VN", "hanoi" to "VN", "ویتنام" to "VN", "هانوی" to "VN",
        "bangkok" to "TH", "تایلند" to "TH", "بانکوک" to "TH",
        "kuala lumpur" to "MY", "مالزی" to "MY", "کوالالامپور" to "MY",
        "jakarta" to "ID", "bali" to "ID", "اندونزی" to "ID", "جاکارتا" to "ID",
        "manila" to "PH", "فیلیپین" to "PH", "مانیل" to "PH",
        "almaty" to "KZ", "astana" to "KZ", "قزاقستان" to "KZ", "آلماتی" to "KZ",
        "tashkent" to "UZ", "ازبکستان" to "UZ", "تاشکند" to "UZ",
        "beijing" to "CN", "shanghai" to "CN", "shenzhen" to "CN", "guangzhou" to "CN", "چین" to "CN",
        // Africa & Americas
        "johannesburg" to "ZA", "cape town" to "ZA", "capetown" to "ZA", "آفریقای جنوبی" to "ZA", "ژوهانسبورگ" to "ZA",
        "casablanca" to "MA", "rabat" to "MA", "مراکش" to "MA",
        "tunis" to "TN", "تونس" to "TN",
        "nairobi" to "KE", "کنیا" to "KE",
        "lagos" to "NG", "نیجریه" to "NG",
        "brasil" to "BR", "sao paulo" to "BR", "rio de janeiro" to "BR", "برزیل" to "BR", "سائوپائولو" to "BR",
        "mexico city" to "MX", "queretaro" to "MX", "مکزیک" to "MX",
        "buenos aires" to "AR", "آرژانتین" to "AR",
        "santiago" to "CL", "شیلی" to "CL",
        "bogota" to "CO", "کلمبیا" to "CO",
        "lima" to "PE", "پرو" to "PE",
        "us virgin islands" to "VI",
    )

    private val KEYWORDS: List<KeywordEntry> = buildKeywords()

    private fun buildKeywords(): List<KeywordEntry> {
        val entries = ArrayList<KeywordEntry>(IsoCountries.ALL.size * 2 + ALIAS_PAIRS.size)
        IsoCountries.ALL.forEach { country ->
            val normEn = normalizeLatin(country.nameEn)
            if (normEn.isNotBlank()) entries += KeywordEntry(normEn, country.code, isPersian = false)
            val normFa = normalizePersian(country.nameFa)
            if (normFa.isNotBlank()) entries += KeywordEntry(normFa, country.code, isPersian = true)
        }
        ALIAS_PAIRS.forEach { (raw, code) ->
            val persian = raw.any { isPersianOrArabicLetter(it) }
            val normalized = if (persian) normalizePersian(raw) else normalizeLatin(raw)
            if (normalized.isNotBlank()) {
                entries += KeywordEntry(normalized, code, isPersian = persian)
            }
        }
        return entries
            .distinctBy { Triple(it.normalizedKeyword, it.code, it.isPersian) }
            .sortedByDescending { it.normalizedKeyword.length }
    }

    fun allCountries(): List<Country> = IsoCountries.ALL

    fun byCode(code: String?): Country? {
        val normalized = code?.trim()?.uppercase(Locale.ROOT) ?: return null
        if (normalized.length != 2) return null
        return BY_CODE[normalized]
    }

    /**
     * Resolves the country of a server strictly offline using the 4-tier priority order.
     * Returns null when the server name/remark does not reliably identify any country.
     */
    fun resolve(serverName: String): Country? {
        if (serverName.isBlank()) return null
        resolveFlagEmoji(serverName)?.let { return it }
        resolveIsoToken(serverName)?.let { return it }
        resolveKeyword(serverName)?.let { return it }
        return null
    }

    fun resolveCode(serverName: String): String = resolve(serverName)?.code ?: UNKNOWN_CODE

    /**
     * Returns [storedCode] when it is already a valid known ISO country code; otherwise
     * re-evaluates [serverName] so previously stored `"ZZ"` entries recover automatically.
     */
    fun effectiveCode(storedCode: String?, serverName: String): String {
        byCode(storedCode)?.let { return it.code }
        return resolveCode(serverName)
    }

    /** Generates a Regional Indicator flag emoji for valid ISO codes, or `""` for unknown (`"ZZ"`). */
    fun flagEmoji(code: String?): String {
        val country = byCode(code) ?: return ""
        val first = Character.toChars(RI_START + (country.code[0] - 'A'))
        val second = Character.toChars(RI_START + (country.code[1] - 'A'))
        return String(first) + String(second)
    }

    fun displayName(code: String?, persian: Boolean): String? {
        val country = byCode(code) ?: return null
        return if (persian) country.nameFa else country.nameEn
    }

    /**
     * Strips leading flag emoji(s) (and immediate separator/spaces after them) for clean display
     * next to a dedicated visual flag badge. Falls back to the trimmed original if nothing remains.
     */
    fun stripLeadingFlagEmoji(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return trimmed
        var i = 0
        var strippedAny = false
        while (i < trimmed.length) {
            val cp = Character.codePointAt(trimmed, i)
            val cpLen = Character.charCount(cp)
            if (cp in RI_START..RI_END) {
                val nextIdx = i + cpLen
                if (nextIdx < trimmed.length) {
                    val cp2 = Character.codePointAt(trimmed, nextIdx)
                    if (cp2 in RI_START..RI_END) {
                        i = nextIdx + Character.charCount(cp2)
                        strippedAny = true
                        while (i < trimmed.length && trimmed[i].isWhitespace()) i++
                        continue
                    }
                }
                break
            } else if (cp == BLACK_FLAG) {
                var j = i + cpLen
                var sawTag = false
                while (j < trimmed.length) {
                    val tCp = Character.codePointAt(trimmed, j)
                    val tLen = Character.charCount(tCp)
                    if (tCp in 0xE0020..0xE007E) {
                        sawTag = true
                        j += tLen
                    } else if (tCp == 0xE007F) {
                        j += tLen
                        break
                    } else {
                        break
                    }
                }
                if (sawTag) {
                    i = j
                    strippedAny = true
                    while (i < trimmed.length && trimmed[i].isWhitespace()) i++
                    continue
                }
                break
            } else {
                break
            }
        }
        if (!strippedAny) return trimmed
        while (i < trimmed.length && (trimmed[i].isWhitespace() || trimmed[i] == '|' || trimmed[i] == '-' || trimmed[i] == '•')) {
            i++
        }
        val remainder = trimmed.substring(i).trim()
        return remainder.ifEmpty { trimmed }
    }

    fun matchesQuery(code: String?, query: String): Boolean {
        val country = byCode(code) ?: return false
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        if (country.code.contains(trimmed, ignoreCase = true)) return true
        val normLat = normalizeLatin(trimmed)
        if (normLat.isNotEmpty() && normalizeLatin(country.nameEn).contains(normLat)) return true
        val normFa = normalizePersian(trimmed)
        if (normFa.isNotEmpty() && normalizePersian(country.nameFa).contains(normFa)) return true
        return false
    }

    // ---- Priority 1: Regional Indicator flag emoji ----

    private fun resolveFlagEmoji(input: String): Country? {
        val run = ArrayList<Int>(4)
        var i = 0
        while (i < input.length) {
            val cp = Character.codePointAt(input, i)
            val charCount = Character.charCount(cp)
            if (cp in RI_START..RI_END) {
                run.add(cp)
            } else {
                if (run.size >= 2) {
                    countryFromRiRun(run)?.let { return it }
                }
                run.clear()
                if (cp == BLACK_FLAG) {
                    subdivisionFlagCountry(input, i + charCount)?.let { return it }
                }
            }
            i += charCount
        }
        if (run.size >= 2) {
            countryFromRiRun(run)?.let { return it }
        }
        return null
    }

    private fun countryFromRiRun(run: List<Int>): Country? {
        var idx = 0
        while (idx + 1 < run.size) {
            val c1 = ('A'.code + (run[idx] - RI_START)).toChar()
            val c2 = ('A'.code + (run[idx + 1] - RI_START)).toChar()
            val raw = "$c1$c2"
            val normalized = if (raw == "UK") "GB" else raw
            BY_CODE[normalized]?.let { return it }
            idx += 2
        }
        return null
    }

    /** Handles UK subdivision tag-flag sequences (🏴󠁧󠁢󠁥󠁮󠁧󠁿 / 🏴󠁧󠁢󠁳󠁣󠁴󠁿 / 🏴󠁧󠁢󠁷󠁬󠁳󠁿 -> GB). */
    private fun subdivisionFlagCountry(input: String, afterFlagIndex: Int): Country? {
        val tags = StringBuilder()
        var i = afterFlagIndex
        while (i < input.length) {
            val cp = Character.codePointAt(input, i)
            val count = Character.charCount(cp)
            if (cp in (TAG_BASE + 'a'.code)..(TAG_BASE + 'z'.code)) {
                tags.append((cp - TAG_BASE).toChar())
            } else {
                break
            }
            i += count
        }
        val tag = tags.toString()
        return if (tag.startsWith("gb")) BY_CODE["GB"] else null
    }

    // ---- Priority 2: Isolated 2-letter ISO token ----

    private fun resolveIsoToken(input: String): Country? {
        for (match in LATIN_TOKEN_REGEX.findAll(input)) {
            val raw = match.value
            if (raw.length != 2) continue
            val start = match.range.first
            val end = match.range.last + 1

            val upper = raw.uppercase(Locale.ROOT)
            if (upper in BLOCKED_TECH_TOKENS) continue
            val candidateCode = if (upper == "UK") "GB" else upper
            val country = BY_CODE[candidateCode] ?: continue

            if (start > 0 && input[start - 1].isDigit()) continue
            if (upper in UNIT_AFTER_SPACE_CODES && precededBySpaceAndDigit(input, start)) continue

            val bracketed = isBracketedToken(input, start, end)
            val followedByDigits = end < input.length && input[end].isDigit()
            val followedByDelimAndDigits = isFollowedByDelimAndDigit(input, end)
            val followedBySpaceAndNumber = isFollowedBySpaceAndPureNumber(input, end)
            val atStartWithStrongDelim = isAtStartWithStrongDelim(input, start, end)
            val structured = bracketed || followedByDigits || followedByDelimAndDigits ||
                followedBySpaceAndNumber || atStartWithStrongDelim
            val isAllUpper = raw == upper

            val accepted = when {
                upper in AMBIGUOUS_WORD_CODES -> isAllUpper && structured
                upper == "GB" || upper == "UK" || upper == "US" ->
                    if (isAllUpper) true else (bracketed || followedByDigits || followedByDelimAndDigits)
                else -> isAllUpper || structured
            }
            if (accepted) return country
        }
        return null
    }

    private fun precededBySpaceAndDigit(input: String, start: Int): Boolean {
        var i = start - 1
        var sawSpace = false
        while (i >= 0 && input[i].isWhitespace()) {
            sawSpace = true
            i--
        }
        return sawSpace && i >= 0 && isAsciiOrPersianDigit(input[i])
    }

    private fun isBracketedToken(input: String, start: Int, end: Int): Boolean {
        var left = start - 1
        while (left >= 0 && input[left].isWhitespace()) left--
        if (left < 0) return false
        val expectedClose = OPEN_BRACKETS[input[left]] ?: return false

        var right = end
        while (right < input.length && input[right].isWhitespace()) right++
        return right < input.length && input[right] == expectedClose
    }

    private fun isFollowedByDelimAndDigit(input: String, end: Int): Boolean {
        var right = end
        while (right < input.length && input[right].isWhitespace()) right++
        if (right >= input.length || input[right] !in STRONG_DELIMS) return false
        right++
        while (right < input.length && input[right].isWhitespace()) right++
        return right < input.length && isAsciiOrPersianDigit(input[right])
    }

    private fun isFollowedBySpaceAndPureNumber(input: String, end: Int): Boolean {
        var right = end
        var sawSpace = false
        while (right < input.length && input[right].isWhitespace()) {
            sawSpace = true
            right++
        }
        if (!sawSpace || right >= input.length || !isAsciiOrPersianDigit(input[right])) return false
        while (right < input.length && isAsciiOrPersianDigit(input[right])) {
            right++
        }
        if (right == input.length) return true
        if (input[right].isLetter()) return false
        return true
    }

    private fun isAtStartWithStrongDelim(input: String, start: Int, end: Int): Boolean {
        for (i in 0 until start) {
            val ch = input[i]
            if (ch.isLetterOrDigit()) return false
        }
        var right = end
        while (right < input.length && input[right].isWhitespace()) right++
        return right < input.length && input[right] in STRONG_DELIMS
    }

    private fun isAsciiOrPersianDigit(ch: Char): Boolean =
        ch in '0'..'9' || ch in '۰'..'۹' || ch in '٠'..'٩'

    // ---- Priority 3: Names, aliases, and cities (English + Persian) ----

    private fun resolveKeyword(input: String): Country? {
        val normLatin = normalizeLatin(input)
        val normPersian = normalizePersian(input)
        for (entry in KEYWORDS) {
            val haystack = if (entry.isPersian) normPersian else normLatin
            if (haystack.length < entry.normalizedKeyword.length) continue
            if (containsBoundedKeyword(haystack, entry.normalizedKeyword, entry.isPersian)) {
                return BY_CODE[entry.code]
            }
        }
        return null
    }

    private fun containsBoundedKeyword(haystack: String, needle: String, isPersian: Boolean): Boolean {
        var fromIndex = 0
        while (fromIndex <= haystack.length - needle.length) {
            val idx = haystack.indexOf(needle, fromIndex)
            if (idx < 0) return false
            val end = idx + needle.length
            val leftOk = idx == 0 || !isWordChar(haystack[idx - 1], isPersian)
            val rightOk = end == haystack.length || !isWordChar(haystack[end], isPersian)
            if (leftOk && rightOk) return true
            fromIndex = idx + 1
        }
        return false
    }

    private fun isWordChar(ch: Char, isPersian: Boolean): Boolean =
        if (isPersian) isPersianOrArabicLetter(ch) else ch in 'a'..'z'

    private fun isPersianOrArabicLetter(ch: Char): Boolean =
        ch in '\u0621'..'\u064A' ||
            ch == '\u067E' || // پ
            ch == '\u0686' || // چ
            ch == '\u0698' || // ژ
            ch == '\u06A9' || // ک
            ch == '\u06AF' || // گ
            ch == '\u06CC' || // ی
            ch == '\u0622' || // آ
            ch == '\u0623' || // أ
            ch == '\u0625'    // إ

    internal fun normalizeLatin(text: String): String {
        val pre = buildString(text.length) {
            for (ch in text) {
                when (ch) {
                    'ı', 'İ' -> append('i')
                    'ß' -> append("ss")
                    'ø', 'Ø' -> append('o')
                    'æ', 'Æ' -> append("ae")
                    'ł', 'Ł' -> append('l')
                    'đ', 'Đ' -> append('d')
                    '-', '_', '\'', '’', '.' -> append(' ')
                    else -> append(ch)
                }
            }
        }
        val decomposed = Normalizer.normalize(pre, Normalizer.Form.NFD)
        val stripped = COMBINING_MARKS_REGEX.replace(decomposed, "")
        return MULTI_SPACE_REGEX.replace(stripped.lowercase(Locale.ROOT), " ").trim()
    }

    internal fun normalizePersian(text: String): String {
        val noDiacritics = PERSIAN_DIACRITICS_REGEX.replace(text, "")
        val mapped = buildString(noDiacritics.length) {
            for (ch in noDiacritics) {
                when (ch) {
                    'ي', 'ى', 'ئ' -> append('ی')
                    'ك' -> append('ک')
                    'ة' -> append('ه')
                    'آ', 'أ', 'إ', 'ٱ' -> append('ا')
                    '\u200C', '-', '_', '.' -> append(' ')
                    else -> append(ch)
                }
            }
        }
        return MULTI_SPACE_REGEX.replace(mapped, " ").trim()
    }
}
