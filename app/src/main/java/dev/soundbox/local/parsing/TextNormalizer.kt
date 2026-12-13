package dev.soundbox.local.parsing

object TextNormalizer {

    private val digitMap: Map<Char, Char> = buildMap {
        val scripts = listOf(
            "०१२३४५६७८९",
            "૦૧૨૩૪૫૬૭૮૯",
            "০১২৩৪৫৬৭৮৯",
            "੦੧੨੩੪੫੬੭੮੯",
            "௦௧௨௩௪௫௬௭௮௯",
            "౦౧౨౩౪౫౬౭౮౯",
            "೦೧೨೩೪೫೬೭೮೯",
            "൦൧൨൩൪൫൬൭൮൯",
            "୦୧୨୩୪୫୬୭୮୯"
        )
        for (script in scripts) {
            script.forEachIndexed { index, ch -> put(ch, ('0' + index)) }
        }
    }

    fun normalize(input: String): String {
        val builder = StringBuilder(input.length)
        for (ch in input) {
            builder.append(digitMap[ch] ?: ch)
        }
        return builder.toString()
            .replace('\u00A0', ' ')
            .replace('\u200B', ' ')
            .replace('\u202F', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
