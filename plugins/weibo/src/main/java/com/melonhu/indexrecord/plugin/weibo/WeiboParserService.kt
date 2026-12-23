package com.melonhu.indexrecord.plugin.weibo

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optBool
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStrList
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class WeiboParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.weibo.WeiboParser
) {
    override fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean {
        val mode = ctx.settings["record_mode"] ?: "READ"
        return mode == "PUSH" || run {
            val p = runCatching { java.net.URI(item.url).path }.getOrNull() ?: ""
            p in setOf(
                "/2/statuses/container_detail",
                "/2/statuses/container_detail_comment",
                "/2/comments/build_comments",
                "/2/statuses/show",
                "/statuses/show"
            )
        }
    }

    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val relationKind = when {
            record.parentId.isBlank() -> RelationKind.NONE
            isComment -> RelationKind.REPLY_TO
            else -> RelationKind.REFERENCES_CONTENT
        }
        val rootId = extra.optStr("status_id").takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("weibo_")) it else "weibo_status_$it"
        }.orEmpty()
        val likeCount = extra.optNonNegativeLong("like_count", "likeCount")
        val replyCount = extra.optNonNegativeLong("comment_count", "commentCount")

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            repostCount = extra.optNonNegativeLong("retweet_count", "repost_count", "repostCount"),
            viewCount = extra.optNonNegativeLong("views_count", "viewCount"),
            likeLabel = "点赞",
            replyLabel = if (isComment) "回复" else "评论",
            ipLocation = extra.optStr("region_name", "ip_location").ifBlank { null },
            authorHeadline = extra.optStr("author_headline").ifBlank { null },
            images = extra.optStrList("images").takeIf { it.isNotEmpty() }
        )

        return record.toPluginRecordDto(
            rootId = rootId,
            relationKind = relationKind,
            mergePolicy = MergePolicy.PRESERVE_FULL_BODY,
            bodyComplete = if (!isComment) extra.optBool("full_text") else null,
            stdMetadata = std
        )
    }
}
