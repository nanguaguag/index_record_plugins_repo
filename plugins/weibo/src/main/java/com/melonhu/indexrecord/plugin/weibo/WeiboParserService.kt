package com.melonhu.indexrecord.plugin.weibo

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class WeiboParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.weibo.WeiboParser
) {
    override fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean {
        val mode = ctx.settings["record_mode"] ?: "READ"
        return mode == "PUSH" || run { val p = runCatching { java.net.URI(item.url).path }.getOrNull() ?: ""; p in setOf("/2/statuses/container_detail", "/2/statuses/container_detail_comment", "/2/comments/build_comments", "/2/statuses/show", "/statuses/show") }
    }
}
