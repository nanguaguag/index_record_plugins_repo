package com.melonhu.indexrecord.plugin.tieba

import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers
import org.junit.Assert.assertEquals
import org.junit.Test

class TiebaEnrichmentTest {
    @Test
    fun floorReadsRealTiebaParserFloorAndSubFloorKeys() {
        val floor = UniversalRecord(
            platform = "tieba",
            recordType = "floor",
            platformId = "tieba_post_200",
            parentId = "tieba_thread_100",
            extraMetadata = """{"thread_id":"100","forum_name":"图拉丁","floor":2,"thread_title":"装机讨论","agree_count":7}"""
        )
        val dto = TiebaParserService.enrich(floor, PluginMetadataHelpers.parseExtraObject(floor.extraMetadata))
        assertEquals("tieba_thread_100", dto.rootId)
        assertEquals(RelationKind.FLOOR_IN_THREAD.name, dto.relationKind)
        assertEquals(MergePolicy.PREFER_LONGER_BODY.name, dto.mergePolicy)
        assertEquals("图拉丁", dto.stdMetadata?.forumName)
        assertEquals("吧", dto.stdMetadata?.forumSuffix)
        assertEquals(2L, dto.stdMetadata?.floorNumber)
        assertEquals("图拉丁吧 · 2 楼", dto.stdMetadata?.contextLabel)

        val subReply = UniversalRecord(
            platform = "tieba",
            recordType = "comment",
            platformId = "tieba_subpost_300",
            parentId = "tieba_post_200",
            extraMetadata = """{"thread_id":"100","forum_name":"图拉丁","floor":2,"sub_floor":4}"""
        )
        val subDto = TiebaParserService.enrich(subReply, PluginMetadataHelpers.parseExtraObject(subReply.extraMetadata))
        assertEquals(2L, subDto.stdMetadata?.floorNumber)
        assertEquals(4L, subDto.stdMetadata?.subFloorNumber)
        assertEquals(RelationKind.REPLY_TO.name, subDto.relationKind)
    }
}
