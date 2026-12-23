package com.melonhu.indexrecord.plugin.zhihu

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.PluginRecordPatchDto
import com.melonhu.indexrecord.plugin.api.QaAnswerRefDto
import com.melonhu.indexrecord.plugin.api.QaCollectionMetaDto
import com.melonhu.indexrecord.plugin.api.QaTopicRefDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.parseExtraObject

class ZhihuParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.zhihu.ZhihuParser
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto =
        enrich(record, extra)

    override fun buildPatches(records: List<UniversalRecord>, ctx: ParseContext): List<PluginRecordPatchDto> =
        patchesFor(records)

    companion object {
        internal fun enrich(record: UniversalRecord, extra: JsonObject): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val isQuestion = record.recordType == "question"
        val isAnswer = record.recordType == "answer"

        val relationKind = when {
            isAnswer && (record.parentId.startsWith("zhihu_question_") || extra.optStr("question_id").isNotBlank()) ->
                RelationKind.ANSWER_TO_QUESTION
            isComment && record.parentId.isNotBlank() -> RelationKind.REPLY_TO
            else -> RelationKind.NONE
        }

        val cleanSourceUrl = record.sourceUrl.substringBefore("?").trimEnd('/')
        val isAuxiliaryQuestion = isQuestion && (
            (cleanSourceUrl.contains("/questions/") && cleanSourceUrl.endsWith("/feeds")) ||
                extra.has("is_auxiliary") ||
                extra.has("is_feed_response") ||
                (record.content.isBlank() && record.authorId.isBlank() && record.authorName.isBlank() && extra.has("answer_refs"))
            )

        val mergePolicy = when {
            isAuxiliaryQuestion -> MergePolicy.NO_SNAPSHOT_AUXILIARY
            isQuestion -> MergePolicy.MERGE_EXTRA_NON_EMPTY
            else -> MergePolicy.DEFAULT
        }

        val qaMeta = if (isQuestion) buildQaMeta(extra) else null

        val std = StandardMetadataDto(
            likeCount = extra.optNonNegativeLong("voteup_count"),
            commentLikeCount = extra.optNonNegativeLong("like_count"),
            dislikeCount = extra.optNonNegativeLong("dislike_count"),
            replyCount = extra.optNonNegativeLong("comment_count"),
            commentReplyCount = extra.optNonNegativeLong("child_comment_count"),
            repostCount = extra.optNonNegativeLong("repin_count"),
            favoriteCount = extra.optNonNegativeLong("favlists_count"),
            likeLabel = if (isComment) "点赞" else "赞同",
            replyLabel = if (isComment) "回复" else "评论",
            ipLocation = extra.optStr("ip_info").ifBlank { null },
            authorHeadline = extra.optStr("author_headline").ifBlank { null },
            coverUrl = extra.optStr("title_image").ifBlank { null },
            previewText = if (isQuestion) extra.optStr("excerpt").ifBlank { null } else null,
            previewFormat = if (isQuestion && extra.optStr("excerpt").isNotBlank()) "html" else null,
            groupTitle = if (isAnswer) record.title.ifBlank { null } else null,
            groupTypeLabel = if (isAnswer) "回答" else null,
            qa = qaMeta
        )

        return record.toPluginRecordDto(
            relationKind = relationKind,
            mergePolicy = mergePolicy,
            stdMetadata = std
        )
    }

    internal fun patchesFor(records: List<UniversalRecord>): List<PluginRecordPatchDto> {
        val patches = mutableListOf<PluginRecordPatchDto>()
        for (record in records) {
            if (record.recordType != "question") continue
            val extra = parseExtraObject(record.extraMetadata)
            val qid = extra.optStr("question_id")
            if (qid.isNotBlank()) {
                patches.add(
                    PluginRecordPatchDto(
                        platform = "zhihu",
                        matchRecordType = "answer",
                        matchExtraKey = "question_id",
                        matchExtraValue = qid,
                        fillMissingParentId = record.platformId
                    )
                )
            }
            val refs = extra.getAsJsonArray("answer_refs") ?: continue
            for (el in refs) {
                val aid = el.takeIf { it.isJsonObject }?.asJsonObject?.optStr("id").orEmpty()
                if (aid.isBlank()) continue
                val targetId = if (aid.startsWith("zhihu_")) aid else "zhihu_answer_$aid"
                patches.add(
                    PluginRecordPatchDto(
                        platform = "zhihu",
                        platformId = targetId,
                        fillMissingParentId = record.platformId
                    )
                )
            }
        }
        return patches
    }

    private fun buildQaMeta(extra: JsonObject): QaCollectionMetaDto {
        val topics = extra.getAsJsonArray("topics")?.mapNotNull { el ->
            val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val id = obj.optStr("id")
            val name = obj.optStr("name")
            if (id.isBlank() || name.isBlank()) null else QaTopicRefDto(id = id, name = name)
        }.orEmpty()

        val refs = extra.getAsJsonArray("answer_refs")?.mapNotNull { el ->
            val obj = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val id = obj.optStr("id")
            if (id.isBlank()) return@mapNotNull null
            val author = obj.get("author")?.takeIf { it.isJsonObject }?.asJsonObject
            QaAnswerRefDto(
                id = id,
                targetPlatformId = if (id.startsWith("zhihu_")) id else "zhihu_answer_$id",
                excerpt = obj.optStr("excerpt"),
                createdTimeSec = obj.optNonNegativeLong("created_time") ?: 0L,
                updatedTimeSec = obj.optNonNegativeLong("updated_time") ?: 0L,
                voteupCount = obj.optNonNegativeLong("voteup_count") ?: 0L,
                commentCount = obj.optNonNegativeLong("comment_count") ?: 0L,
                authorId = author?.optStr("id").orEmpty(),
                authorName = author?.optStr("name")?.ifBlank { "知乎用户" } ?: "知乎用户",
                authorAvatar = author?.optStr("avatar_url").orEmpty(),
                excerptFormat = "html"
            )
        }.orEmpty().distinctBy { it.id }

        return QaCollectionMetaDto(
            excerpt = extra.optStr("excerpt"),
            topics = topics,
            answerRefs = refs
        )
    }
    }
}
