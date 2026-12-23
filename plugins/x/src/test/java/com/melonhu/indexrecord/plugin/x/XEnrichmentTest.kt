package com.melonhu.indexrecord.plugin.x

import com.melonhu.indexrecord.data.model.UniversalRecord
import com.melonhu.indexrecord.plugin.api.MergePolicy
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginMetadataHelpers
import org.junit.Assert.assertEquals
import org.junit.Test

class XEnrichmentTest {
    @Test
    fun tweetEmitsCanonicalIdAndCommentRebindPatch() {
        val tweet = UniversalRecord(
            platform = "twitter",
            recordType = "tweet",
            platformId = "twitter_tweet_12345",
            extraMetadata = """{"like_count":10,"retweet_count":3,"bookmark_count":2}"""
        )
        val dto = XParserService.enrich(tweet, PluginMetadataHelpers.parseExtraObject(tweet.extraMetadata))
        assertEquals("twitter_status_12345", dto.canonicalId)
        assertEquals(MergePolicy.MERGE_EXTRA_NON_EMPTY.name, dto.mergePolicy)
        assertEquals(10L, dto.stdMetadata?.likeCount)

        val patches = XParserService.patchesFor(listOf(tweet))
        assertEquals(1, patches.size)
        assertEquals("twitter_comment_12345", patches.single().matchParentId)
        assertEquals("twitter_tweet_12345", patches.single().setParentId)
    }
}
