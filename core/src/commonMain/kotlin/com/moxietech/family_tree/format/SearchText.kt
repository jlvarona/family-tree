package com.moxietech.family_tree.format

/**
 * Names as compared, not as shown: people type "munoz" for "Muñoz" and "Lukasz" for "Łukasz".
 * commonMain has no java.text.Normalizer, so this maps the accented Latin letters directly;
 * extend it if a name turns up one it doesn't cover.
 */
object SearchText {

    /** [text] in lower case without accents, however they are written (one character, or a letter and its mark). */
    fun fold(text: String): String = buildString(text.length) {
        for (c in text.lowercase()) {
            if (c in COMBINING_MARKS) continue
            when (c) {
                'æ' -> append("ae")
                'œ' -> append("oe")
                'ß' -> append("ss")
                else -> append(FOLDED[c] ?: c)
            }
        }
    }

    private val COMBINING_MARKS = '\u0300'..'\u036F'

    private val FOLDED: Map<Char, Char> = buildMap {
        fun put(letters: String, plain: Char) = letters.forEach { put(it, plain) }
        put("àáâãäåāăą", 'a')
        put("çćĉċč", 'c')
        put("ďđð", 'd')
        put("èéêëēĕėęě", 'e')
        put("ĝğġģ", 'g')
        put("ĥħ", 'h')
        put("ìíîïĩīĭįı", 'i')
        put("ĵ", 'j')
        put("ķ", 'k')
        put("ĺļľŀł", 'l')
        put("ñńņňŉ", 'n')
        put("òóôõöøōŏő", 'o')
        put("ŕŗř", 'r')
        put("śŝşšș", 's')
        put("ţťŧț", 't')
        put("ùúûüũūŭůűų", 'u')
        put("ŵ", 'w')
        put("ýÿŷ", 'y')
        put("źżž", 'z')
        // Phone keyboards write O’Brien, people type O'Brien.
        put("’‘", '\'')
    }
}
