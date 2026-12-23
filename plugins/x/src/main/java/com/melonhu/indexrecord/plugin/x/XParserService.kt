package com.melonhu.indexrecord.plugin.x

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.PluginRecordPatchDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStrList
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class XParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.x.XParser
) {
    override fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean {
        val mode = ctx.settings["record_mode"] ?: "READ"
        return mode == "PUSH" || item.url.contains("ConversationTimeline")
    }

    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto =
        enrich(record, extra)

    override fun buildPatches(records: List<UniversalRecord>, ctx: ParseContext): List<PluginRecordPatchDto> =
        patchesFor(records)

    companion object {
        internal fun enrich(record: UniversalRecord, extra: JsonObject): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val rawStatusId = when {
            record.platformId.startsWith("twitter_tweet_") -> record.platformId.removePrefix("twitter_tweet_")
            record.platformId.startsWith("twitter_comment_") -> record.platformId.removePrefix("twitter_comment_")
            else -> ""
        }
        val canonicalId = rawStatusId.takeIf { it.isNotBlank() }?.let { "twitter_status_$it" }
        val conversationId = extra.optStr("conversation_id")
        val rootId = conversationId.takeIf { it.isNotBlank() }?.let { "twitter_tweet_$it" }.orEmpty()
        val likeCount = extra.optNonNegativeLong("like_count", "likeCount")
        val replyCount = extra.optNonNegativeLong("reply_count", "comment_count", "commentCount")

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            repostCount = extra.optNonNegativeLong("retweet_count", "repost_count", "repostCount"),
            bookmarkCount = extra.optNonNegativeLong("bookmark_count", "bookmarkCount"),
            viewCount = extra.optNonNegativeLong("views_count", "viewCount"),
            likeLabel = "点赞",
            replyLabel = "回复",
            authorHeadline = extra.optStr("author_headline").ifBlank { null },
            coverUrl = extra.optStr("title_image").ifBlank { null },
            images = extra.optStrList("media_urls").takeIf { it.isNotEmpty() }
        )

        return record.toPluginRecordDto(
            canonicalId = canonicalId,
            rootId = rootId,
            relationKind = if (isComment && record.parentId.isNotBlank()) RelationKind.REPLY_TO else RelationKind.NONE,
            mergePolicy = MergePolicy.MERGE_EXTRA_NON_EMPTY,
            stdMetadata = std
        )
    }

    internal fun patchesFor(records: List<UniversalRecord>): List<PluginRecordPatchDto> {
        val patches = mutableListOf<PluginRecordPatchDto>()
        for (record in records) {
            if (record.recordType != "tweet" || !record.platformId.startsWith("twitter_tweet_")) continue
            val statusId = record.platformId.removePrefix("twitter_tweet_")
            if (statusId.isBlank()) continue
            patches.add(
                PluginRecordPatchDto(
                    platform = "twitter",
                    matchParentId = "twitter_comment_$statusId",
                    matchRecordType = "comment",
                    setParentId = record.platformId
                )
            )
        }
        return patches
    }
    }
}
