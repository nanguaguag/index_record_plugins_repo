package com.melonhu.indexrecord.plugin.x

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class XParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.x.XParser
) {
    override fun shouldProcess(item: RawCaptureItem, ctx: ParseContext): Boolean {
        val mode = ctx.settings["record_mode"] ?: "READ"
        return mode == "PUSH" || item.url.contains("ConversationTimeline")
    }
}
