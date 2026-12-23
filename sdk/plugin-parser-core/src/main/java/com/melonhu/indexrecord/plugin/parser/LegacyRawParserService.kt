package com.melonhu.indexrecord.plugin.parser

import com.google.gson.JsonObject
import com.melonhu.indexrecord.data.model.RawData
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.parser.ParseResult
import com.melonhu.indexrecord.parser.RawDataParser
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.PluginDiagnosticDto
import com.melonhu.indexrecord.plugin.api.PluginItemResultDto
import com.melonhu.indexrecord.plugin.api.PluginReadVisitDto
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import com.melonhu.indexrecord.plugin.api.PluginRecordPatchDto
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.api.StandardMetadataDto
import com.melonhu.indexrecord.plugin.api.VisitMode
import java.util.Base64

/**
 * Convenience base class wrapping a migrated RawDataParser into PluginParserService.
 * Subclasses override [enrichRecord] and [buildPatches] to emit declarative `_std` metadata,
 * graph relations, merge policies, and back-fill patches.
 */
abstract class LegacyRawParserService(
    private val parser: RawDataParser,
    private val wrapBinaryAsBase64JsonEnvelope: Boolean = false
) : PluginParserService() {

    open fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean = true

    open fun enrichRecord(record: UniversalRecord, extra: JsonObject, ctx: ParseContext): PluginRecordDto =
        record.toPluginRecordDto()

    open fun buildPatches(records: List<UniversalRecord>, ctx: ParseContext): List<PluginRecordPatchDto> =
        emptyList()

    override fun parseItem(item: RawCaptureItem, ctx: ParseContext): PluginItemResultDto {
        if (!shouldProcess(item, ctx)) {
            return PluginItemResultDto.ignored(item.rawId, "Disabled by plugin settings")
        }
        val text = if (wrapBinaryAsBase64JsonEnvelope) {
            val rawUtf8 = item.payloadUtf8()
            if (rawUtf8.trimStart().startsWith("{")) rawUtf8
            else "{\"encoding\":\"base64\",\"body\":\"${Base64.getEncoder().encodeToString(item.payloadBytes)}\"}"
        } else {
            item.payloadUtf8()
        }
        val raw = RawData(
            id = item.rawId,
            url = item.url,
            json = text,
            hostApp = item.hostApp,
            timestamp = item.timestamp
        )
        if (!parser.canHandle(item.cleanUrl, raw)) {
            return PluginItemResultDto.ignored(item.rawId, "URL not handled by parser")
        }
        return toItemResultDto(
            rawId = item.rawId,
            result = parser.parseResult(raw, item.cleanUrl),
            recordMapper = { rec -> enrichRecord(rec, PluginMetadataHelpers.parseExtraObject(rec.extraMetadata), ctx) },
            patchBuilder = { recs -> buildPatches(recs, ctx) }
        )
    }

    companion object {
        fun UniversalRecord.toPluginRecordDto(
            upsertOnly: Boolean = false,
            readVisitKey: String? = null,
            canonicalId: String? = null,
            rootId: String = "",
            relationKind: RelationKind = RelationKind.NONE,
            mergePolicy: MergePolicy = MergePolicy.DEFAULT,
            bodyComplete: Boolean? = null,
            visitMode: VisitMode = VisitMode.IMMEDIATE,
            stdMetadata: StandardMetadataDto? = null
        ): PluginRecordDto = PluginRecordDto(
            platform = platform,
            recordType = recordType,
            sourceApp = sourceApp,
            platformId = platformId,
            canonicalId = canonicalId,
            title = title,
            content = content,
            contentFormat = contentFormat,
            authorId = authorId,
            authorName = authorName,
            authorAvatar = authorAvatar,
            sourceUrl = sourceUrl,
            parentId = parentId,
            rootId = rootId,
            relationKind = relationKind.name,
            publishTime = publishTime,
            captureTime = captureTime,
            readVisitKey = readVisitKey,
            upsertOnly = upsertOnly,
            mergePolicy = mergePolicy.name,
            bodyComplete = bodyComplete,
            visitMode = visitMode.name,
            extraMetadataJson = extraMetadata,
            stdMetadata = stdMetadata
        )

        fun toItemResultDto(
            rawId: Long,
            result: ParseResult,
            readVisits: List<PluginReadVisitDto> = emptyList(),
            recordMapper: (UniversalRecord) -> PluginRecordDto = { it.toPluginRecordDto() },
            patchBuilder: (List<UniversalRecord>) -> List<PluginRecordPatchDto> = { emptyList() }
        ): PluginItemResultDto = when (result) {
            is ParseResult.Success -> PluginItemResultDto.success(
                rawId = rawId,
                records = result.records.map(recordMapper),
                patches = patchBuilder(result.records),
                readVisits = readVisits
            )
            is ParseResult.Ignored -> PluginItemResultDto.ignored(rawId, result.reason)
            is ParseResult.Failure -> PluginItemResultDto(
                rawId = rawId,
                status = "FAILURE",
                diagnostics = result.diagnostics.map { PluginDiagnosticDto(it.stage, it.message) }
            )
            is ParseResult.Partial -> PluginItemResultDto(
                rawId = rawId,
                status = "PARTIAL",
                records = result.records.map(recordMapper),
                patches = patchBuilder(result.records),
                diagnostics = result.diagnostics.map { PluginDiagnosticDto(it.stage, it.message) },
                readVisits = readVisits
            )
        }
    }
}
