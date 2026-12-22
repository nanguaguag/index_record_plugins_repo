package com.melonhu.indexrecord.plugin.hupu

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class HupuParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.hupu.HupuParser
) {}
