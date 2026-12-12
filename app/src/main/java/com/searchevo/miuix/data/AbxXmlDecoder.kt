package com.searchevo.miuix.data

import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.EOFException
import java.util.Base64

/**
 * Pure-Kotlin decoder for Android 12+ AOSP Binary XML (`ABX\0`, `BinaryXmlSerializer` v0).
 *
 * Allows SearchEVO to decode `/data/system_ce/0/shortcut_service` files directly in-process
 * from raw bytes without spawning slow `abx2xml` (`app_process` / ART JVM) subprocesses.
 */
internal object AbxXmlDecoder {

    private val MAGIC = byteArrayOf(0x41, 0x42, 0x58, 0x00) // "ABX\0"

    private const val EVENT_START_DOCUMENT = 0x00
    private const val EVENT_END_DOCUMENT = 0x01
    private const val EVENT_START_TAG = 0x02
    private const val EVENT_END_TAG = 0x03
    private const val EVENT_TEXT = 0x04
    private const val EVENT_CDSECT = 0x05
    private const val EVENT_ENTITY_REF = 0x06
    private const val EVENT_IGNORABLE_WHITESPACE = 0x07
    private const val EVENT_PROCESSING_INSTRUCTION = 0x08
    private const val EVENT_COMMENT = 0x09
    private const val EVENT_DOCDECL = 0x0A
    private const val EVENT_ATTRIBUTE = 0x0F

    private const val TYPE_NULL = 0x10
    private const val TYPE_STRING = 0x20
    private const val TYPE_STRING_INTERNED = 0x30
    private const val TYPE_BYTES_HEX = 0x40
    private const val TYPE_BYTES_BASE64 = 0x50
    private const val TYPE_INT = 0x60
    private const val TYPE_INT_HEX = 0x70
    private const val TYPE_LONG = 0x80
    private const val TYPE_LONG_HEX = 0x90
    private const val TYPE_FLOAT = 0xA0
    private const val TYPE_DOUBLE = 0xB0
    private const val TYPE_BOOLEAN_TRUE = 0xC0
    private const val TYPE_BOOLEAN_FALSE = 0xD0

    fun isAbx(bytes: ByteArray): Boolean =
        bytes.size >= MAGIC.size &&
            bytes[0] == MAGIC[0] &&
            bytes[1] == MAGIC[1] &&
            bytes[2] == MAGIC[2] &&
            bytes[3] == MAGIC[3]

    fun decodeToXmlOrNull(bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        if (!isAbx(bytes)) {
            return bytes.toString(Charsets.UTF_8)
        }
        return runCatching { decodeAbxStream(bytes) }.getOrNull()
    }

    private fun decodeAbxStream(bytes: ByteArray): String {
        val dis = DataInputStream(ByteArrayInputStream(bytes, MAGIC.size, bytes.size - MAGIC.size))
        val internedStrings = ArrayList<String>(64)
        val out = StringBuilder(bytes.size * 2)
        var openStartTag = false

        fun readInternedUtf(): String {
            val ref = dis.readUnsignedShort()
            return if (ref == 0xFFFF) {
                val s = dis.readUTF()
                internedStrings.add(s)
                s
            } else {
                internedStrings[ref]
            }
        }

        fun readTypedValue(type: Int): String? = when (type) {
            TYPE_NULL -> null
            TYPE_STRING -> dis.readUTF()
            TYPE_STRING_INTERNED -> readInternedUtf()
            TYPE_BYTES_HEX -> {
                val len = dis.readUnsignedShort()
                val buf = ByteArray(len)
                dis.readFully(buf)
                buildString(len * 2) {
                    for (b in buf) {
                        val v = b.toInt() and 0xFF
                        append("0123456789abcdef"[v ushr 4])
                        append("0123456789abcdef"[v and 0x0F])
                    }
                }
            }
            TYPE_BYTES_BASE64 -> {
                val len = dis.readUnsignedShort()
                val buf = ByteArray(len)
                dis.readFully(buf)
                Base64.getEncoder().encodeToString(buf)
            }
            TYPE_INT -> dis.readInt().toString()
            TYPE_INT_HEX -> "0x" + Integer.toHexString(dis.readInt())
            TYPE_LONG -> dis.readLong().toString()
            TYPE_LONG_HEX -> "0x" + java.lang.Long.toHexString(dis.readLong())
            TYPE_FLOAT -> dis.readFloat().toString()
            TYPE_DOUBLE -> dis.readDouble().toString()
            TYPE_BOOLEAN_TRUE -> "true"
            TYPE_BOOLEAN_FALSE -> "false"
            else -> error("Unsupported ABX type: 0x${Integer.toHexString(type)}")
        }

        fun closeOpenTagIfNeeded() {
            if (openStartTag) {
                out.append('>')
                openStartTag = false
            }
        }

        while (true) {
            val token = try {
                dis.readUnsignedByte()
            } catch (_: EOFException) {
                break
            }
            val event = token and 0x0F
            val type = token and 0xF0

            when (event) {
                EVENT_START_DOCUMENT -> Unit
                EVENT_END_DOCUMENT -> {
                    closeOpenTagIfNeeded()
                    break
                }
                EVENT_START_TAG -> {
                    closeOpenTagIfNeeded()
                    val tagName = readInternedUtf()
                    out.append('<').append(tagName)
                    openStartTag = true
                }
                EVENT_ATTRIBUTE -> {
                    val attrName = readInternedUtf()
                    val attrVal = readTypedValue(type)
                    if (attrVal != null) {
                        out.append(' ')
                            .append(attrName)
                            .append("=\"")
                            .appendXmlEscaped(attrVal, forAttribute = true)
                            .append('"')
                    }
                }
                EVENT_END_TAG -> {
                    val tagName = readInternedUtf()
                    if (openStartTag) {
                        out.append("/>")
                        openStartTag = false
                    } else {
                        out.append("</").append(tagName).append('>')
                    }
                }
                EVENT_TEXT, EVENT_CDSECT -> {
                    closeOpenTagIfNeeded()
                    val text = readTypedValue(type).orEmpty()
                    out.appendXmlEscaped(text, forAttribute = false)
                }
                EVENT_IGNORABLE_WHITESPACE -> {
                    closeOpenTagIfNeeded()
                    readTypedValue(type)?.let { out.append(it) }
                }
                EVENT_ENTITY_REF -> {
                    closeOpenTagIfNeeded()
                    val name = readTypedValue(type).orEmpty()
                    if (name.isNotEmpty()) out.append('&').append(name).append(';')
                }
                EVENT_PROCESSING_INSTRUCTION -> {
                    closeOpenTagIfNeeded()
                    val pi = readTypedValue(type).orEmpty()
                    out.append("<?").append(pi).append("?>")
                }
                EVENT_COMMENT -> {
                    closeOpenTagIfNeeded()
                    val comment = readTypedValue(type).orEmpty()
                    out.append("<!--").append(comment).append("-->")
                }
                EVENT_DOCDECL -> {
                    closeOpenTagIfNeeded()
                    val decl = readTypedValue(type).orEmpty()
                    out.append("<!DOCTYPE").append(decl).append('>')
                }
                else -> error("Unsupported ABX event: 0x${Integer.toHexString(event)}")
            }
        }
        closeOpenTagIfNeeded()
        return out.toString()
    }

    private fun StringBuilder.appendXmlEscaped(text: String, forAttribute: Boolean): StringBuilder {
        for (ch in text) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> if (forAttribute) append("&quot;") else append(ch)
                '\n' -> if (forAttribute) append("&#10;") else append(ch)
                '\r' -> if (forAttribute) append("&#13;") else append(ch)
                '\t' -> if (forAttribute) append("&#9;") else append(ch)
                else -> append(ch)
            }
        }
        return this
    }
}
