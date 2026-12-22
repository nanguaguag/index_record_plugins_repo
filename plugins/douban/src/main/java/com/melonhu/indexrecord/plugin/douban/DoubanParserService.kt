package com.melonhu.indexrecord.plugin.douban

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class DoubanParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.douban.DoubanParser
) {}
