package com.melonhu.indexrecord.plugin.coolapk

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class CoolapkParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.coolapk.CoolapkParser
) {}
