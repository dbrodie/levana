package ninja.doskey.app.levana.data

import java.text.Normalizer

/**
 * City search normalization: lower case, no accents or niqqud, no apostrophes (Ra'anana =
 * Raanana), other punctuation becomes one space. The same rules as `normalize()` in
 * scripts/geonames/build_city_data.py, which normalizes the bundled search keys; both are
 * checked against scripts/geonames/testdata/normalize_cases.tsv.
 */
object CityNormalizer {

    private val FOLD = mapOf(
        'ß' to "ss", 'ø' to "o", 'đ' to "d", 'ł' to "l", 'æ' to "ae", 'œ' to "oe",
        'þ' to "th", 'ð' to "d", 'ı' to "i", 'ŀ' to "l", 'ħ' to "h", 'ŧ' to "t",
        'ŋ' to "n", 'ĸ' to "k",
    )

    /** Apostrophes, quote marks, Hebrew geresh and gershayim: dropped. */
    private const val DROP = "'\"`´‘’ʹʻʼʽʾʿ׳״"

    fun normalize(text: String): String {
        val out = StringBuilder(text.length)
        if (text.all { it.code < 0x80 }) {
            for (ch in text) append(out, ch.lowercaseChar().code)
        } else {
            val decomposed = Normalizer.normalize(text, Normalizer.Form.NFKD)
            var i = 0
            while (i < decomposed.length) {
                val cp = decomposed.codePointAt(i)
                i += Character.charCount(cp)
                if (Character.getType(cp) == Character.NON_SPACING_MARK.toInt()) continue
                val lower = Character.toLowerCase(cp)
                val folded = if (lower < 0x10000) FOLD[lower.toChar()] else null
                if (folded != null) folded.forEach { append(out, it.code) } else append(out, lower)
            }
        }
        return collapseSpaces(out)
    }

    /**
     * Transliteration folding of [normalize]d text, for Israeli places (TASK-80): GeoNames spells
     * them in a scholarly romanization (Qiryat, Kefar, Ẕ, H̱, doubled letters, Tiqwa) and people
     * type Kiryat, Kfar, Tz, Ch, Tikva, so both sides of a match fold to one form. The same rules
     * as `fold()` in scripts/geonames/build_city_data.py; both are checked against
     * scripts/geonames/testdata/fold_cases.tsv. Words other than a–z and digits stay as they are.
     */
    fun fold(normalized: String): String =
        normalized.split(' ').joinToString(" ") { foldWord(it) }

    /**
     * The folded forms to look for while [normalizedQuery] is being typed: its [fold], and for a
     * last word that may be the start of a spelling folding changes, the folded start of that
     * spelling, ending the word there or going on ("Koc" as Koch… → "ko", "koh"; "Tapuac" as
     * Tapuach → "tapua"; "Rec" as Rechovot → "rh"; "Mit" as Mitzpe → "miz"; "Ke" for Kefar or
     * Kedumim → "k"; "Y" for Yitzhar → "i"), so typing never shows a gap.
     */
    fun foldQuery(normalizedQuery: String): List<String> {
        val folded = fold(normalizedQuery)
        val last = normalizedQuery.substring(normalizedQuery.lastIndexOf(' ') + 1)
        if (last.isEmpty() || !last.all(::isFoldable)) return listOf(folded)
        val foldedLast = foldWord(last)
        fun completed(next: String) = listOf(foldWord(last + next), foldWord(last + next + "a").dropLast(1))
        val partials = when {
            last.endsWith('c') || last.endsWith('k') -> completed("h")  // ch, kh → h
            last.endsWith('t') -> completed("z")  // tz, ts → z
            foldedLast.length >= 2 && foldedLast.endsWith('e') && isConsonant(foldedLast[foldedLast.length - 2]) ->
                listOf(foldedLast.dropLast(1))  // Ke(far) = K(far)
            last == "y" -> listOf("i")  // Yi(tzhar) = I(zhar)
            else -> emptyList()
        }
        val head = folded.substring(0, folded.length - foldedLast.length)
        return (listOf(folded) + partials.map { head + it }).distinct()
    }

    private val DIGRAPHS = listOf("kh" to "h", "tz" to "z", "ts" to "z", "th" to "t", "ei" to "e")

    private fun isFoldable(ch: Char) = ch in 'a'..'z' || ch in '0'..'9'

    private fun isVowel(ch: Char) = ch == 'a' || ch == 'e' || ch == 'i' || ch == 'o' || ch == 'u'

    private fun isConsonant(ch: Char) = ch in 'a'..'z' && !isVowel(ch) && ch != 'y'

    private fun foldWord(word: String): String {
        if (!word.all(::isFoldable)) return word
        var w = word.replace('q', 'k').replace('c', 'k').replace('w', 'v')
        for ((spelling, folded) in DIGRAPHS) w = w.replace(spelling, folded)
        if (w.startsWith("yi")) w = w.substring(1)  // Yitzhak = Itzhak
        w = w.take(1) + w.drop(1).replace('y', 'i')  // Givatayim = Givataim, Daniyyel = Daniel
        val single = StringBuilder(w.length)
        for (ch in w) {  // Mevasseret = Mevaseret (letters only: 11 stays 11)
            if (single.isEmpty() || single[single.length - 1] != ch || ch in '0'..'9') single.append(ch)
        }
        // Tikvah = Tikva
        if (single.length > 2 && single[single.length - 1] == 'h' && isVowel(single[single.length - 2])) {
            single.setLength(single.length - 1)
        }
        // A vowel-less e between consonants: Kefar = Kfar, Shemona = Shmona, Beraq = Brak
        val out = StringBuilder(single.length)
        for (i in single.indices) {
            val ch = single[i]
            if (ch == 'e' && i > 0 && i < single.length - 1 && isConsonant(single[i - 1]) && isConsonant(single[i + 1])) {
                continue
            }
            out.append(ch)
        }
        return out.toString()
    }

    private fun append(out: StringBuilder, cp: Int) {
        when {
            cp < 0x10000 && DROP.indexOf(cp.toChar()) >= 0 -> Unit
            isAlphanumeric(cp) -> out.appendCodePoint(cp)
            else -> out.append(' ')
        }
    }

    /** Python's str.isalnum(): letters, decimal digits and other numerics. */
    private fun isAlphanumeric(cp: Int): Boolean =
        Character.isLetterOrDigit(cp) || Character.getType(cp).let {
            it == Character.LETTER_NUMBER.toInt() || it == Character.OTHER_NUMBER.toInt()
        }

    private fun collapseSpaces(text: CharSequence): String {
        val out = StringBuilder(text.length)
        for (ch in text) {
            if (ch == ' ') {
                if (out.isNotEmpty() && out[out.length - 1] != ' ') out.append(' ')
            } else {
                out.append(ch)
            }
        }
        if (out.isNotEmpty() && out[out.length - 1] == ' ') out.setLength(out.length - 1)
        return out.toString()
    }
}
