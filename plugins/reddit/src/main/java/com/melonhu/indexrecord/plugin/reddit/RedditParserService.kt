package com.melonhu.indexrecord.plugin.reddit

import com.melonhu.indexrecord.data.model.RawData
import com.melonhu.indexrecord.parser.reddit.RedditParser
import com.melonhu.indexrecord.plugin.api.PluginItemResultDto
import com.melonhu.indexrecord.plugin.api.PluginReadVisitDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginParserService
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class RedditParserService : PluginParserService() {
    private val advertisingIds = linkedSetOf<String>()

    override fun prepareBatch(items: List<RawCaptureItem>, ctx: ParseContext) {
        advertisingIds.clear()
        for (item in items) {
            val raw = RawData(id = item.rawId, url = item.url, json = item.payloadUtf8(), hostApp = item.hostApp, timestamp = item.timestamp)
            advertisingIds.addAll(RedditParser.advertisingPostIds(raw))
        }
    }

    override fun parseItem(item: RawCaptureItem, ctx: ParseContext): PluginItemResultDto {
        val raw = RawData(id = item.rawId, url = item.url, json = item.payloadUtf8(), hostApp = item.hostApp, timestamp = item.timestamp)
        if (!RedditParser.canHandle(item.cleanUrl, raw)) {
            return PluginItemResultDto.ignored(item.rawId, "URL not handled by RedditParser")
        }
        val mode = ctx.settings["record_mode"] ?: "READ"
        val result = RedditParser.parseResultWithAdvertisingIds(raw, item.cleanUrl, advertisingIds)
        val adPostIds = advertisingIds.map(RedditParser::postId).toSet()
        val visits = if (mode == "READ") {
            RedditParser.readVisits(raw)
                .filterNot { it.postId in adPostIds }
                .map { PluginReadVisitDto(it.postId, it.token, it.captureTime) }
        } else emptyList()
        return LegacyRawParserService.toItemResultDto(item.rawId, result, readVisits = visits)
    }
}
