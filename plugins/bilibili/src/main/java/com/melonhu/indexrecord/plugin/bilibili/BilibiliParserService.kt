package com.melonhu.indexrecord.plugin.bilibili

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class BilibiliParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.bilibili.BilibiliParser
) {}
