package dev.hectorolisan.aiusage.ui

import androidx.compose.ui.graphics.Color

/** Primary color choices (Tailwind 4 tones, same mapping as clock-web). */
enum class Accent(
    val label: String,
    val primary: Color,
    val brandDark: Color,
) {
    Default("Grafito", Color(0xFF333B4B), Color(0xFFAAB3C6)),
    Red("Rojo", Color(0xFFE7000B), Color(0xFFFF6467)),
    Orange("Naranja", Color(0xFFCA3500), Color(0xFFFF8904)),
    Amber("Ámbar", Color(0xFFBB4D00), Color(0xFFFFB900)),
    Yellow("Amarillo", Color(0xFFA65F00), Color(0xFFFDC700)),
    Lime("Lima", Color(0xFF497D00), Color(0xFF9AE600)),
    Green("Verde", Color(0xFF008236), Color(0xFF05DF72)),
    Emerald("Esmeralda", Color(0xFF009966), Color(0xFF00D492)),
    Teal("Turquesa", Color(0xFF009689), Color(0xFF00D5BE)),
    Cyan("Cian", Color(0xFF0092B8), Color(0xFF00D3F2)),
    Sky("Celeste", Color(0xFF0084D1), Color(0xFF00BCFF)),
    Blue("Azul", Color(0xFF155DFC), Color(0xFF51A2FF)),
    Indigo("Índigo", Color(0xFF4F39F6), Color(0xFF7C86FF)),
    Violet("Violeta", Color(0xFF7F22FE), Color(0xFFA684FF)),
    Purple("Púrpura", Color(0xFF9810FA), Color(0xFFC27AFF)),
    Fuchsia("Fucsia", Color(0xFFC800DE), Color(0xFFED6AFF)),
    Pink("Rosa", Color(0xFFE60076), Color(0xFFFB64B6)),
    Rose("Carmín", Color(0xFFEC003F), Color(0xFFFF637E)),
    ;

    companion object {
        fun fromKey(key: String?): Accent = entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: Default
    }
}
