package com.searchevo.miuix.data

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class AbxXmlDecoderTest {

    @Test
    fun `decodes AOSP ABX v0 binary XML for Volvo-style dynamic shortcuts`() {
        val lockIntentBase = "#Intent;action=android.intent.action.RUN;launchFlags=0x20000000;component=cn.volvo.vcc/.MainActivity;end"
        val abxBytes = buildAbx {
            startDocument()
            startTag("package") {
                attrString("name", "cn.volvo.vcc")
                attrInt("allow-backup", 1)
                startTag("shortcut") {
                    attrString("id", "gcar_shortcut_lock")
                    attrString("title", "远程锁车")
                    attrInt("flags", 1)
                    attrInt("rank", 0)
                    attrBool("enabled", true)
                    startTag("intent") {
                        attrString("intent-base", lockIntentBase)
                        startTag("extras") {
                            startTag("string") {
                                attrString("name", "extraAction")
                                text("gcar_shortcut_lock")
                            }
                            endTag("string")
                            startTag("float") {
                                attrString("name", "confidence")
                                attrFloat("value", 1.5f)
                            }
                            endTag("float")
                            startTag("null") {
                                attrString("name", "emptyNote")
                            }
                            endTag("null")
                        }
                        endTag("extras")
                    }
                    endTag("intent")
                }
                endTag("shortcut")
                startTag("shortcut") {
                    attrString("id", "gcar_shortcut_unlock")
                    attrString("title", "远程解锁")
                    attrInt("flags", 1)
                    attrInt("rank", 1)
                    startTag("intent") {
                        attrString("intent-base", lockIntentBase)
                        startTag("extras") {
                            startTag("string") {
                                attrString("name", "extraAction")
                                text("gcar_shortcut_unlock")
                            }
                            endTag("string")
                        }
                        endTag("extras")
                    }
                    endTag("intent")
                }
                endTag("shortcut")
            }
            endTag("package")
            endDocument()
        }

        assertTrue(AbxXmlDecoder.isAbx(abxBytes))
        assertFalse(AbxXmlDecoder.isAbx("<package/>".toByteArray()))

        val xml = AbxXmlDecoder.decodeToXmlOrNull(abxBytes)
        assertNotNull(xml)

        val parsed = LauncherShortcutsScanner.parseServicePackageXml(
            xmlContent = xml!!,
            pkg = "cn.volvo.vcc",
            appLabel = "沃尔沃汽车",
            appRes = null,
        )

        assertEquals(
            listOf("sys_dyn_cn.volvo.vcc_gcar_shortcut_lock", "sys_dyn_cn.volvo.vcc_gcar_shortcut_unlock"),
            parsed.map { it.id },
        )
        assertEquals(listOf("沃尔沃汽车 · 远程锁车", "沃尔沃汽车 · 远程解锁"), parsed.map { it.name })

        val intents = parsed.map { Intent.parseUri(it.uri, Intent.URI_INTENT_SCHEME) }
        assertEquals(listOf("gcar_shortcut_lock", "gcar_shortcut_unlock"), intents.map { it.getStringExtra("extraAction") })
        assertEquals(listOf("cn.volvo.vcc.MainActivity"), intents.map { it.component?.className }.distinct())
        assertTrue(intents.all { (it.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0 })
    }

    @Test
    fun `parses nested user package wrapper and hex flags`() {
        val xml = """
            <user>
                <package name="cn.volvo.vcc">
                    <shortcut id="climate" title="开启空调" flags="0x1" rank="0" activity="cn.volvo.vcc/.MainActivity">
                        <intent intent-base="#Intent;action=android.intent.action.RUN;end">
                            <extras>
                                <string name="action" value="gcar_shortcut_openClimate" />
                            </extras>
                        </intent>
                    </shortcut>
                </package>
            </user>
        """.trimIndent()

        val parsed = LauncherShortcutsScanner.parseServicePackageXml(
            xmlContent = xml,
            pkg = "cn.volvo.vcc",
            appLabel = "沃尔沃汽车",
            appRes = null,
        )

        val item = parsed.single()
        assertEquals("sys_dyn_cn.volvo.vcc_climate", item.id)
        val intent = Intent.parseUri(item.uri, Intent.URI_INTENT_SCHEME)
        assertEquals("cn.volvo.vcc.MainActivity", intent.component?.className)
        assertEquals("gcar_shortcut_openClimate", intent.getStringExtra("action"))
    }

    private fun buildAbx(block: AbxWriter.() -> Unit): ByteArray {
        val baos = ByteArrayOutputStream()
        AbxWriter(DataOutputStream(baos)).apply(block)
        return baos.toByteArray()
    }

    private class AbxWriter(private val out: DataOutputStream) {
        private val interned = HashMap<String, Int>()

        init {
            out.write(byteArrayOf(0x41, 0x42, 0x58, 0x00))
        }

        private fun writeInterned(value: String) {
            val existing = interned[value]
            if (existing != null) {
                out.writeShort(existing)
            } else {
                out.writeShort(0xFFFF)
                out.writeUTF(value)
                interned[value] = interned.size
            }
        }

        fun startDocument() = out.writeByte(0x00)
        fun endDocument() = out.writeByte(0x01)

        fun startTag(name: String, body: AbxWriter.() -> Unit) {
            out.writeByte(0x32) // TYPE_STRING_INTERNED | START_TAG
            writeInterned(name)
            body()
        }

        fun endTag(name: String) {
            out.writeByte(0x33) // TYPE_STRING_INTERNED | END_TAG
            writeInterned(name)
        }

        fun attrString(name: String, value: String) {
            out.writeByte(0x2F) // TYPE_STRING | ATTRIBUTE
            writeInterned(name)
            out.writeUTF(value)
        }

        fun attrInt(name: String, value: Int) {
            out.writeByte(0x6F) // TYPE_INT | ATTRIBUTE
            writeInterned(name)
            out.writeInt(value)
        }

        fun attrFloat(name: String, value: Float) {
            out.writeByte(0xAF) // TYPE_FLOAT | ATTRIBUTE
            writeInterned(name)
            out.writeFloat(value)
        }

        fun attrBool(name: String, value: Boolean) {
            out.writeByte(if (value) 0xCF else 0xDF)
            writeInterned(name)
        }

        fun text(value: String) {
            out.writeByte(0x24) // TYPE_STRING | TEXT
            out.writeUTF(value)
        }
    }
}
