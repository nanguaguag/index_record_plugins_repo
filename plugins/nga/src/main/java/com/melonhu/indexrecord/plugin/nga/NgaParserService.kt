package com.melonhu.indexrecord.plugin.nga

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

class NgaParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.nga.NgaParser
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val likeCount = extra.optNonNegativeLong("vote_good")
        val replyCount = extra.optNonNegativeLong("replies")
        val forumName = extra.optStr("forum_name")
        val rootId = extra.optStr("post_id").ifBlank {
            extra.optStr("tid").takeIf { it.isNotBlank() }?.let { "nga_post_$it" }.orEmpty()
        }

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            dislikeCount = extra.optNonNegativeLong("vote_bad"),
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            likeLabel = "点赞",
            replyLabel = "回复",
            contextLabel = forumName.ifBlank { null },
            forumName = forumName.ifBlank { null },
            floorNumber = extra.optLong("lou")
        )

        return record.toPluginRecordDto(
            rootId = rootId,
            relationKind = if (isComment && record.parentId.isNotBlank()) RelationKind.REPLY_TO else RelationKind.NONE,
            stdMetadata = std
        )
    }
}
