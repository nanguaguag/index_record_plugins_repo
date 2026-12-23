package com.melonhu.indexrecord.plugin.reddit

import com.melonhu.indexrecord.plugin.api.VisitMode
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedditEnrichmentTest {
    @Test
    fun readModePostEmitsUpsertOnlyAndDeferredCorrelateAndCommentsHasNextPage() {
        val payload = """
            {
              "data": {
                "postInfoById": {
                  "id": "t3_abc123",
                  "title": "Hello Reddit",
                  "score": 15,
                  "commentCount": 3,
                  "createdAt": "2026-01-01T00:00:00.000+0000",
                  "subreddit": {"name": "androiddev"},
                  "authorInfo": {"id": "t2_u1", "name": "alice"},
                  "content": {"markdown": "Full post body"},
                  "commentForest": {"pageInfo": {"hasNextPage": true}, "trees": []}
                }
              }
            }
        """.trimIndent()
        val item = RawCaptureItem(
            rawId = 1L,
            url = "https://gql-fed.reddit.com/",
            cleanUrl = "https://gql-fed.reddit.com/",
            hostApp = "com.reddit.frontpage",
            contentType = "application/json",
            timestamp = 1766400000000L,
            payloadBytes = payload.toByteArray()
        )
        val readRes = RedditParserService.parseBatch(listOf(item), ParseContext("com.melonhu.indexrecord.plugin.reddit", mapOf("record_mode" to "READ"))).single()
        val post = readRes.records.first { it.recordType == "post" }
        assertTrue("READ mode post must set upsertOnly=true", post.upsertOnly)
        assertEquals(VisitMode.DEFERRED_CORRELATE.name, post.visitMode)
        assertEquals(true, post.stdMetadata?.commentsHasNextPage)

        val browseRes = RedditParserService.parseBatch(listOf(item), ParseContext("com.melonhu.indexrecord.plugin.reddit", mapOf("record_mode" to "BROWSE"))).single()
        val browsePost = browseRes.records.first { it.recordType == "post" }
        assertFalse("BROWSE mode post must set upsertOnly=false", browsePost.upsertOnly)
        assertEquals(VisitMode.IMMEDIATE.name, browsePost.visitMode)
    }
}
