package com.searchevo.miuix.data

import android.telephony.PhoneNumberUtils
import java.text.Normalizer

data class ClipboardPhone(val number: String, val standalone: Boolean)

private val phoneCandidate = Regex(
    """(?<![A-Za-z0-9_+*/#=@-])\+?\(?[0-9][0-9 ()-]{5,28}[0-9](?![A-Za-z0-9_+*/#@-])""",
)
private val nonPhoneLabel = Regex("""(?:验证码|取件码|订单号?|单号|流水号|编号|账号|卡号|运单|快递号?)\s*[:：]?\s*$""")
private val domesticNumber = Regex("""1[3-9][0-9]{9}|0[1-9][0-9]{8,10}|[48]00[0-9]{7}""")

/** Only offer a destination when the clip identifies one number. Never forward a dial string or extra text. */
internal fun String.singleClipboardPhone(): ClipboardPhone? {
    if (length !in 8..CopyDirectEngine.MAX_INPUT_LENGTH || none(Char::isDigit)) return null
    val normalized = Normalizer.normalize(trim(), Normalizer.Form.NFKC)
    val text = CopyDirectEngine.withoutWebUrls(normalized)
    var phone: ClipboardPhone? = null
    for (match in phoneCandidate.findAll(text)) {
        val compact = match.value.filter { it == '+' || it in '0'..'9' }
        val candidate = if (compact.startsWith("00")) "+${compact.drop(2)}" else compact
        if (!candidate.startsWith('+') && !domesticNumber.matches(candidate)) continue
        val start = match.range.first
        if (nonPhoneLabel.containsMatchIn(text.substring((start - 16).coerceAtLeast(0), start))) continue
        // Android's bundled numbering plan handles area codes and explicit international prefixes offline.
        val e164 = PhoneNumberUtils.formatNumberToE164(candidate, "CN") ?: continue
        val dialable = if (candidate.startsWith('+')) e164 else candidate
        if (phone != null && phone.number != dialable) return null
        phone = ClipboardPhone(dialable, standalone = match.value == normalized)
    }
    return phone
}
