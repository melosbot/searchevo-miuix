package com.searchevo.miuix.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyDirectEngineTest {

    @Test
    fun `built-in rules cover all TaplusEnhance app rules plus Telegram X and audited fallbacks`() {
        assertEquals(67, CopyDirectRules.builtIn.size)
        CopyDirectRules.builtIn.forEach { rule ->
            assertTrue("rule ${rule.name} must bind a packageName", rule.packageName.isNotBlank())
            assertTrue("rule ${rule.name} must have triggers", rule.triggerRegexes.isNotEmpty())
            rule.extractRegexes.size
        }
    }

    @Test
    fun `expands capture groups, optional params, and placeholders across common apps`() {
        // 123Pan with password (r1 + optional r2)
        val panWithPwd = CopyDirectEngine.matchCandidates(
            "分享链接 https://www.123pan.com/s/AbCd-1234 提取码: 9x8y",
        ).first()
        assertEquals("com.mfcloudcalculate.networkdisk", panWithPwd.packageName)
        assertEquals(
            "pan://umeng.com/share/list?sharePwd=9x8y&_sdk_=umeng&action=share_list&shareKey=AbCd-1234",
            panWithPwd.destinationUri,
        )

        // 123Pan without optional password
        val panNoPwd = CopyDirectEngine.matchCandidates("https://www.123pan.com/s/AbCd-1234").first()
        assertEquals(
            "pan://umeng.com/share/list?sharePwd=&_sdk_=umeng&action=share_list&shareKey=AbCd-1234",
            panNoPwd.destinationUri,
        )

        // Bilibili video (p1) & dynamic (r1_2) & b23 short link (url:input)
        val biliVideo = CopyDirectEngine.matchCandidates("快看 https://www.bilibili.com/video/BV1xx411c7mD/").toList()
        assertTrue(biliVideo.any { it.packageName == "tv.danmaku.bili" && it.destinationUri == "bilibili://video/BV1xx411c7mD" })

        val biliDyn = CopyDirectEngine.matchCandidates("https://t.bilibili.com/opus/987654321").first()
        assertEquals("bilibili://following/detail/987654321", biliDyn.destinationUri)

        val biliShort = CopyDirectEngine.matchCandidates("【视频】 https://b23.tv/abcDEF12").first()
        assertEquals("https://b23.tv/abcDEF12", biliShort.destinationUri)

        // Coolapk intent:// with raw:r1 cleanly strips trailing Chinese text (no broken URI)
        val coolapk = CopyDirectEngine.matchCandidates("看看这个 https://www.coolapk.com/feed/123456 太强了").first()
        assertTrue(coolapk.isIntentUri)
        assertEquals(
            "intent://www.coolapk.com/feed/123456#Intent;scheme=coolmarket;package=com.coolapk.market;end",
            coolapk.destinationUri,
        )

        // Weibo alphanumeric post ID, Xiaohongshu xhslink short URL, Idlefish goofish, Zhihu zhuanlan
        val weibo = CopyDirectEngine.matchCandidates("https://weibo.com/123456789/O8xYzAbCd").first()
        assertEquals("sinaweibo://detail?mblogid=O8xYzAbCd", weibo.destinationUri)

        val xhsShort = CopyDirectEngine.matchCandidates("好物分享 http://xhslink.com/a/AbCdEf12 复制打开").first()
        assertEquals("com.xingin.xhs", xhsShort.packageName)
        assertEquals("http://xhslink.com/a/AbCdEf12", xhsShort.destinationUri)

        val idlefish = CopyDirectEngine.matchCandidates("【闲鱼】https://m.tb.cn/h.g123456 快来捡漏").first()
        assertEquals("com.taobao.idlefish", idlefish.packageName)

        val zhihuCol = CopyDirectEngine.matchCandidates("https://zhuanlan.zhihu.com/p/654321000").first()
        assertEquals("com.zhihu.android", zhihuCol.packageName)

        // Underscore code identifier must not false-trigger Taobao share code
        assertTrue(CopyDirectEngine.matchCandidates("_privateToken12345_").toList().isEmpty())
    }

    @Test
    fun `private scheme rules pass matched URI raw without double scheme or percent-encoding`() {
        val heybox = CopyDirectEngine.matchCandidates("打开 heybox://post/998811").first()
        assertEquals("com.max.xiaoheihe", heybox.packageName)
        assertEquals("heybox://post/998811", heybox.destinationUri)

        val thunder = CopyDirectEngine.matchCandidates("下载 thunder://QUFodHRwOi8vZXhhbXBsZS5jb20vWlo=").first()
        assertEquals("com.xunlei.downloadprovider", thunder.packageName)
        assertEquals("thunder://QUFodHRwOi8vZXhhbXBsZS5jb20vWlo=", thunder.destinationUri)

        val magnet = CopyDirectEngine.matchCandidates(
            "种子 magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567&dn=test",
        ).first()
        assertEquals("com.xunlei.downloadprovider", magnet.packageName)
        assertEquals(
            "magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567&dn=test",
            magnet.destinationUri,
        )
    }

    @Test
    fun `tracking numbers extract extras and empty-template rules resolve home launch`() {
        val cainiao = CopyDirectEngine.matchCandidates("您的顺丰快递单号 SF1234567890123 已发出").first()
        assertEquals("com.cainiao.wireless", cainiao.packageName)
        assertEquals("guoguo://go/query_package_pro", cainiao.destinationUri)
        assertEquals("1", cainiao.extras["operationType"])
        assertEquals("SF1234567890123", cainiao.extras["mailNo"])

        // YT tracking numbers are uppercase-only and include Cainiao launcher + Alipay fallbacks
        val ytCandidates = CopyDirectEngine.matchCandidates("YT7658762372062").toList()
        assertEquals("com.cainiao.wireless", ytCandidates[0].packageName)
        assertEquals("YT7658762372062", ytCandidates[0].extras["mailNo"])
        assertTrue(ytCandidates.any { it.packageName == "com.cainiao.wireless" && it.destinationUri.isEmpty() })
        assertTrue(ytCandidates.any { it.packageName == "com.eg.android.AlipayGphone" })
        assertTrue(CopyDirectEngine.matchCandidates("yt7658762372062").toList().isEmpty())

        val taobaoCode = CopyDirectEngine.matchCandidates("复制打开淘宝 ￥Ab12Cd34Ef￥ 抢购").first()
        assertEquals("com.taobao.taobao", taobaoCode.packageName)
        assertEquals("", taobaoCode.destinationUri)
    }

    @Test
    fun `priority ordering prevents address and tracking rules from hijacking app links`() {
        val douyinWithCity = CopyDirectEngine.matchCandidates(
            "北京市朝阳区美食探店 https://v.douyin.com/AbCdEf12/",
        ).toList()
        assertEquals("com.ss.android.ugc.aweme", douyinWithCity.first().packageName)
        assertFalse(
            "address rules must skip text containing http URLs",
            douyinWithCity.any { it.packageName == "com.autonavi.minimap" },
        )

        val githubWithTrackingLikeId = CopyDirectEngine.matchCandidates(
            "https://github.com/user/repo/issues/7123456789012",
        ).toList()
        assertEquals("com.github.android", githubWithTrackingLikeId.first().packageName)
        assertFalse(
            "tracking rules must skip text containing http URLs",
            githubWithTrackingLikeId.any { it.packageName == "com.cainiao.wireless" },
        )

        // Plain address text without URL still matches map rules with URL-encoded keywords
        val address = CopyDirectEngine.matchCandidates("北京市海淀区中关村大街1号海龙大厦").first()
        assertEquals("com.autonavi.minimap", address.packageName)
        assertTrue(address.destinationUri.startsWith("androidamap://poi?keywords="))
        assertFalse(address.destinationUri.contains(" "))
    }

    @Test
    fun `plain generic web URL and oversized text do not match`() {
        val plainUrl = CopyDirectEngine.matchCandidates("https://example.com/article/123").toList()
        assertTrue(plainUrl.isEmpty())

        val huge = "https://github.com/a/b " + "x".repeat(CopyDirectEngine.MAX_INPUT_LENGTH + 10)
        assertTrue(CopyDirectEngine.matchCandidates(huge).toList().isEmpty())
    }

    @Test
    fun `telegram X package and invite or post links are supported`() {
        val candidates = CopyDirectEngine.matchCandidates("https://t.me/searchevo_channel").toList()
        assertNotNull(candidates.firstOrNull { it.packageName == "org.thunderdog.challegram" })

        val post = CopyDirectEngine.matchCandidates("https://t.me/searchevo_channel/42").first()
        assertEquals("org.telegram.messenger", post.packageName)
        assertEquals("https://t.me/searchevo_channel/42", post.destinationUri)

        val invite = CopyDirectEngine.matchCandidates("https://t.me/+AbCdEf12345").first()
        assertEquals("org.telegram.messenger", invite.packageName)
        assertEquals("https://t.me/+AbCdEf12345", invite.destinationUri)
    }
}
