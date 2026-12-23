package com.melonhu.indexrecord.plugin.coolapk

import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers
import org.junit.Assert.assertEquals
import org.junit.Test

class CoolapkEnrichmentTest {
    @Test
    fun questionAndAnswerNormalizeCanonicalIdToCoolapkFeedNamespace() {
        val question = UniversalRecord(
            platform = "coolapk",
            recordType = "question",
            platformId = "coolapk_question_555",
            extraMetadata = """{"likenum":4}"""
        )
        val qDto = CoolapkParserService.enrich(question, PluginMetadataHelpers.parseExtraObject(question.extraMetadata))
        assertEquals("coolapk_feed_555", qDto.canonicalId)

        val answer = UniversalRecord(
            platform = "coolapk",
            recordType = "answer",
            platformId = "coolapk_answer_777",
            parentId = "coolapk_question_555",
            extraMetadata = """{"likenum":9}"""
        )
        val aDto = CoolapkParserService.enrich(answer, PluginMetadataHelpers.parseExtraObject(answer.extraMetadata))
        assertEquals("coolapk_feed_777", aDto.canonicalId)
        assertEquals(RelationKind.ANSWER_TO_QUESTION.name, aDto.relationKind)
    }
}
