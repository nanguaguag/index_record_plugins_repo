package com.melonhu.indexrecord.plugin.douban

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.InfoRowDto
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.PluginRecordPatchDto
import com.melonhu.indexrecord.plugin.api.ReferenceTargetDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.api.SubjectCollectionMetaDto
import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optDouble
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optNonNegativeLong
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStr
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.optStrList
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers.parseExtraObject

class DoubanParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.douban.DoubanParser
) {
    override fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto =
        enrich(record, extra)

    override fun buildPatches(records: List<UniversalRecord>, ctx: ParseContext): List<PluginRecordPatchDto> =
        patchesFor(records)

    companion object {
        internal fun enrich(record: UniversalRecord, extra: JsonObject): PluginRecordDto {
        val isComment = record.recordType == "comment"
        val isSubject = record.recordType == "subject"
        val subjectType = extra.optStr("subject_type").ifBlank { "movie" }
        val subjectTitle = extra.optStr("subject_title")
        val likeCount = extra.optNonNegativeLong("like_count", "voteup_count", "vote_count", "useful_count")
        val replyCount = extra.optNonNegativeLong("comment_count")

        val relationKind = when {
            isComment && record.parentId.isNotBlank() -> RelationKind.REPLY_TO
            !isComment && record.parentId.startsWith("douban_") -> RelationKind.BELONGS_TO_SUBJECT
            else -> RelationKind.NONE
        }

        val mergePolicy = when {
            isSubject -> MergePolicy.MERGE_EXTRA_NON_EMPTY
            record.recordType in setOf("topic", "feed") && record.platformId.startsWith("douban_group_topic_") ->
                MergePolicy.MERGE_EXTRA_NON_EMPTY
            else -> MergePolicy.DEFAULT
        }

        val starRating = extra.optDouble("star_count")?.takeIf { it > 0.0 && it <= 5.0 }
            ?: if (!isSubject) extra.optDouble("rating_value")?.takeIf { it > 0.0 && it <= 5.0 } else null

        val subjectMeta = if (isSubject) buildSubjectMeta(record, extra, subjectType) else null
        val refTarget = if (relationKind == RelationKind.BELONGS_TO_SUBJECT && subjectTitle.isNotBlank()) {
            ReferenceTargetDto(
                recordType = "subject",
                platformId = record.parentId,
                title = subjectTitle,
                subtitle = extra.optStr("card_subtitle")
            )
        } else null

        val std = StandardMetadataDto(
            likeCount = if (isComment) null else likeCount,
            commentLikeCount = if (isComment) likeCount else null,
            replyCount = if (isComment) null else replyCount,
            commentReplyCount = if (isComment) replyCount else null,
            repostCount = extra.optNonNegativeLong("reshares_count", "retweet_count"),
            favoriteCount = extra.optNonNegativeLong("favlists_count"),
            likeLabel = if (record.recordType == "review") "有用" else "点赞",
            replyLabel = if (isComment) "回复" else "评论",
            ipLocation = extra.optStr("ip_info").ifBlank { null },
            coverUrl = extra.optStr("cover_url", "title_image").ifBlank { null },
            starRating = starRating,
            contextLabel = extra.optStr("group_name").ifBlank { null },
            previewText = if (isSubject) extra.optStr("intro", "card_subtitle").ifBlank { null } else null,
            groupTitle = if (record.recordType == "interest") {
                val subjectId = extra.optStr("subject_id")
                val fromTitle = record.title.substringAfter("：", "").trim()
                    .takeIf { it.isNotBlank() && it != subjectId && !it.all(Char::isDigit) }
                subjectTitle.ifBlank { fromTitle.orEmpty() }.ifBlank { null }
            } else null,
            groupTypeLabel = if (record.recordType == "interest") interestLabel(subjectType) else null,
            subject = subjectMeta,
            refTarget = refTarget
        )

        return record.toPluginRecordDto(
            relationKind = relationKind,
            mergePolicy = mergePolicy,
            stdMetadata = std
        )
    }

    internal fun patchesFor(records: List<UniversalRecord>): List<PluginRecordPatchDto> {
        val patches = mutableListOf<PluginRecordPatchDto>()
        val seenTargets = HashSet<String>()
        for (record in records) {
            val extra = parseExtraObject(record.extraMetadata)
            val id = extra.optStr("subject_id")
            val title = extra.optStr("subject_title").ifBlank { if (record.recordType == "subject") record.title else "" }
            val type = extra.optStr("subject_type").ifBlank { "movie" }
            if (id.isBlank() || title.isBlank()) continue
            val parentId = "douban_${type}_${id}"
            if (!seenTargets.add(parentId)) continue
            val label = interestLabel(type)
            val expectedTitle = "$label：$title"
            val extraPatch = JsonObject().apply {
                addProperty("subject_title", title)
                add(
                    "_std",
                    JsonObject().apply {
                        addProperty("group_title", title)
                        add(
                            "ref_target",
                            JsonObject().apply {
                                addProperty("recordType", "subject")
                                addProperty("platformId", parentId)
                                addProperty("title", title)
                                addProperty("subtitle", label)
                            }
                        )
                    }
                )
            }
            patches.add(
                PluginRecordPatchDto(
                    platform = "douban",
                    matchParentId = parentId,
                    matchRecordType = "interest",
                    setTitle = expectedTitle,
                    mergeExtraJson = extraPatch.toString()
                )
            )
        }
        return patches
    }

    private fun buildSubjectMeta(
        record: UniversalRecord,
        extra: JsonObject,
        subtype: String
    ): SubjectCollectionMetaDto {
        val rows = buildList {
            fun addJoined(label: String, list: List<String>, limit: Int = Int.MAX_VALUE) {
                if (list.isNotEmpty()) add(InfoRowDto(label, list.take(limit).joinToString(" / ")))
            }
            fun addText(label: String, value: String) {
                if (value.isNotBlank()) add(InfoRowDto(label, value))
            }
            addJoined("导演", extra.optStrList("directors"))
            addJoined("主演", extra.optStrList("actors"), limit = 8)
            addJoined("编剧", extra.optStrList("writers"), limit = 4)
            addJoined("制片地区", extra.optStrList("countries"))
            addJoined("语言", extra.optStrList("languages"))
            addJoined("上映/首播", extra.optStrList("pubdate"))
            addJoined("片长", extra.optStrList("durations"))
            val episodes = extra.optNonNegativeLong("episodes_count") ?: 0L
            if (episodes > 0L) add(InfoRowDto("集数", "${episodes}集"))
            addJoined("作者", extra.optStrList("author"))
            addJoined("译者", extra.optStrList("translator"))
            addJoined("出版社", extra.optStrList("press"))
            val pages = extra.optStrList("pages")
            if (pages.isNotEmpty()) add(InfoRowDto("页数", pages.joinToString(" / ") + "页"))
            addJoined("定价", extra.optStrList("price"))
            addText("装帧", extra.optStr("binding"))
            addText("ISBN", extra.optStr("isbn13"))
            addJoined("开发商", extra.optStrList("developers"))
            addJoined("发行商", extra.optStrList("publishers"))
            addJoined("平台", extra.optStrList("platforms"))
            addText("发售日期", extra.optStr("release_date"))
            addJoined("表演者", extra.optStrList("singer"))
            addJoined("唱片数", extra.optStrList("discs"))
        }
        return SubjectCollectionMetaDto(
            title = extra.optStr("subject_title").ifBlank { record.title },
            originalTitle = extra.optStr("original_title"),
            subtypeLabel = subtypeLabel(subtype),
            year = extra.optStr("year"),
            subtitle = extra.optStr("card_subtitle"),
            coverUrl = extra.optStr("cover_url", "title_image"),
            accentColor = extra.optStr("header_bg_color"),
            intro = extra.optStr("intro").ifBlank { record.content },
            ratingLabel = "豆瓣评分",
            ratingBadge = "TM",
            ratingValue = extra.optDouble("rating_value") ?: 0.0,
            ratingStars = extra.optDouble("rating_stars") ?: 0.0,
            ratingCount = extra.optNonNegativeLong("rating_count") ?: 0L,
            honors = extra.optStrList("honor_infos"),
            genres = extra.optStrList("genres"),
            infoRows = rows
        )
    }

    private fun subtypeLabel(subtype: String): String = when (subtype) {
        "movie" -> "电影"
        "book" -> "图书"
        "music" -> "音乐"
        "game" -> "游戏"
        "tv" -> "电视剧"
        "drama" -> "舞台剧"
        else -> "条目"
    }

    private fun interestLabel(type: String): String = when (type) {
        "movie" -> "电影短评"
        "book" -> "图书短评"
        "music" -> "音乐短评"
        "game" -> "游戏短评"
        "tv" -> "剧集短评"
        "drama" -> "舞台剧短评"
        else -> "豆瓣短评"
    }
    }
}
