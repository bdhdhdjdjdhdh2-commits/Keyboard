package com.example.simplekeyboard

/**
 * ローマ字入力バッファをひらがなへ逐次変換するコンバータ。
 */
object RomajiConverter {

    data class ConvertResult(
        val committedHiragana: String,
        val remainingBuffer: String
    )

    private val romajiMap: Map<String, String> = mapOf(
        // 母音
        "a" to "あ", "i" to "い", "u" to "う", "e" to "え", "o" to "お",
        // か行
        "ka" to "か", "ki" to "き", "ku" to "く", "ke" to "け", "ko" to "こ",
        "kya" to "きゃ", "kyi" to "きぃ", "kyu" to "きゅ", "kye" to "きぇ", "kyo" to "きょ",
        // さ行
        "sa" to "さ", "si" to "し", "shi" to "し", "su" to "す", "se" to "せ", "so" to "そ",
        "sha" to "しゃ", "shu" to "しゅ", "she" to "しぇ", "sho" to "しょ",
        "sya" to "しゃ", "syu" to "しゅ", "sye" to "しぇ", "syo" to "しょ",
        // た行
        "ta" to "た", "ti" to "ち", "chi" to "ち", "tu" to "つ", "tsu" to "つ", "te" to "て", "to" to "と",
        "cha" to "ちゃ", "chu" to "ちゅ", "che" to "ちぇ", "cho" to "ちょ",
        "tya" to "ちゃ", "tyu" to "ちゅ", "tye" to "ちぇ", "tyo" to "ちょ",
        // な行
        "na" to "な", "ni" to "に", "nu" to "ぬ", "ne" to "ね", "no" to "の",
        "nya" to "にゃ", "nyu" to "にゅ", "nye" to "にぇ", "nyo" to "にょ",
        // は行
        "ha" to "は", "hi" to "ひ", "hu" to "ふ", "fu" to "ふ", "he" to "へ", "ho" to "ほ",
        "hya" to "ひゃ", "hyu" to "ひゅ", "hye" to "ひぇ", "hyo" to "ひょ",
        // ま行
        "ma" to "ま", "mi" to "み", "mu" to "む", "me" to "め", "mo" to "も",
        "mya" to "みゃ", "myu" to "みゅ", "mye" to "みぇ", "myo" to "みょ",
        // や行
        "ya" to "や", "yu" to "ゆ", "yo" to "よ",
        // ら行
        "ra" to "ら", "ri" to "り", "ru" to "る", "re" to "れ", "ro" to "ろ",
        "rya" to "りゃ", "ryu" to "りゅ", "rye" to "りぇ", "ryo" to "りょ",
        // わ行・ん
        "wa" to "わ", "wi" to "うぃ", "we" to "うぇ", "wo" to "を",
        "nn" to "ん", "n'" to "ん", "xn" to "ん",
        // が行
        "ga" to "が", "gi" to "ぎ", "gu" to "ぐ", "ge" to "げ", "go" to "ご",
        "gya" to "ぎゃ", "gyu" to "ぎゅ", "gye" to "ぎぇ", "gyo" to "ぎょ",
        // ざ行
        "za" to "ざ", "zi" to "じ", "ji" to "じ", "zu" to "ず", "ze" to "ぜ", "zo" to "ぞ",
        "ja" to "じゃ", "ju" to "じゅ", "je" to "じぇ", "jo" to "じょ",
        "zya" to "じゃ", "zyu" to "じゅ", "zye" to "じぇ", "zyo" to "じょ",
        "jya" to "じゃ", "jyu" to "じゅ", "jye" to "じぇ", "jyo" to "じょ",
        // だ行
        "da" to "だ", "di" to "ぢ", "du" to "づ", "de" to "で", "do" to "ど",
        "dya" to "ぢゃ", "dyu" to "ぢゅ", "dyo" to "ぢょ",
        // ば行
        "ba" to "ば", "bi" to "び", "bu" to "ぶ", "be" to "べ", "bo" to "ぼ",
        "bya" to "びゃ", "byu" to "びゅ", "bye" to "びぇ", "byo" to "びょ",
        // ぱ行
        "pa" to "ぱ", "pi" to "ぴ", "pu" to "ぷ", "pe" to "ぺ", "po" to "ぽ",
        "pya" to "ぴゃ", "pyu" to "ぴゅ", "pye" to "ぴぇ", "pyo" to "ぴょ",
        // ふぁ行・ゔぁ行・小書き
        "fa" to "ふぁ", "fi" to "ふぃ", "fe" to "ふぇ", "fo" to "ふぉ",
        "va" to "ゔぁ", "vi" to "ゔぃ", "vu" to "ゔ", "ve" to "ゔぇ", "vo" to "ゔぉ",
        "la" to "ぁ", "li" to "ぃ", "lu" to "ぅ", "le" to "ぇ", "lo" to "ぉ",
        "xa" to "ぁ", "xi" to "ぃ", "xu" to "ぅ", "xe" to "ぇ", "xo" to "ぉ",
        "lya" to "ゃ", "lyu" to "ゅ", "lyo" to "ょ",
        "xya" to "ゃ", "xyu" to "ゅ", "xyo" to "ょ",
        "ltu" to "っ", "xtu" to "っ", "ltsu" to "っ",
        // 記号
        "-" to "ー", "." to "。", "," to "、"
    )

    private val vowels = setOf('a', 'i', 'u', 'e', 'o')

    /**
     * 入力バッファを解析し、確定可能なひらがなと残りのローマ字バッファを返す。
     */
    fun process(input: String): ConvertResult {
        val lower = input.lowercase()
        val committed = StringBuilder()
        var buf = lower

        while (buf.isNotEmpty()) {
            // 1. 完全一致する最長キーを探す
            if (romajiMap.containsKey(buf)) {
                committed.append(romajiMap[buf])
                buf = ""
                break
            }

            // 2. 促音処理（同じ子音の連続: nn 以外）
            if (buf.length >= 2 &&
                buf[0] == buf[1] &&
                buf[0] != 'n' &&
                buf[0] in 'a'..'z' &&
                buf[0] !in vowels
            ) {
                committed.append("っ")
                buf = buf.substring(1)
                continue
            }

            // 3. 「ん」の確定（n の後ろが母音・y・n・' 以外の文字の場合）
            if (buf.length >= 2 && buf[0] == 'n') {
                val next = buf[1]
                if (next !in vowels && next != 'y' && next != 'n' && next != '\'') {
                    committed.append("ん")
                    buf = buf.substring(1)
                    continue
                }
            }

            // 4. 先頭部分がいずれかのローマ字キーのプレフィックスになっているか確認
            val hasPrefixMatch = romajiMap.keys.any { it.startsWith(buf) }
            if (hasPrefixMatch) {
                break
            }

            // 5. マッチしない先頭1文字はそのまま出力して次へ進む
            committed.append(buf[0])
            buf = buf.substring(1)
        }

        return ConvertResult(committed.toString(), buf)
    }

    /**
     * 未確定の末尾 'n' を 'ん' として確定する（Enter/確定時用）。
     */
    fun flushTrailingN(buffer: String): String {
        return if (buffer.equals("n", ignoreCase = true)) "ん" else buffer
    }

    /**
     * ひらがなをカタカナに変換する。
     */
    fun toKatakana(hiragana: String): String {
        val sb = StringBuilder(hiragana.length)
        for (ch in hiragana) {
            if (ch in 'ぁ'..'ん') {
                sb.append((ch.code + 0x60).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
