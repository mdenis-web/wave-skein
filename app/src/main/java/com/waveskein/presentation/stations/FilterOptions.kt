package com.waveskein.presentation.stations

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.waveskein.R
import com.waveskein.domain.model.Station
import java.text.Collator
import java.util.Locale

/**
 * Genres by directory tag. Listeners write the tags themselves, so many popular ones are not genres
 * but countries, cities or station names. This list keeps only the genres.
 */
private val GENRES = mapOf(
    "pop" to R.string.genre_pop,
    "rock" to R.string.genre_rock,
    "hits" to R.string.genre_hits,
    "dance" to R.string.genre_dance,
    "electronic" to R.string.genre_electronic,
    "house" to R.string.genre_house,
    "techno" to R.string.genre_techno,
    "trance" to R.string.genre_trance,
    "drum and bass" to R.string.genre_drum_and_bass,
    "ambient" to R.string.genre_ambient,
    "chillout" to R.string.genre_chillout,
    "lounge" to R.string.genre_lounge,
    "easy listening" to R.string.genre_easy_listening,
    "instrumental" to R.string.genre_instrumental,
    "classical" to R.string.genre_classical,
    "jazz" to R.string.genre_jazz,
    "smooth jazz" to R.string.genre_smooth_jazz,
    "blues" to R.string.genre_blues,
    "soul" to R.string.genre_soul,
    "funk" to R.string.genre_funk,
    "disco" to R.string.genre_disco,
    "rnb" to R.string.genre_rnb,
    "hip hop" to R.string.genre_hip_hop,
    "rap" to R.string.genre_rap,
    "reggae" to R.string.genre_reggae,
    "reggaeton" to R.string.genre_reggaeton,
    "latin" to R.string.genre_latin,
    "salsa" to R.string.genre_salsa,
    "country" to R.string.genre_country,
    "folk" to R.string.genre_folk,
    "world music" to R.string.genre_world_music,
    "schlager" to R.string.genre_schlager,
    "alternative" to R.string.genre_alternative,
    "indie" to R.string.genre_indie,
    "classic rock" to R.string.genre_classic_rock,
    "hard rock" to R.string.genre_hard_rock,
    "metal" to R.string.genre_metal,
    "punk" to R.string.genre_punk,
    "oldies" to R.string.genre_oldies,
    "1960s" to R.string.genre_1960s,
    "1970s" to R.string.genre_1970s,
    "1980s" to R.string.genre_1980s,
    "1990s" to R.string.genre_1990s,
    "2000s" to R.string.genre_2000s,
    "christian" to R.string.genre_christian,
    "gospel" to R.string.genre_gospel,
    "islamic" to R.string.genre_islamic,
    "news" to R.string.genre_news,
    "talk" to R.string.genre_talk,
    "sports" to R.string.genre_sports,
    "culture" to R.string.genre_culture,
    "comedy" to R.string.genre_comedy,
    "kids" to R.string.genre_kids,
)

/** ISO codes by directory name. The other names there are misspellings or have only a few stations. */
private val LANGUAGE_CODES = mapOf(
    "english" to "en",
    "spanish" to "es",
    "german" to "de",
    "french" to "fr",
    "chinese" to "zh",
    "portuguese" to "pt",
    "italian" to "it",
    "russian" to "ru",
    "greek" to "el",
    "dutch" to "nl",
    "polish" to "pl",
    "arabic" to "ar",
    "romanian" to "ro",
    "hindi" to "hi",
    "turkish" to "tr",
    "serbian" to "sr",
    "indonesian" to "id",
    "hungarian" to "hu",
    "croatian" to "hr",
    "czech" to "cs",
    "ukrainian" to "uk",
    "swahili" to "sw",
    "bulgarian" to "bg",
    "tamil" to "ta",
    "swedish" to "sv",
    "catalan" to "ca",
    "danish" to "da",
    "nepali" to "ne",
    "japanese" to "ja",
    "norwegian" to "no",
    "bosnian" to "bs",
    "korean" to "ko",
    "cantonese" to "yue",
    "thai" to "th",
    "slovak" to "sk",
    "hebrew" to "he",
    "albanian" to "sq",
    "latvian" to "lv",
    "slovenian" to "sl",
    "finnish" to "fi",
    "malayalam" to "ml",
    "estonian" to "et",
    "urdu" to "ur",
    "guarani" to "gn",
    "afrikaans" to "af",
    "malay" to "ms",
    "akan" to "ak",
    "lithuanian" to "lt",
    "swiss german" to "gsw",
    "basque" to "eu",
    "irish" to "ga",
    "chichewa" to "ny",
    "azerbaijani" to "az",
    "galician" to "gl",
    "kazakh" to "kk",
    "sinhala" to "si",
    "macedonian" to "mk",
    "kannada" to "kn",
    "persian" to "fa",
    "telugu" to "te",
    "kurdish" to "ku",
    "mongolian" to "mn",
    "icelandic" to "is",
    "zulu" to "zu",
    "bengali" to "bn",
    "tagalog" to "tl",
    "haitian" to "ht",
    "georgian" to "ka",
    "luxembourgish" to "lb",
    "vietnamese" to "vi",
    "amharic" to "am",
    "armenian" to "hy",
    "marathi" to "mr",
    "belarusian" to "be",
    "maltese" to "mt",
    "uzbek" to "uz",
    "tatar" to "tt",
    "kyrgyz" to "ky",
    "tajik" to "tg",
)

/** Kosovo has stations, but its code is not a part of the ISO standard. */
private const val KOSOVO = "XK"

@Composable
@ReadOnlyComposable
private fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
fun genreOptions(): List<FilterOption> {
    // Decades stay in the order of time after all the other genres.
    val (decades, genres) = GENRES
        .map { (tag, label) -> FilterOption(tag, stringResource(label)) }
        .partition { it.value.first().isDigit() }
    return genres.sortedByLabel(currentLocale()) + decades
}

@Composable
fun languageOptions(): List<FilterOption> {
    val locale = currentLocale()
    return remember(locale) {
        LANGUAGE_CODES.keys.map { FilterOption(it, languageLabel(it, locale)) }.sortedByLabel(locale)
    }
}

@Composable
fun countryOptions(): List<FilterOption> {
    val locale = currentLocale()
    return remember(locale) {
        (Locale.getISOCountries() + KOSOVO)
            .map { FilterOption(it, countryLabel(it, locale)) }
            .sortedByLabel(locale)
    }
}

/** Language, genre and bitrate. Unknown values are skipped. */
@Composable
fun stationDetails(station: Station): String {
    val locale = currentLocale()
    val genre = station.tags.firstNotNullOfOrNull { GENRES[it] }
    return listOfNotNull(
        station.languages.firstOrNull()?.let { languageLabel(it, locale) },
        genre?.let { stringResource(it) },
        if (station.bitrateKbps > 0) stringResource(R.string.bitrate, station.bitrateKbps) else null,
    ).ifEmpty {
        listOf(if (station.countryCode.isEmpty()) station.country else countryLabel(station.countryCode, locale))
    }.joinToString(" · ")
}

private fun languageLabel(name: String, locale: Locale): String {
    val label = LANGUAGE_CODES[name]?.let { Locale.forLanguageTag(it).getDisplayLanguage(locale) } ?: name
    return label.replaceFirstChar { it.titlecase(locale) }
}

private fun countryLabel(code: String, locale: Locale): String =
    Locale.Builder().setRegion(code).build().getDisplayCountry(locale)

private fun List<FilterOption>.sortedByLabel(locale: Locale): List<FilterOption> {
    val collator = Collator.getInstance(locale)
    return sortedWith { first, second -> collator.compare(first.label, second.label) }
}
