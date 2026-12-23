package com.melonhu.indexrecord.plugin.bluesky

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class BlueskyParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.bluesky.BlueskyParser
) {
    override fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean {
        val mode = ctx.settings["record_mode"] ?: "READ"
        return mode == "PUSH" || run {
            val p = runCatching { java.net.URI(item.url).path }.getOrNull() ?: ""
            p == "/xrpc/app.bsky.feed.getPostThread" || p == "/xrpc/app.bsky.unspecced.getPostThreadV2"
        }
    }

    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val relationKind = if (isComment && record.parentId.isNotBlank()) {
            RelationKind.REPLY_TO
        } else {
            RelationKind.NONE
        }
        val rootId = extra.optStr("root_post_id")
        val likeCount = extra.optNonNegativeLong("like_count", "likeCount")
        val replyCount = extra.optNonNegativeLong("reply_count", "replyCount")

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            repostCount = extra.optNonNegativeLong("repost_count", "repostCount"),
            quoteCount = extra.optNonNegativeLong("quote_count", "quoteCount"),
            bookmarkCount = extra.optNonNegativeLong("bookmark_count", "bookmarkCount"),
            likeLabel = "点赞",
            replyLabel = "回复"
        )

        return record.toPluginRecordDto(
            rootId = rootId,
            relationKind = relationKind,
            mergePolicy = MergePolicy.PREFER_LONGER_BODY,
            stdMetadata = std
        )
    }
}
