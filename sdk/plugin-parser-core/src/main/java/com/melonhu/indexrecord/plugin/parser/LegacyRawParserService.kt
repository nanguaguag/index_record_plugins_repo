package com.melonhu.indexrecord.plugin.parser

import com.melonhu.indexrecord.data.model.RawData
import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.parser.ParseResult
import com.melonhu.indexrecord.parser.RawDataParser
import com.melonhu.indexrecord.plugin.api.PluginDiagnosticDto
import com.melonhu.indexrecord.plugin.api.PluginItemResultDto
import com.melonhu.indexrecord.plugin.api.PluginReadVisitDto
import com.melonhu.indexrecord.plugin.api.PluginRecordDto
import java.util.Base64

/**
 * Convenience base class wrapping a migrated RawDataParser into PluginParserService.
 */
abstract class LegacyRawParserService(
    private val parser: RawDataParser,
    private val wrapBinaryAsBase64JsonEnvelope: Boolean = false
) : PluginParserService() {

    open fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean = true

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
        return toItemResultDto(item.rawId, parser.parseResult(raw, item.cleanUrl))
    }

    companion object {
        fun UniversalRecord.toPluginRecordDto(
            upsertOnly: Boolean = false,
            readVisitKey: String? = null
        ): PluginRecordDto = PluginRecordDto(
            platform = platform,
            recordType = recordType,
            sourceApp = sourceApp,
            platformId = platformId,
            title = title,
            content = content,
            contentFormat = contentFormat,
            authorId = authorId,
            authorName = authorName,
            authorAvatar = authorAvatar,
            sourceUrl = sourceUrl,
            parentId = parentId,
            publishTime = publishTime,
            captureTime = captureTime,
            readVisitKey = readVisitKey,
            upsertOnly = upsertOnly,
            extraMetadataJson = extraMetadata
        )

        fun toItemResultDto(
            rawId: Long,
            result: ParseResult,
            readVisits: List<PluginReadVisitDto> = emptyList()
        ): PluginItemResultDto = when (result) {
            is ParseResult.Success -> PluginItemResultDto.success(
                rawId = rawId,
                records = result.records.map { it.toPluginRecordDto() },
                readVisits = readVisits
            )
            is ParseResult.Ignored -> PluginItemResultDto.ignored(rawId, result.reason)
            is ParseResult.Failure -> PluginItemResultDto(
                rawId = rawId,
                status = "FAILURE",
                diagnostics = result.diagnostics.map { PluginDiagnosticDto(it.stage, it.message) }
            )
            is ParseResult.Partial -> PluginItemResultDto.partial(
                rawId = rawId,
                records = result.records.map { it.toPluginRecordDto() },
                diagnostics = result.diagnostics.map { PluginDiagnosticDto(it.stage, it.message) },
                readVisits = readVisits
            )
        }
    }
}
