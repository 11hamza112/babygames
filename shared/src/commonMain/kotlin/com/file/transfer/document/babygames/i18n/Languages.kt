package com.file.transfer.document.babygames.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** Supported app languages. [ttsTag] picks the text-to-speech voice. */
enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val flag: String,
    val ttsTag: String,
    val hello: String,
    val rtl: Boolean = false,
) {
    English("en", "English", "English", "🇬🇧", "en-US", "Hello! Let's play!"),
    Spanish("es", "Español", "Spanish", "🇪🇸", "es-ES", "¡Hola! ¡Vamos a jugar!"),
    French("fr", "Français", "French", "🇫🇷", "fr-FR", "Bonjour ! On joue ?"),
    German("de", "Deutsch", "German", "🇩🇪", "de-DE", "Hallo! Lass uns spielen!"),
    Portuguese("pt", "Português", "Portuguese", "🇧🇷", "pt-BR", "Olá! Vamos brincar!"),
    Arabic("ar", "العربية", "Arabic", "🇸🇦", "ar-SA", "مرحبا! هيا نلعب!", rtl = true),
    Urdu("ur", "اردو", "Urdu", "🇵🇰", "ur-PK", "سلام! آؤ کھیلیں!", rtl = true),
    Hindi("hi", "हिन्दी", "Hindi", "🇮🇳", "hi-IN", "नमस्ते! चलो खेलें!"),
    Chinese("zh", "中文", "Chinese", "🇨🇳", "zh-CN", "你好！我们一起玩吧！"),
    Turkish("tr", "Türkçe", "Turkish", "🇹🇷", "tr-TR", "Merhaba! Hadi oynayalım!"),
    Indonesian("id", "Bahasa Indonesia", "Indonesian", "🇮🇩", "id-ID", "Halo! Ayo bermain!"),
    Russian("ru", "Русский", "Russian", "🇷🇺", "ru-RU", "Привет! Давай играть!"),
    ;

    companion object {
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }
    }
}

val LocalLanguage = staticCompositionLocalOf { AppLanguage.English }

/** Translates an English UI string; unknown strings are returned unchanged. */
fun tr(key: String, language: AppLanguage): String {
    if (language == AppLanguage.English) return key
    val row = Translations.rows[key] ?: return key
    return row.getOrNull(language.ordinal - 1)?.takeIf { it.isNotBlank() } ?: key
}

/** Translates a template containing %1, %2… placeholders and fills them in. */
fun trf(key: String, language: AppLanguage, vararg args: String): String {
    var out = tr(key, language)
    args.forEachIndexed { i, a -> out = out.replace("%${i + 1}", a) }
    return out
}

@Composable
@ReadOnlyComposable
fun tr(key: String): String = tr(key, LocalLanguage.current)

@Composable
@ReadOnlyComposable
fun trf(key: String, vararg args: String): String = trf(key, LocalLanguage.current, *args)
