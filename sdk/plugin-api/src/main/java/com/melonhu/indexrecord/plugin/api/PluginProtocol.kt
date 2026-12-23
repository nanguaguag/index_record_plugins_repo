package com.melonhu.indexrecord.plugin.api

import androidx.annotation.Keep

object PluginProtocol {
    const val HOST_PACKAGE = "com.melonhu.indexrecord"
    const val PROTOCOL_VERSION = 1

    const val ACTION_PLUGIN_SERVICE = "com.melonhu.indexrecord.action.PLUGIN_SERVICE"
    const val ACTION_SYNC = "com.melonhu.indexrecord.ACTION_SYNC"
    const val CONTENT_TYPE_CANONICAL = "application/vnd.indexrecord.canonical+json;version=1"
    const val QUEUE_DIR = "index_record_queue"

    const val KEY_PROTOCOL_VERSION = "protocol_version"
    const val KEY_REQUEST_JSON = "request_json"
    const val KEY_RESPONSE_JSON = "response_json"
    const val KEY_RESPONSE_PFD = "response_pfd"
    const val KEY_PAYLOAD_PFDS = "payload_pfds"

    const val KEY_LSPOSED_ACTIVE = "lsposed_active"
    const val KEY_LSPOSED_FRAMEWORK = "lsposed_framework"
    const val KEY_LSPOSED_VERSION = "lsposed_version"
    const val KEY_ACTIVE_SCOPES = "active_scopes"

    const val MAX_INLINE_RESPONSE_BYTES = 64 * 1024
    const val MAX_SINGLE_PAYLOAD_BYTES = 16 * 1024 * 1024
}

enum class ContentFormat(val storageValue: String) {
    PLAIN_TEXT("plain_text"),
    HTML("html"),
    MARKDOWN("markdown"),
    MARKDOWN_MATH("markdown_math")
}

enum class RelationKind {
    NONE,
    REPLY_TO,
    ANSWER_TO_QUESTION,
    BELONGS_TO_SUBJECT,
    FLOOR_IN_THREAD,
    REFERENCES_CONTENT
}

@Keep
data class PluginRawItemDto(
    val rawId: Long = 0L,
    val url: String = "",
    val cleanUrl: String = "",
    val hostApp: String = "",
    val contentType: String = "",
    val timestamp: Long = 0L,
    val inlinePayloadBase64: String? = null,
    val pfdKey: String? = null
)

@Keep
data class PluginParseBatchRequestDto(
    val protocolVersion: Int = PluginProtocol.PROTOCOL_VERSION,
    val pluginId: String = "",
    val settings: Map<String, String> = emptyMap(),
    val items: List<PluginRawItemDto> = emptyList()
)

enum class MergePolicy {
    DEFAULT,
    PREFER_LONGER_BODY,
    PRESERVE_FULL_BODY,
    MERGE_EXTRA_NON_EMPTY,
    NO_SNAPSHOT_AUXILIARY
}

enum class VisitMode {
    IMMEDIATE,
    DEFERRED_CORRELATE
}

@Keep
data class InfoRowDto(
    val label: String = "",
    val value: String = ""
)

@Keep
data class SubjectCollectionMetaDto(
    val title: String = "",
    val originalTitle: String = "",
    val subtypeLabel: String = "",
    val year: String = "",
    val subtitle: String = "",
    val coverUrl: String = "",
    val accentColor: String = "",
    val intro: String = "",
    val ratingLabel: String = "",
    val ratingBadge: String = "",
    val ratingValue: Double = 0.0,
    val ratingStars: Double = 0.0,
    val ratingCount: Long = 0L,
    val honors: List<String> = emptyList(),
    val genres: List<String> = emptyList(),
    val infoRows: List<InfoRowDto> = emptyList()
)

@Keep
data class QaTopicRefDto(
    val id: String = "",
    val name: String = ""
)

@Keep
data class QaAnswerRefDto(
    val id: String = "",
    val targetPlatformId: String = "",
    val excerpt: String = "",
    val createdTimeSec: Long = 0L,
    val updatedTimeSec: Long = 0L,
    val voteupCount: Long = 0L,
    val commentCount: Long = 0L,
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val excerptFormat: String = "html"
)

@Keep
data class QaCollectionMetaDto(
    val excerpt: String = "",
    val topics: List<QaTopicRefDto> = emptyList(),
    val answerRefs: List<QaAnswerRefDto> = emptyList()
)

@Keep
data class ReferenceTargetDto(
    val recordType: String = "",
    val platformId: String = "",
    val title: String = "",
    val subtitle: String = ""
)

@Keep
data class StandardMetadataDto(
    val likeCount: Long? = null,
    val commentLikeCount: Long? = null,
    val dislikeCount: Long? = null,
    val replyCount: Long? = null,
    val commentReplyCount: Long? = null,
    val repostCount: Long? = null,
    val quoteCount: Long? = null,
    val shareCount: Long? = null,
    val bookmarkCount: Long? = null,
    val favoriteCount: Long? = null,
    val viewCount: Long? = null,
    val danmakuCount: Long? = null,
    val coinCount: Long? = null,
    val batteryCount: Long? = null,
    val score: Long? = null,
    val useScoreMetric: Boolean? = null,
    val commentsHasNextPage: Boolean? = null,
    val ipLocation: String? = null,
    val coverUrl: String? = null,
    val images: List<String>? = null,
    val durationSec: Long? = null,
    val likeLabel: String? = null,
    val replyLabel: String? = null,
    val extraBadges: List<String>? = null,
    val authorHeadline: String? = null,
    val starRating: Double? = null,
    val contextLabel: String? = null,
    val previewText: String? = null,
    val previewFormat: String? = null,
    val forumName: String? = null,
    val forumSuffix: String? = null,
    val floorNumber: Long? = null,
    val subFloorNumber: Long? = null,
    val threadTitle: String? = null,
    val replyToName: String? = null,
    val replyToId: String? = null,
    val groupTitle: String? = null,
    val groupTypeLabel: String? = null,
    val subject: SubjectCollectionMetaDto? = null,
    val qa: QaCollectionMetaDto? = null,
    val refTarget: ReferenceTargetDto? = null
)

@Keep
data class PluginRecordDto(
    val platform: String = "",
    val recordType: String = "",
    val sourceApp: String? = null,
    val platformId: String = "",
    val canonicalId: String? = null,
    val title: String = "",
    val content: String = "",
    val contentFormat: String = ContentFormat.PLAIN_TEXT.storageValue,
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val sourceUrl: String = "",
    val parentId: String = "",
    val rootId: String = "",
    val relationKind: String = RelationKind.NONE.name,
    val publishTime: Long = 0L,
    val captureTime: Long = 0L,
    val readVisitKey: String? = null,
    val upsertOnly: Boolean = false,
    val mergePolicy: String = MergePolicy.DEFAULT.name,
    val bodyComplete: Boolean? = null,
    val visitMode: String = VisitMode.IMMEDIATE.name,
    val extraMetadataJson: String? = null,
    val stdMetadata: StandardMetadataDto? = null
)

@Keep
data class PluginRecordPatchDto(
    val platform: String = "",
    val platformId: String = "",
    val matchParentId: String = "",
    val matchRecordType: String = "",
    val matchExtraKey: String = "",
    val matchExtraValue: String = "",
    val fillMissingTitle: String? = null,
    val setTitle: String? = null,
    val fillMissingParentId: String? = null,
    val setParentId: String? = null,
    val mergeExtraJson: String? = null
)

@Keep
data class PluginReadVisitDto(
    val platform: String = "",
    val postId: String = "",
    val token: String? = null,
    val captureTime: Long = 0L
)

@Keep
data class PluginDiagnosticDto(
    val stage: String = "",
    val message: String = ""
)

@Keep
data class PluginItemResultDto(
    val rawId: Long = 0L,
    val status: String = "SUCCESS",
    val reason: String? = null,
    val diagnostics: List<PluginDiagnosticDto> = emptyList(),
    val records: List<PluginRecordDto> = emptyList(),
    val patches: List<PluginRecordPatchDto> = emptyList(),
    val readVisits: List<PluginReadVisitDto> = emptyList()
) {
    companion object {
        fun success(
            rawId: Long,
            records: List<PluginRecordDto>,
            patches: List<PluginRecordPatchDto> = emptyList(),
            readVisits: List<PluginReadVisitDto> = emptyList()
        ) = PluginItemResultDto(rawId = rawId, status = "SUCCESS", records = records, patches = patches, readVisits = readVisits)

        fun ignored(rawId: Long, reason: String) =
            PluginItemResultDto(rawId = rawId, status = "IGNORED", reason = reason)

        fun failure(rawId: Long, stage: String, message: String) =
            PluginItemResultDto(rawId = rawId, status = "FAILURE", diagnostics = listOf(PluginDiagnosticDto(stage, message)))

        fun partial(
            rawId: Long,
            records: List<PluginRecordDto>,
            diagnostics: List<PluginDiagnosticDto>,
            readVisits: List<PluginReadVisitDto> = emptyList()
        ) = PluginItemResultDto(rawId = rawId, status = "PARTIAL", records = records, diagnostics = diagnostics, readVisits = readVisits)
    }
}

@Keep
data class PluginParseBatchResponseDto(
    val protocolVersion: Int = PluginProtocol.PROTOCOL_VERSION,
    val results: List<PluginItemResultDto> = emptyList()
)
