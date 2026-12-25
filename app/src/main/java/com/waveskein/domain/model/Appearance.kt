package com.waveskein.domain.model

enum class AppTheme { SYSTEM, LIGHT, DARK }

/** [tag] is a BCP 47 language tag, empty for the system language. */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    RUSSIAN("ru"),
}
