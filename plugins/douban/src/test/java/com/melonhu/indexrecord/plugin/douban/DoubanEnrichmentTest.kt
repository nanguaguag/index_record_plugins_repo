package com.melonhu.indexrecord.plugin.douban

import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DoubanEnrichmentTest {
    @Test
    fun subjectEmitsStructuredStdMetadataAndInterestTitlePatch() {
        val subject = UniversalRecord(
            platform = "douban",
            recordType = "subject",
            platformId = "douban_movie_1292052",
            title = "肖申克的救赎",
            content = "希望让人自由。",
            extraMetadata = """{
                "subject_id":"1292052",
                "subject_title":"肖申克的救赎",
                "subject_type":"movie",
                "year":"1994",
                "rating_value":9.7,
                "rating_stars":5.0,
                "rating_count":3000000,
                "directors":["弗兰克·德拉邦特"],
                "genres":["剧情","犯罪"]
            }"""
        )
        val dto = DoubanParserService.enrich(subject, PluginMetadataHelpers.parseExtraObject(subject.extraMetadata))
        assertEquals(MergePolicy.MERGE_EXTRA_NON_EMPTY.name, dto.mergePolicy)
        val stdSubject = dto.stdMetadata?.subject
        assertNotNull(stdSubject)
        assertEquals("电影", stdSubject!!.subtypeLabel)
        assertEquals("豆瓣评分", stdSubject.ratingLabel)
        assertEquals("TM", stdSubject.ratingBadge)
        assertEquals(9.7, stdSubject.ratingValue, 0.001)
        assertEquals(listOf("导演" to "弗兰克·德拉邦特"), stdSubject.infoRows.map { it.label to it.value })

        val patches = DoubanParserService.patchesFor(listOf(subject))
        assertEquals(1, patches.size)
        assertEquals("douban_movie_1292052", patches.single().matchParentId)
        assertEquals("interest", patches.single().matchRecordType)
        assertEquals("电影短评：肖申克的救赎", patches.single().setTitle)
        val patchExtra = PluginMetadataHelpers.parseExtraObject(patches.single().mergeExtraJson.orEmpty())
        assertEquals("肖申克的救赎", patchExtra.get("subject_title").asString)
        assertEquals("肖申克的救赎", patchExtra.getAsJsonObject("_std").get("group_title").asString)
        assertEquals("douban_movie_1292052", patchExtra.getAsJsonObject("_std").getAsJsonObject("ref_target").get("platformId").asString)
    }

    @Test
    fun interestWithoutSubjectTitleDoesNotBakeNumericSubjectIdIntoGroupTitle() {
        val interest = UniversalRecord(
            platform = "douban",
            recordType = "interest",
            platformId = "douban_interest_2",
            parentId = "douban_movie_1292052",
            title = "电影短评：1292052",
            content = "好电影",
            extraMetadata = """{"subject_id":"1292052","subject_type":"movie","star_count":4}"""
        )
        val dto = DoubanParserService.enrich(interest, PluginMetadataHelpers.parseExtraObject(interest.extraMetadata))
        org.junit.Assert.assertNull(dto.stdMetadata?.groupTitle)
        assertEquals("电影短评", dto.stdMetadata?.groupTypeLabel)
    }

    @Test
    fun interestEmitsRelationGroupMetadataAndRefTarget() {
        val interest = UniversalRecord(
            platform = "douban",
            recordType = "interest",
            platformId = "douban_interest_1",
            parentId = "douban_movie_1292052",
            title = "电影短评：肖申克的救赎",
            content = "神作",
            extraMetadata = """{"subject_id":"1292052","subject_type":"movie","subject_title":"肖申克的救赎","star_count":5}"""
        )
        val dto = DoubanParserService.enrich(interest, PluginMetadataHelpers.parseExtraObject(interest.extraMetadata))
        assertEquals(RelationKind.BELONGS_TO_SUBJECT.name, dto.relationKind)
        assertEquals("肖申克的救赎", dto.stdMetadata?.groupTitle)
        assertEquals("电影短评", dto.stdMetadata?.groupTypeLabel)
        assertEquals(5.0, dto.stdMetadata?.starRating ?: 0.0, 0.001)
        assertEquals("douban_movie_1292052", dto.stdMetadata?.refTarget?.platformId)
    }
}
