package com.melonhu.indexrecord.plugin.tieba

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr

class TiebaParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.tieba.TiebaParser,
    wrapBinaryAsBase64JsonEnvelope = true
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto =
        enrich(record, extra)

    companion object {
        internal fun enrich(record: UniversalRecord, extra: JsonObject): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val forumName = extra.optStr("forum_name")
        val floorNumber = extra.optLong("floor", "floor_number")
        val subFloorNumber = extra.optLong("sub_floor", "sub_floor_number")
        val threadId = extra.optStr("thread_id")
        val rootId = when {
            record.recordType == "lou" -> record.platformId
            threadId.isNotBlank() -> "tieba_thread_$threadId"
            else -> ""
        }
        val relationKind = when {
            record.recordType == "floor" && record.parentId.isNotBlank() -> RelationKind.FLOOR_IN_THREAD
            isComment && record.parentId.isNotBlank() -> RelationKind.REPLY_TO
            else -> RelationKind.NONE
        }
        val likeCount = extra.optNonNegativeLong("agree_count")
        val replyCount = extra.optNonNegativeLong("reply_count")
        val contextLabel = listOfNotNull(
            forumName.takeIf { it.isNotBlank() }?.let { "${it}吧" },
            floorNumber?.takeIf { it > 0L }?.let { "$it 楼" }
        ).joinToString(" · ").ifBlank { null }

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            favoriteCount = extra.optNonNegativeLong("favlists_count"),
            likeLabel = "赞同",
            replyLabel = "回复",
            ipLocation = extra.optStr("ip_address").ifBlank { null },
            contextLabel = contextLabel,
            forumName = forumName.ifBlank { null },
            forumSuffix = if (forumName.isNotBlank()) "吧" else null,
            floorNumber = floorNumber,
            subFloorNumber = subFloorNumber,
            threadTitle = extra.optStr("thread_title").ifBlank { null },
            replyToName = extra.optStr("reply_to_name").ifBlank { null },
            replyToId = extra.optStr("reply_to_id").ifBlank { null }
        )

        return record.toPluginRecordDto(
            rootId = rootId,
            relationKind = relationKind,
            mergePolicy = MergePolicy.PREFER_LONGER_BODY,
            stdMetadata = std
        )
    }
    }
}
