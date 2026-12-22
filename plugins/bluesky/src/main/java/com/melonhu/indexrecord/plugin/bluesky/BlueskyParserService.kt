package com.melonhu.indexrecord.plugin.bluesky

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class BlueskyParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.bluesky.BlueskyParser
) {
    override fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean {
        val mode = ctx.settings["record_mode"] ?: "READ"
        return mode == "PUSH" || run { val p = runCatching { java.net.URI(item.url).path }.getOrNull() ?: ""; p == "/xrpc/app.bsky.feed.getPostThread" || p == "/xrpc/app.bsky.unspecced.getPostThreadV2" }
    }
}
