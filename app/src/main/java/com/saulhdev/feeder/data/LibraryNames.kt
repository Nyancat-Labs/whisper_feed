package com.saulhdev.feeder.data

import android.content.Context
import com.saulhdev.feeder.R
import java.text.Collator
import java.util.Locale

/**
 * A library pack's name in the reader's language (Szept 575).
 *
 * The names in library/index.json are English, and in a French Whisper the
 * library read "Beauty", "Books", "United Kingdom". Countries are named by
 * Android itself, from the ISO code, so they are right in every language
 * without a string to translate; topics, and the one pack that is not a
 * country, are ordinary strings. A pack added to index.json without an entry
 * here keeps its English name, and LibraryNamesTest says so.
 */
object LibraryNames {

    /** Country packs by ISO 3166 code. */
    val COUNTRIES: Map<String, String> = mapOf(
        "argentina" to "AR", "australia" to "AU", "austria" to "AT", "bangladesh" to "BD",
        "belgium" to "BE", "brazil" to "BR", "canada" to "CA", "china" to "CN",
        "czechia" to "CZ", "denmark" to "DK", "egypt" to "EG", "finland" to "FI",
        "france" to "FR", "germany" to "DE", "greece" to "GR", "hong_kong_sar_china" to "HK",
        "hungary" to "HU", "india" to "IN", "indonesia" to "ID", "ireland" to "IE",
        "israel" to "IL", "italy" to "IT", "japan" to "JP", "kenya" to "KE",
        "malaysia" to "MY", "mexico" to "MX", "netherlands" to "NL", "newzealand" to "NZ",
        "nigeria" to "NG", "norway" to "NO", "pakistan" to "PK", "philippines" to "PH",
        "poland" to "PL", "portugal" to "PT", "romania" to "RO", "russia" to "RU",
        "singapore" to "SG", "south_africa" to "ZA", "korea" to "KR", "spain" to "ES",
        "sweden" to "SE", "switzerland" to "CH", "taiwan" to "TW", "thailand" to "TH",
        "turkey" to "TR", "ukraine" to "UA", "united_kingdom" to "GB", "united_states" to "US",
        "vietnam" to "VN",
    )

    /** Topic packs, and Gulf States, which is a region rather than a country. */
    val STRINGS: Map<String, Int> = mapOf(
        "android" to R.string.library_topic_android,
        "android_development" to R.string.library_topic_android_development,
        "apple" to R.string.library_topic_apple,
        "architecture" to R.string.library_topic_architecture,
        "beauty" to R.string.library_topic_beauty,
        "books" to R.string.library_topic_books,
        "business_economy" to R.string.library_topic_business_economy,
        "cars" to R.string.library_topic_cars,
        "cricket" to R.string.library_topic_cricket,
        "crypto" to R.string.library_topic_crypto,
        "diy" to R.string.library_topic_diy,
        "fashion" to R.string.library_topic_fashion,
        "food" to R.string.library_topic_food,
        "football" to R.string.library_topic_football,
        "forex" to R.string.library_topic_forex,
        "motorsport" to R.string.library_topic_motorsport,
        "funny" to R.string.library_topic_funny,
        "gaming" to R.string.library_topic_gaming,
        "golf" to R.string.library_topic_golf,
        "history" to R.string.library_topic_history,
        "interior_design" to R.string.library_topic_interior_design,
        "movies" to R.string.library_topic_movies,
        "music" to R.string.library_topic_music,
        "news" to R.string.library_topic_news,
        "personal_finance" to R.string.library_topic_personal_finance,
        "photography" to R.string.library_topic_photography,
        "programming" to R.string.library_topic_programming,
        "rugby" to R.string.library_topic_rugby,
        "science" to R.string.library_topic_science,
        "space" to R.string.library_topic_space,
        "sports" to R.string.library_topic_sports,
        "startups" to R.string.library_topic_startups,
        "tech" to R.string.library_topic_tech,
        "television" to R.string.library_topic_television,
        "tennis" to R.string.library_topic_tennis,
        "travel" to R.string.library_topic_travel,
        "ui_ux" to R.string.library_topic_ui_ux,
        "web_development" to R.string.library_topic_web_development,
        "ios_development" to R.string.library_topic_ios_development,
        "gulf" to R.string.library_region_gulf,
    )

    /** The name to show for [slug]; [fallback] (the English one) if it has none. */
    fun of(context: Context, slug: String, fallback: String = slug): String {
        STRINGS[slug]?.let { return context.getString(it) }
        COUNTRIES[slug]?.let { return Locale("", it).getDisplayCountry(locale(context)) }
        return fallback
    }

    /** Packs in alphabetical order of their shown names, as the reader's language sorts. */
    fun sorted(context: Context, packs: List<LibraryPack>): List<LibraryPack> {
        val collator = Collator.getInstance(locale(context)).apply { strength = Collator.PRIMARY }
        return packs.sortedWith { a, b -> collator.compare(of(context, a.slug, a.name), of(context, b.slug, b.name)) }
    }

    private fun locale(context: Context): Locale = context.resources.configuration.locales[0]
}
