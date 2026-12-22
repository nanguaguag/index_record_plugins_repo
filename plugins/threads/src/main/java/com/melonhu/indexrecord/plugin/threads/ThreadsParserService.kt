package com.melonhu.indexrecord.plugin.threads

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class ThreadsParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.threads.ThreadsParser
) {
    override fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean {
        val mode = ctx.settings["record_mode"] ?: "READ"
        return mode == "PUSH" || run { val p = runCatching { java.net.URI(item.url).path }.getOrNull() ?: ""; Regex("^/api/v1/text_feed/[0-9]+/replies_streaming/?$").matches(p) || p.trimEnd('/') == "/api/v1/feed/text_post_app_replies" }
    }
}
