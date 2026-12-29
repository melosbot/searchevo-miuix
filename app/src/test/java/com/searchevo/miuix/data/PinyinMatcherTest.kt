package com.searchevo.miuix.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinyinMatcherTest {
    @Test
    fun `phrase readings apply within brand names and next to other ambiguous words`() {
        val examples = listOf(
            Triple("中国银行", "zhongguoyinhang", "zgyh"),
            Triple("重庆银行", "chongqingyinhang", "cqyh"),
            Triple("工行手机银行", "gonghangshoujiyinhang", "ghsjyh"),
            Triple("滴滴出行", "didichuxing", "ddcx"),
            Triple("QQ音乐", "qqyinyue", "qqyy"),
            Triple("快乐跳一跳", "kuailetiaoyitiao", "kltyt"),
            Triple("长安汽车", "changanqiche", "caqc"),
            Triple("成长记录", "chengzhangjilu", "czjl"),
            Triple("米家 · Pro 2", "mijiapro2", "mjpro2"),
        )
        for ((label, full, initials) in examples) {
            val index = PinyinMatcher.buildIndex(label)
            assertEquals(label, PinyinMatcher.PinyinIndex(full, initials), index)
            assertTrue(label, PinyinMatcher.score(initials.uppercase(), label, index.fullPinyin, index.initials) > 0)
            assertTrue(label, PinyinMatcher.score(full, label, index.fullPinyin, index.initials) > 0)
        }
    }
}
