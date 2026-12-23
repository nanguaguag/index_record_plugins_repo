package com.melonhu.indexrecord.plugin.coolapk

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optDouble
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr

class CoolapkParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.coolapk.CoolapkParser
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto =
        enrich(record, extra)

    companion object {
        internal fun enrich(record: UniversalRecord, extra: JsonObject): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val canonicalId = if (
            record.platformId.startsWith("coolapk_feed_") ||
            record.platformId.startsWith("coolapk_rating_") ||
            record.platformId.startsWith("coolapk_article_") ||
            record.platformId.startsWith("coolapk_question_") ||
            record.platformId.startsWith("coolapk_answer_")
        ) {
            "coolapk_feed_${record.platformId.substringAfterLast('_')}"
        } else null

        val relationKind = when {
            record.recordType == "answer" && record.parentId.startsWith("coolapk_question_") ->
                RelationKind.ANSWER_TO_QUESTION
            isComment && record.parentId.isNotBlank() -> RelationKind.REPLY_TO
            else -> RelationKind.NONE
        }

        val deviceTitle = extra.optStr("device_title")
        val ttitle = extra.optStr("ttitle")
        val authorHeadline = listOfNotNull(
            deviceTitle.takeIf { it.isNotBlank() }?.let { "来自 $it" },
            ttitle.takeIf { it.isNotBlank() }?.let { "#$it#" }
        ).joinToString(" · ").ifBlank { null }
        val contextLabel = listOfNotNull(
            ttitle.takeIf { it.isNotBlank() }?.let { "#$it#" },
            deviceTitle.takeIf { it.isNotBlank() }
        ).joinToString(" · ").ifBlank { null }

        val likeCount = extra.optNonNegativeLong("likenum", "like_count")
        val replyCount = extra.optNonNegativeLong("replynum", "comment_count")

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            favoriteCount = extra.optNonNegativeLong("favnum", "favlists_count"),
            shareCount = extra.optNonNegativeLong("share_num", "share_count"),
            likeLabel = "点赞",
            replyLabel = "回复",
            authorHeadline = authorHeadline,
            contextLabel = contextLabel,
            coverUrl = extra.optStr("message_cover").ifBlank { null },
            starRating = extra.optDouble("rating_score")?.let { it / 2.0 }?.takeIf { it > 0.0 && it <= 5.0 }
        )

        return record.toPluginRecordDto(
            canonicalId = canonicalId,
            relationKind = relationKind,
            stdMetadata = std
        )
        }
    }
}
