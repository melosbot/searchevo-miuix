package com.searchevo.miuix.ocr

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class OnlineOcrEnginesTest {

    @Test
    fun `parseBaiduWordsResult clamps edge and out-of-bounds boxes without throwing`() {
        val json = JSONObject().put(
            "words_result",
            JSONArray()
                .put(
                    JSONObject().put("words", "右边界").put(
                        "location",
                        JSONObject().put("left", 1000).put("top", 2000).put("width", 50).put("height", 30),
                    ),
                )
                .put(
                    JSONObject().put("words", "负坐标").put(
                        "location",
                        JSONObject().put("left", -20).put("top", -10).put("width", 0).put("height", 0),
                    ),
                )
                .put(
                    JSONObject().put("words", "正常文本").put(
                        "location",
                        JSONObject().put("left", 10).put("top", 20).put("width", 100).put("height", 40),
                    ),
                ),
        )

        val blocks = OnlineOcrEngines.parseBaiduWordsResult(
            json = json,
            scaleX = 1.5f,
            scaleY = 1.5f,
            maxW = 1000,
            maxH = 2000,
        )

        assertEquals(3, blocks.size)
        for (block in blocks) {
            assertTrue("left < right: ${block.rect}", block.rect.left < block.rect.right)
            assertTrue("top < bottom: ${block.rect}", block.rect.top < block.rect.bottom)
            assertTrue(block.rect.left in 0 until 1000)
            assertTrue(block.rect.right in 1..1000)
            assertTrue(block.rect.top in 0 until 2000)
            assertTrue(block.rect.bottom in 1..2000)
        }
        assertEquals("正常文本", blocks[2].text)
        assertEquals(15, blocks[2].rect.left)
        assertEquals(30, blocks[2].rect.top)
        assertEquals(165, blocks[2].rect.right)
        assertEquals(90, blocks[2].rect.bottom)
    }

    @Test
    fun `parseBaiduWordsResult returns empty list for zero-dimension images`() {
        val json = JSONObject().put(
            "words_result",
            JSONArray().put(
                JSONObject().put("words", "hello").put(
                    "location",
                    JSONObject().put("left", 0).put("top", 0).put("width", 10).put("height", 10),
                ),
            ),
        )
        assertTrue(OnlineOcrEngines.parseBaiduWordsResult(json, 1f, 1f, 0, 100).isEmpty())
        assertTrue(OnlineOcrEngines.parseBaiduWordsResult(json, 1f, 1f, 100, 0).isEmpty())
    }
}
