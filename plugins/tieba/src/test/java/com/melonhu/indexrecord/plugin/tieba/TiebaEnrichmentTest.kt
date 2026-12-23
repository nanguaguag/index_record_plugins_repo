package com.melonhu.indexrecord.plugin.tieba

import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.api.RelationKind
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers
import org.junit.Assert.assertEquals
import org.junit.Test

class TiebaEnrichmentTest {
    @Test
    fun floorEmitsForumMetadataRootIdAndRelation() {
        val floor = UniversalRecord(
            platform = "tieba",
            recordType = "floor",
            platformId = "tieba_floor_200",
            parentId = "tieba_thread_100",
            extraMetadata = """{"thread_id":"100","forum_name":"图拉丁","floor_number":2,"thread_title":"装机讨论","agree_count":7}"""
        )
        val dto = TiebaParserService.enrich(floor, PluginMetadataHelpers.parseExtraObject(floor.extraMetadata))
        assertEquals("tieba_thread_100", dto.rootId)
        assertEquals(RelationKind.FLOOR_IN_THREAD.name, dto.relationKind)
        assertEquals(MergePolicy.PREFER_LONGER_BODY.name, dto.mergePolicy)
        assertEquals("图拉丁", dto.stdMetadata?.forumName)
        assertEquals("吧", dto.stdMetadata?.forumSuffix)
        assertEquals(2L, dto.stdMetadata?.floorNumber)
        assertEquals("图拉丁吧 · 2 楼", dto.stdMetadata?.contextLabel)
    }
}
