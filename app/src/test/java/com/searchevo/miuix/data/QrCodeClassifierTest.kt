package com.searchevo.miuix.data

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class QrCodeClassifierTest {

    @Test
    fun `urls containing pay or cashier substrings are not misclassified as aggregate payment codes`() {
        val ordinaryUrls = listOf(
            "https://docs.example.com/payload/format",
            "https://github.com/org/payment-sdk",
            "https://blog.example.org/cashier-guide",
            "https://notqr.95516.com.evil.example/pay",
        )
        for (url in ordinaryUrls) {
            assertEquals(
                "Expected URL for $url",
                QrContentType.URL,
                QrCodeClassifier.classify(url, "QR_CODE").type,
            )
        }
    }

    @Test
    fun `known aggregate payment hosts and subdomains classify as AGGREGATE_PAY`() {
        for (url in listOf(
            "https://qr.95516.com/00010000/123456",
            "https://m.qr.shouqianba.com/abc",
            "https://pay.swiftpass.cn/order/99",
        )) {
            assertEquals(
                "Expected AGGREGATE_PAY for $url",
                QrContentType.AGGREGATE_PAY,
                QrCodeClassifier.classify(url, "QR_CODE").type,
            )
        }
    }

    @Test
    fun `wifi, alipay, wechat, and barcodes classify and parse accurately`() {
        val wifi = QrCodeClassifier.classify("WIFI:T:WPA;S:Office\\:5G;P:pass\\;123;;", "QR_CODE")
        assertEquals(QrContentType.WIFI, wifi.type)
        val wifiInfo = checkNotNull(wifi.wifiInfo)
        assertEquals("Office:5G", wifiInfo.ssid)
        assertEquals("pass;123", wifiInfo.password)
        assertEquals("WPA", wifiInfo.security)

        assertEquals(QrContentType.ALIPAY, QrCodeClassifier.classify("https://qr.alipay.com/fkx123", "QR_CODE").type)
        assertEquals(QrContentType.WECHAT, QrCodeClassifier.classify("wxp://f2f0abc", "QR_CODE").type)
        assertEquals(QrContentType.BARCODE, QrCodeClassifier.classify("6901234567890", "EAN_13").type)
        assertEquals(QrContentType.TEXT, QrCodeClassifier.classify("纯文本内容", "QR_CODE").type)
    }
}
