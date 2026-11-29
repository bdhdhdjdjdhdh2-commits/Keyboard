package com.example.simplekeyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class RomajiConverterTest {

    @Test
    fun testBasicHiraganaConversion() {
        val res = RomajiConverter.process("ka")
        assertEquals("か", res.committedHiragana)
        assertEquals("", res.remainingBuffer)
    }

    @Test
    fun testSokuonAndN() {
        val res1 = RomajiConverter.process("kk")
        assertEquals("っ", res1.committedHiragana)
        assertEquals("k", res1.remainingBuffer)

        val res2 = RomajiConverter.process("kantan")
        assertEquals("かんた", res2.committedHiragana)
        assertEquals("n", res2.remainingBuffer)
    }

    @Test
    fun testKatakana() {
        assertEquals("カタカナ", RomajiConverter.toKatakana("かたかな"))
    }
}
