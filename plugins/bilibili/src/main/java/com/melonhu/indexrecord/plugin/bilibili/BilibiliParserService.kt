package com.melonhu.indexrecord.plugin.bilibili

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.formatDurationLabel
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStrList

class BilibiliParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.bilibili.BilibiliParser
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val topicType = extra.optNonNegativeLong("topic_type")
        val topicOid = extra.optNonNegativeLong("topic_id")
        val rootId = when {
            topicType != null && topicType > 0L && topicOid != null && topicOid > 0L ->
                if (topicType == 1L) "bilibili_video_$topicOid" else "bilibili_opus_${topicType}_$topicOid"
            !isComment -> record.platformId
            else -> ""
        }
        val likeCount = extra.optNonNegativeLong("like")
        val replyCount = extra.optNonNegativeLong("reply")
        val durationSec = extra.optNonNegativeLong("duration")

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            viewCount = extra.optNonNegativeLong("view"),
            favoriteCount = extra.optNonNegativeLong("favorite"),
            shareCount = extra.optNonNegativeLong("share"),
            danmakuCount = extra.optNonNegativeLong("danmaku"),
            coinCount = extra.optNonNegativeLong("coin"),
            durationSec = durationSec,
            coverUrl = extra.optStr("cover").ifBlank { null },
            images = extra.optStrList("images").takeIf { it.isNotEmpty() },
            contextLabel = formatDurationLabel(durationSec).ifBlank { null },
            likeLabel = "点赞",
            replyLabel = if (isComment) "回复" else "评论"
        )

        return record.toPluginRecordDto(
            rootId = rootId,
            relationKind = if (isComment && record.parentId.isNotBlank()) RelationKind.REPLY_TO else RelationKind.NONE,
            stdMetadata = std
        )
    }
}
