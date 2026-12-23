package com.melonhu.indexrecord.plugin.parser

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Lightweight, platform-agnostic JSON helpers for plugin parser services
 * building declarative `StandardMetadataDto` objects.
 */
object PluginMetadataHelpers {
    fun parseExtraObject(raw: String?): JsonObject =
        if (raw.isNullOrBlank()) JsonObject()
        else runCatching { JsonParser.parseString(raw).asJsonObject }.getOrElse { JsonObject() }

    fun JsonObject.optStr(vararg keys: String): String {
        for (k in keys) {
            val v = get(k)?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim()
            if (!v.isNullOrEmpty()) return v
        }
        return ""
    }

    fun JsonObject.optLong(vararg keys: String): Long? {
        for (k in keys) {
            val el = get(k) ?: continue
            val parsed = parseLong(el)
            if (parsed != null) return parsed
        }
        return null
    }

    fun JsonObject.optNonNegativeLong(vararg keys: String): Long? =
        optLong(*keys)?.takeIf { it >= 0L }

    fun JsonObject.optDouble(vararg keys: String): Double? {
        for (k in keys) {
            val p = get(k)?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asJsonPrimitive ?: continue
            val d = p.asString.toDoubleOrNull()?.takeIf { it.isFinite() }
            if (d != null) return d
        }
        return null
    }

    fun JsonObject.optBool(key: String): Boolean? {
        val p = get(key)?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asJsonPrimitive ?: return null
        return when {
            p.isBoolean -> p.asBoolean
            p.isString -> p.asString.toBooleanStrictOrNull()
            else -> null
        }
    }

    fun JsonObject.optStrList(key: String): List<String> {
        val arr = get(key)?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            when {
                el.isJsonPrimitive -> el.asString.trim().takeIf { it.isNotEmpty() }
                el.isJsonObject -> el.asJsonObject.optStr("name", "title").takeIf { it.isNotEmpty() }
                else -> null
            }
        }
    }

    fun formatDurationLabel(durationSeconds: Long?): String = durationSeconds?.takeIf { it > 0L }?.let { seconds ->
        val hours = seconds / 3600
        val minutes = seconds / 60 % 60
        val remainder = (seconds % 60).toString().padStart(2, '0')
        if (hours == 0L) "$minutes:$remainder" else "$hours:${minutes.toString().padStart(2, '0')}:$remainder"
    }.orEmpty()

    private fun parseLong(el: JsonElement): Long? {
        if (!el.isJsonPrimitive || el.isJsonNull) return null
        val p = el.asJsonPrimitive
        if (p.isNumber) return runCatching { p.asLong }.getOrNull()
        if (p.isString) return p.asString.trim().toLongOrNull()
        return null
    }
}
