package com.moxietech.family_tree.format

/**
 * Names as compared, not as shown: people type "munoz" for "Muñoz" and "Lukasz" for "Łukasz".
 * commonMain has no java.text.Normalizer, so this maps every letter that Unicode also writes as
 * a plain letter and combining marks (Latin, Vietnamese included, Greek and Cyrillic), and the
 * Latin letters with a stroke. `SearchTextNormalizationTest` compares it with the Normalizer.
 */
object SearchText {

    /** [text] in lower case without accents, however they are written (one character, or a letter and its mark). */
    fun fold(text: String): String = buildString(text.length) {
        for (c in text.lowercase()) {
            if (c in COMBINING_MARKS) continue
            when (c) {
                'æ', 'ǣ', 'ǽ' -> append("ae")
                'œ' -> append("oe")
                'ß' -> append("ss")
                else -> append(FOLDED[c] ?: c)
            }
        }
    }

    private val COMBINING_MARKS = '\u0300'..'\u036F'

    private val FOLDED: Map<Char, Char> = buildMap {
        fun put(letters: String, plain: Char) = letters.forEach { put(it, plain) }
        put("àáâãäåāăąǎǟǡǻȁȃȧḁạảấầẩẫậắằẳẵặ", 'a')
        put("ḃḅḇ", 'b')
        put("çćĉċčḉ", 'c')
        put("ðďđḋḍḏḑḓ", 'd')
        put("èéêëēĕėęěȅȇȩḕḗḙḛḝẹẻẽếềểễệ", 'e')
        put("ḟ", 'f')
        put("ĝğġģǧǵḡ", 'g')
        put("ĥħȟḣḥḧḩḫẖ", 'h')
        put("ìíîïĩīĭįıǐȉȋḭḯỉị", 'i')
        put("ĵǰ", 'j')
        put("ķǩḱḳḵ", 'k')
        put("ĺļľŀłḷḹḻḽ", 'l')
        put("ḿṁṃ", 'm')
        put("ñńņňŉǹṅṇṉṋ", 'n')
        put("òóôõöøōŏőơǒǫǭǿȍȏȫȭȯȱṍṏṑṓọỏốồổỗộớờởỡợ", 'o')
        put("ṕṗ", 'p')
        put("ŕŗřȑȓṙṛṝṟ", 'r')
        put("śŝşšſșṡṣṥṧṩẛ", 's')
        put("ţťŧțṫṭṯṱẗ", 't')
        put("ùúûüũūŭůűųưǔǖǘǚǜȕȗṳṵṷṹṻụủứừửữự", 'u')
        put("ṽṿ", 'v')
        put("ŵẁẃẅẇẉẘ", 'w')
        put("ẋẍ", 'x')
        put("ýÿŷȳẏẙỳỵỷỹ", 'y')
        put("źżžẑẓẕ", 'z')
        put("ǯ", 'ʒ')
        put("άἀἁἂἃἄἅἆἇὰάᾀᾁᾂᾃᾄᾅᾆᾇᾰᾱᾲᾳᾴᾶᾷ", 'α')
        put("έἐἑἒἓἔἕὲέ", 'ε')
        put("ήἠἡἢἣἤἥἦἧὴήᾐᾑᾒᾓᾔᾕᾖᾗῂῃῄῆῇ", 'η')
        put("ΐίϊἰἱἲἳἴἵἶἷὶίιῐῑῒΐῖῗ", 'ι')
        put("όὀὁὂὃὄὅὸό", 'ο')
        put("ῤῥ", 'ρ')
        put("ΰϋύὐὑὒὓὔὕὖὗὺύῠῡῢΰῦῧ", 'υ')
        put("ώὠὡὢὣὤὥὦὧὼώᾠᾡᾢᾣᾤᾥᾦᾧῲῳῴῶῷ", 'ω')
        put("ӑӓ", 'а')
        put("ѓ", 'г')
        put("ѐёӗ", 'е')
        put("ӂӝ", 'ж')
        put("ӟ", 'з')
        put("йѝӣӥ", 'и')
        put("ќ", 'к')
        put("ӧ", 'о')
        put("ўӯӱӳ", 'у')
        put("ӵ", 'ч')
        put("ӹ", 'ы')
        put("ӭ", 'э')
        put("ї", 'і')
        put("ѷ", 'ѵ')
        put("ӛ", 'ә')
        put("ӫ", 'ө')
        put("ϓϔ", 'ϒ')
        // σ at the end of a word, so also Σ typed last in lower case: "ΚΩΣ" is a part of "Κώστας".
        put("ς", 'σ')
        // Phone keyboards write O’Brien, people type O'Brien.
        put("’‘", '\'')
    }
}
