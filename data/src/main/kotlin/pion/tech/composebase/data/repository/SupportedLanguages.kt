package pion.tech.composebase.data.repository

import pion.tech.composebase.domain.model.AppLanguage

/** Every entry needs its own `values-<tag>` folder in :app; English is the default `values`. */
internal val SUPPORTED_LANGUAGES = listOf(
    AppLanguage("en", "🇺🇸", "English", "English"),
    AppLanguage("es", "🇪🇸", "Español", "Spanish"),
    AppLanguage("ar", "🇸🇦", "العربية", "Arabic"),
    AppLanguage("pt", "🇵🇹", "Português", "Portuguese"),
    AppLanguage("fr", "🇫🇷", "Français", "French"),
    AppLanguage("de", "🇩🇪", "Deutsch", "German"),
    AppLanguage("zh", "🇨🇳", "中文", "Chinese"),
    AppLanguage("ko", "🇰🇷", "한국어", "Korean"),
    AppLanguage("ja", "🇯🇵", "日本語", "Japanese"),
    AppLanguage("ru", "🇷🇺", "Русский", "Russian"),
    AppLanguage("vi", "🇻🇳", "Tiếng Việt", "Vietnamese"),
    AppLanguage("th", "🇹🇭", "ไทย", "Thai"),
    AppLanguage("tr", "🇹🇷", "Türkçe", "Turkish"),
    AppLanguage("hi", "🇮🇳", "हिन्दी", "Hindi"),
    AppLanguage("uz", "🇺🇿", "O‘zbek", "Uzbek"),
    AppLanguage("it", "🇮🇹", "Italiano", "Italian"),
    AppLanguage("pl", "🇵🇱", "Polski", "Polish"),
    AppLanguage("fa", "🇮🇷", "فارسی", "Persian"),
    AppLanguage("uk", "🇺🇦", "Українська", "Ukrainian"),
    AppLanguage("ro", "🇷🇴", "Română", "Romanian"),
    AppLanguage("nl", "🇳🇱", "Nederlands", "Dutch"),
    AppLanguage("hu", "🇭🇺", "Magyar", "Hungarian"),
    AppLanguage("bg", "🇧🇬", "Български", "Bulgarian"),
    AppLanguage("el", "🇬🇷", "Ελληνικά", "Greek"),
)
