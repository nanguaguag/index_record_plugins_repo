package com.melonhu.indexrecord.plugin.hupu

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr

class HupuParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.hupu.HupuParser
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val likeCount = extra.optNonNegativeLong("lights", "light_count")
        val replyCount = extra.optNonNegativeLong("replies", "reply_count")
        val rootId = extra.optStr("tid").takeIf { it.isNotBlank() }?.let { "hupu_post_$it" }.orEmpty()

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            likeLabel = "点赞",
            replyLabel = "回复",
            ipLocation = extra.optStr("location").ifBlank { null },
            contextLabel = extra.optStr("forum_name").ifBlank { null },
            floorNumber = extra.optLong("floor")
        )

        return record.toPluginRecordDto(
            rootId = rootId,
            relationKind = if (isComment && record.parentId.isNotBlank()) RelationKind.REPLY_TO else RelationKind.NONE,
            stdMetadata = std
        )
    }
}
