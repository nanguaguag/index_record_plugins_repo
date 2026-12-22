package com.melonhu.indexrecord.plugin.xiaoheihe

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class XiaoheiheParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.xiaoheihe.XiaoheiheParser
) {}
