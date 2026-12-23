package com.melonhu.indexrecord.plugin.xiaoheihe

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

class XiaoheiheParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.xiaoheihe.XiaoheiheParser
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val likeCount = extra.optNonNegativeLong("link_award_num", "like_count", "up")
        val replyCount = extra.optNonNegativeLong("comment_num", "reply_count", "child_num")
        val rootId = extra.optStr("link_id").takeIf { it.isNotBlank() }?.let { "xiaoheihe_post_$it" }.orEmpty()

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            favoriteCount = extra.optNonNegativeLong("favour_count", "favlists_count"),
            batteryCount = extra.optNonNegativeLong("battery_count"),
            likeLabel = "点赞",
            replyLabel = "回复",
            ipLocation = extra.optStr("ip_location").ifBlank { null },
            floorNumber = extra.optLong("floor")
        )

        return record.toPluginRecordDto(
            rootId = rootId,
            relationKind = if (isComment && record.parentId.isNotBlank()) RelationKind.REPLY_TO else RelationKind.NONE,
            mergePolicy = MergePolicy.MERGE_EXTRA_NON_EMPTY,
            stdMetadata = std
        )
    }
}
