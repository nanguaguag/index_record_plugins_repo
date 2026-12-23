package com.melonhu.indexrecord.plugin.threads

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

class ThreadsParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.threads.ThreadsParser
) {
    override fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean {
        val mode = ctx.settings["record_mode"] ?: "READ"
        return mode == "PUSH" || run {
            val p = runCatching { java.net.URI(item.url).path }.getOrNull() ?: ""
            Regex("^/api/v1/text_feed/[0-9]+/replies_streaming/?$").matches(p) ||
                p.trimEnd('/') == "/api/v1/feed/text_post_app_replies"
        }
    }

    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val relationKind = if (isComment && record.parentId.isNotBlank()) {
            RelationKind.REPLY_TO
        } else {
            RelationKind.NONE
        }
        val rawRoot = extra.optStr("root_post_id")
        val rootId = rawRoot.takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("threads_")) it else "threads_post_${it.substringBefore("_")}"
        }.orEmpty()
        val likeCount = extra.optNonNegativeLong("like_count", "likeCount")
        val replyCount = extra.optNonNegativeLong("reply_count", "comment_count", "commentCount")

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            repostCount = extra.optNonNegativeLong("repost_count", "repostCount"),
            quoteCount = extra.optNonNegativeLong("quote_count"),
            shareCount = extra.optNonNegativeLong("reshare_count"),
            viewCount = extra.optNonNegativeLong("view_count", "views_count", "viewCount"),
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
