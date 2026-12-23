package com.melonhu.indexrecord.plugin.zhihu

import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ZhihuEnrichmentTest {
    @Test
    fun questionEmitsQaStdMetadataAuxiliaryPolicyAndBackfillPatches() {
        val question = UniversalRecord(
            platform = "zhihu",
            recordType = "question",
            platformId = "zhihu_question_100",
            title = "如何评价插件解耦？",
            sourceUrl = "https://api.zhihu.com/questions/100/feeds",
            extraMetadata = """{
                "question_id":"100",
                "excerpt":"问题摘要",
                "topics":[{"id":"1","name":"软件架构"}],
                "answer_refs":[{"id":"999","excerpt":"很棒","voteup_count":42,"author":{"id":"u1","name":"Alice"}}]
            }"""
        )
        val dto = ZhihuParserService.enrich(question, PluginMetadataHelpers.parseExtraObject(question.extraMetadata))
        assertEquals(MergePolicy.NO_SNAPSHOT_AUXILIARY.name, dto.mergePolicy)
        val qa = dto.stdMetadata?.qa
        assertNotNull(qa)
        assertEquals("问题摘要", qa!!.excerpt)
        assertEquals("zhihu_answer_999", qa.answerRefs.single().targetPlatformId)

        val patches = ZhihuParserService.patchesFor(listOf(question))
        assertEquals(2, patches.size)
        assertEquals("question_id", patches[0].matchExtraKey)
        assertEquals("100", patches[0].matchExtraValue)
        assertEquals("zhihu_question_100", patches[0].fillMissingParentId)
        assertEquals("zhihu_answer_999", patches[1].platformId)
    }

    @Test
    fun answerEmitsRelationAndHomeGroupMetadata() {
        val answer = UniversalRecord(
            platform = "zhihu",
            recordType = "answer",
            platformId = "zhihu_answer_999",
            parentId = "zhihu_question_100",
            title = "如何评价插件解耦？",
            extraMetadata = """{"voteup_count":42,"comment_count":5,"author_headline":"架构师"}"""
        )
        val dto = ZhihuParserService.enrich(answer, PluginMetadataHelpers.parseExtraObject(answer.extraMetadata))
        assertEquals(RelationKind.ANSWER_TO_QUESTION.name, dto.relationKind)
        assertEquals("赞同", dto.stdMetadata?.likeLabel)
        assertEquals("评论", dto.stdMetadata?.replyLabel)
        assertEquals("架构师", dto.stdMetadata?.authorHeadline)
        assertEquals("如何评价插件解耦？", dto.stdMetadata?.groupTitle)
    }
}
