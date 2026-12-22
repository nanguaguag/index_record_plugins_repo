package com.melonhu.indexrecord.plugin.piliplus

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class PiliPlusParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.piliplus.PiliPlusParser
) {}
