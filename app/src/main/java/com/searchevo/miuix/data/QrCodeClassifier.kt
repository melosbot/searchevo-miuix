package com.searchevo.miuix.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import java.net.URLEncoder

enum class QrContentType(val badge: String, val subtitle: String) {
    ALIPAY("支付宝码", "可直接拉起支付宝识别或付款"),
    WECHAT("微信码", "可直达微信处理或拉起微信扫一扫"),
    AGGREGATE_PAY("聚合收款码", "同时支持支付宝与微信打开"),
    WIFI("Wi-Fi 配置", "解析无线网络名称与密码"),
    URL("网页链接", "可在浏览器或指定应用中打开"),
    BARCODE("商品条形码", "支持搜索商品或比价"),
    TEXT("纯文本", "可搜索、复制或进入 Jieba 分词"),
}

data class WifiQrInfo(
    val ssid: String,
    val password: String,
    val security: String,
)

data class ParsedQrResult(
    val rawText: String,
    val formatName: String,
    val type: QrContentType,
    val wifiInfo: WifiQrInfo? = null,
)

object QrCodeClassifier {

    private const val PKG_ALIPAY = "com.eg.android.AlipayGphone"
    private const val PKG_WECHAT = "com.tencent.mm"

    private val barcodeFormats = setOf("EAN_13", "EAN_8", "UPC_A", "UPC_E", "CODE_128", "CODE_39", "ITF")

    private val aggregatePayHosts = setOf(
        "qr.95516.com",
        "qr.shouqianba.com",
        "pay.swiftpass.cn",
        "qr.fuiou.com",
        "qr.lakala.com",
        "q.meituan.com",
        "pay.weixin.qq.com",
        "qr.icbc.com.cn",
        "qr.ccb.com",
        "qr.abchina.com",
        "qr.boc.cn",
        "qr.cmbchina.com",
    )

    private val wifiSsidRegex = Regex("""(?:^|[;:])S:((?:\\.|[^;])*)""", RegexOption.IGNORE_CASE)
    private val wifiPassRegex = Regex("""(?:^|[;:])P:((?:\\.|[^;])*)""", RegexOption.IGNORE_CASE)
    private val wifiTypeRegex = Regex("""(?:^|[;:])T:((?:\\.|[^;])*)""", RegexOption.IGNORE_CASE)

    fun classify(raw: String, formatName: String): ParsedQrResult {
        val text = raw.trim()
        val lower = text.lowercase()

        if (formatName in barcodeFormats) {
            return ParsedQrResult(text, formatName, QrContentType.BARCODE)
        }

        if (lower.startsWith("wifi:")) {
            return ParsedQrResult(text, formatName, QrContentType.WIFI, parseWifi(text))
        }

        if (
            lower.startsWith("alipays://") ||
            lower.startsWith("alipayqr://") ||
            lower.startsWith("alipayss://") ||
            lower.contains("qr.alipay.com") ||
            lower.contains("alipay.com/") ||
            lower.contains("alipay.hk/")
        ) {
            return ParsedQrResult(text, formatName, QrContentType.ALIPAY)
        }

        if (
            lower.startsWith("wxp://") ||
            lower.startsWith("weixin://") ||
            lower.contains("weixin.qq.com") ||
            lower.contains("u.wechat.com") ||
            lower.contains("work.weixin.qq.com")
        ) {
            return ParsedQrResult(text, formatName, QrContentType.WECHAT)
        }

        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            val host = runCatching { Uri.parse(text).host?.lowercase().orEmpty() }.getOrDefault("")
            if (host.isNotEmpty() && aggregatePayHosts.any { host == it || host.endsWith(".$it") }) {
                return ParsedQrResult(text, formatName, QrContentType.AGGREGATE_PAY)
            }
            return ParsedQrResult(text, formatName, QrContentType.URL)
        }

        if (lower.contains("://")) {
            return ParsedQrResult(text, formatName, QrContentType.URL)
        }

        return ParsedQrResult(text, formatName, QrContentType.TEXT)
    }

    private fun parseWifi(raw: String): WifiQrInfo {
        fun extract(regex: Regex): String {
            return regex.find(raw)?.groupValues?.getOrNull(1)
                ?.replace("\\;", ";")
                ?.replace("\\:", ":")
                ?.replace("\\\\", "\\")
                .orEmpty()
        }
        return WifiQrInfo(
            ssid = extract(wifiSsidRegex).ifBlank { "未知网络" },
            password = extract(wifiPassRegex),
            security = extract(wifiTypeRegex).ifBlank { "无加密" },
        )
    }

    fun isInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    fun isAlipayInstalled(context: Context): Boolean = isInstalled(context, PKG_ALIPAY)
    fun isWeChatInstalled(context: Context): Boolean = isInstalled(context, PKG_WECHAT)

    /**
     * Opens any QR payload (Alipay QR, aggregate merchant QR, or URL) directly in Alipay's QR handler.
     */
    fun openInAlipay(context: Context, rawText: String): Boolean {
        val text = rawText.trim()
        val targetUri = if (
            text.startsWith("alipays://", ignoreCase = true) ||
            text.startsWith("alipayqr://", ignoreCase = true) ||
            text.startsWith("alipayss://", ignoreCase = true)
        ) {
            text
        } else {
            val encoded = URLEncoder.encode(text, Charsets.UTF_8.name())
            "alipays://platformapi/startapp?saId=10000007&qrcode=$encoded"
        }

        val primaryIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage(PKG_ALIPAY)
        }
        if (runCatching { context.startActivity(primaryIntent) }.isSuccess) {
            return true
        }

        // Fallback: open without explicit package restriction
        val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(fallbackIntent) }.isSuccess) {
            return true
        }

        // Last resort: open Alipay scanner directly
        val scanIntent = Intent(Intent.ACTION_VIEW, Uri.parse("alipayqr://platformapi/startapp?saId=10000007")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(scanIntent) }.isSuccess
    }

    /**
     * Opens a WeChat QR payload in WeChat:
     * 1) For direct `weixin://` scheme, invokes WeChat VIEW directly.
     * 2) For `wxp://`, `u.wechat.com`, `weixin.qq.com`, or aggregate merchant codes (which WeChat restricts
     *    external direct jump for security), copies payload to clipboard and launches WeChat Scanner directly.
     * Returns pair(launched, usedScannerFallback).
     */
    fun openInWeChat(context: Context, rawText: String): Pair<Boolean, Boolean> {
        val text = rawText.trim()
        if (text.startsWith("weixin://", ignoreCase = true)) {
            val direct = Intent(Intent.ACTION_VIEW, Uri.parse(text)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                setPackage(PKG_WECHAT)
            }
            if (runCatching { context.startActivity(direct) }.isSuccess) {
                return true to false
            }
        }

        // Copy raw QR text so user can paste/open inside WeChat if needed, then jump straight into WeChat Scan
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("微信二维码内容", text))

        val scanShortcut = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(PKG_WECHAT, "com.tencent.mm.ui.LauncherUI")
            putExtra("LauncherUI.From.Scaner.Shortcut", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (runCatching { context.startActivity(scanShortcut) }.isSuccess) {
            return true to true
        }

        // Fallback: try launching WeChat main activity
        val launch = context.packageManager.getLaunchIntentForPackage(PKG_WECHAT)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launch != null && runCatching { context.startActivity(launch) }.isSuccess) {
            return true to true
        }
        return false to true
    }

    fun openWifiSettings(context: Context) {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
