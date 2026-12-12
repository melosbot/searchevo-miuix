package com.searchevo.miuix.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class GoogleTranslateClientTest {

    @Test
    fun `resolveTargetCode switches between zh-CN and en automatically`() {
        assertEquals("en", GoogleTranslateClient.resolveTargetCode("你好，世界", TranslateTargetLang.AUTO))
        assertEquals("zh-CN", GoogleTranslateClient.resolveTargetCode("Hello world", TranslateTargetLang.AUTO))
        assertEquals("ja", GoogleTranslateClient.resolveTargetCode("你好", TranslateTargetLang.JA))
        assertEquals("ko", GoogleTranslateClient.resolveTargetCode("Hello", TranslateTargetLang.KO))
    }

    @Test
    fun `parseGtxResponse joins multi-segment translations and extracts source language`() {
        val sample = """[[["你好，","Hello, ",null,null,10],["世界","world",null,null,1]],null,"en"]"""
        val parsed = GoogleTranslateClient.parseGtxResponse(sample, "zh-CN")
        assertNotNull(parsed)
        assertEquals("你好，世界", parsed!!.translatedText)
        assertEquals("en", parsed.detectedSourceLang)
        assertEquals("zh-CN", parsed.targetLang)
    }

    @Test
    fun `parseClients5Response handles array and nested pair formats`() {
        val pairJson = """[["Hello world","zh-CN"]]"""
        val pairParsed = GoogleTranslateClient.parseClients5Response(pairJson, "en")
        assertNotNull(pairParsed)
        assertEquals("Hello world", pairParsed!!.translatedText)
        assertEquals("zh-CN", pairParsed.detectedSourceLang)

        val simpleJson = """["测试文本"]"""
        val simpleParsed = GoogleTranslateClient.parseClients5Response(simpleJson, "zh-CN")
        assertNotNull(simpleParsed)
        assertEquals("测试文本", simpleParsed!!.translatedText)
        assertEquals("auto", simpleParsed.detectedSourceLang)

        assertNull(GoogleTranslateClient.parseGtxResponse("[]", "en"))
    }

    @Test
    fun `formatLangDisplay maps common ISO codes to Chinese labels`() {
        assertEquals("中文", GoogleTranslateClient.formatLangDisplay("zh-CN"))
        assertEquals("英文", GoogleTranslateClient.formatLangDisplay("en"))
        assertEquals("日文", GoogleTranslateClient.formatLangDisplay("ja"))
        assertEquals("韩文", GoogleTranslateClient.formatLangDisplay("ko"))
    }
}
