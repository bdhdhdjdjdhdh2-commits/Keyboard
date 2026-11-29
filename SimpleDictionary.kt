package com.example.simplekeyboard

/**
 * 簡易オフライン変換辞書（ひらがな → 漢字・よく使う語句候補）。
 * 実用時はRoomやMozc等の辞書エンジンへ拡張可能。
 */
object SimpleDictionary {

    private val entries: Map<String, List<String>> = mapOf(
        "あ" to listOf("亜", "あ"),
        "あい" to listOf("愛", "会い", "合い"),
        "あした" to listOf("明日", "あした"),
        "ありがとう" to listOf("ありがとう", "有難う", "ありがとうございます"),
        "ある" to listOf("ある", "有る", "在る"),
        "いえ" to listOf("家", "いえ"),
        "いく" to listOf("行く", "いく", "幾"),
        "いま" to listOf("今", "居間"),
        "おねがい" to listOf("お願い", "お願いします"),
        "おはよう" to listOf("おはよう", "おはようございます"),
        "かいぎ" to listOf("会議", "懐疑"),
        "かくにん" to listOf("確認"),
        "きょう" to listOf("今日", "京", "強"),
        "きのう" to listOf("昨日", "機能"),
        "こんにちは" to listOf("こんにちは", "今日は"),
        "こんばんは" to listOf("こんばんは", "今晩は"),
        "しごと" to listOf("仕事"),
        "すみません" to listOf("すみません", "済みません"),
        "せってい" to listOf("設定"),
        "だいがく" to listOf("大学"),
        "でんわ" to listOf("電話"),
        "とうきょう" to listOf("東京"),
        "ともだち" to listOf("友達"),
        "にほん" to listOf("日本", "二本"),
        "にほんご" to listOf("日本語"),
        "ねむい" to listOf("眠い"),
        "はい" to listOf("はい", "灰", "肺"),
        "べんきょう" to listOf("勉強"),
        "ほん" to listOf("本"),
        "まち" to listOf("町", "街", "待ち"),
        "みず" to listOf("水"),
        "めーる" to listOf("メール"),
        "もんだい" to listOf("問題"),
        "やすみ" to listOf("休み"),
        "よろしく" to listOf("よろしく", "よろしくお願いします"),
        "れんらく" to listOf("連絡"),
        "わたし" to listOf("私", "渡し")
    )

    fun getCandidates(hiragana: String): List<String> {
        if (hiragana.isEmpty()) return emptyList()
        val result = linkedSetOf<String>()
        entries[hiragana]?.let { result.addAll(it) }
        result.add(hiragana)
        val katakana = RomajiConverter.toKatakana(hiragana)
        if (katakana != hiragana) {
            result.add(katakana)
        }
        return result.toList()
    }
}
