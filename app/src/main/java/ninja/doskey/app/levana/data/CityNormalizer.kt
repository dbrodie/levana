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
