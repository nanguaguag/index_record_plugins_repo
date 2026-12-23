package com.melonhu.indexrecord.plugin.reddit

import com.melonhu.indexrecord.data.model.RawData
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.parser.reddit.RedditParser
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.PluginItemResultDto
import com.melonhu.indexrecord.plugin.api.PluginReadVisitDto
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.api.VisitMode
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService.Companion.toPluginRecordDto
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optBool
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.parseExtraObject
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
                .map { PluginReadVisitDto(platform = "reddit", postId = it.postId, token = it.token, captureTime = it.captureTime) }
        } else emptyList()
        return LegacyRawParserService.toItemResultDto(
            rawId = item.rawId,
            result = result,
            readVisits = visits,
            recordMapper = { rec -> enrichRedditRecord(rec, mode) }
        )
    }

    private fun enrichRedditRecord(record: UniversalRecord, mode: String): PluginRecordDto {
        val extra = parseExtraObject(record.extraMetadata)
        val isComment = record.recordType == "comment"
        val isPost = record.recordType == "post"
        val postId = extra.optStr("post_id").ifBlank { if (isPost) record.platformId else "" }
        val replyCount = extra.optNonNegativeLong("comment_count", "reply_count")
        val contextLabel = listOfNotNull(
            extra.optStr("subreddit").takeIf { it.isNotBlank() }?.let { "r/$it" },
            extra.optStr("flair").takeIf { it.isNotBlank() }
        ).joinToString(" · ").ifBlank { null }

        val bodyComplete = if (isPost) {
            extra.optBool("body_complete") == true || extra.optBool("media_complete") == true
        } else null

        val std = StandardMetadataDto(
            score = extra.optLong("score"),
            useScoreMetric = true,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            shareCount = extra.optNonNegativeLong("share_count"),
            likeLabel = "得分",
            replyLabel = "回复",
            contextLabel = contextLabel
        )

        return record.toPluginRecordDto(
            rootId = postId,
            relationKind = if (isComment && record.parentId.isNotBlank()) RelationKind.REPLY_TO else RelationKind.NONE,
            mergePolicy = MergePolicy.PRESERVE_FULL_BODY,
            bodyComplete = bodyComplete,
            visitMode = if (mode == "READ" && isPost) VisitMode.DEFERRED_CORRELATE else VisitMode.IMMEDIATE,
            stdMetadata = std
        )
    }
}
