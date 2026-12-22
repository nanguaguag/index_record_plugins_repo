package com.melonhu.indexrecord.plugin.zhihu

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class ZhihuParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.zhihu.ZhihuParser
) {}
