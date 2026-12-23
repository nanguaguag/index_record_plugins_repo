package com.melonhu.indexrecord.plugin.netease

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

class NeteaseParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.netease.NeteaseParser
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val threadId = extra.optStr("thread_id")
        val rootId = when {
            threadId.startsWith("R_SO_4_") -> "netease_song_${threadId.removePrefix("R_SO_4_")}"
            threadId.startsWith("A_PL_0_") -> "netease_playlist_${threadId.removePrefix("A_PL_0_")}"
            threadId.startsWith("R_AL_3_") -> "netease_album_${threadId.removePrefix("R_AL_3_")}"
            threadId.startsWith("A_DJ_1_") -> "netease_program_${threadId.removePrefix("A_DJ_1_")}"
            !isComment -> record.platformId
            else -> ""
        }
        val likeCount = extra.optNonNegativeLong("like")
        val replyCount = extra.optNonNegativeLong("reply")
        val durationSec = extra.optNonNegativeLong("duration")
        val contextLabel = listOfNotNull(
            extra.optStr("album_name").takeIf { it.isNotBlank() },
            extra.optStr("radio_name").takeIf { it.isNotBlank() },
            formatDurationLabel(durationSec).takeIf { it.isNotBlank() }
        ).joinToString(" · ").ifBlank { null }

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            viewCount = extra.optNonNegativeLong("view"),
            favoriteCount = extra.optNonNegativeLong("favorite"),
            shareCount = extra.optNonNegativeLong("share"),
            durationSec = durationSec,
            coverUrl = extra.optStr("cover").ifBlank { null },
            images = extra.optStrList("images").takeIf { it.isNotEmpty() },
            ipLocation = extra.optStr("ip_location").ifBlank { null },
            contextLabel = contextLabel,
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
