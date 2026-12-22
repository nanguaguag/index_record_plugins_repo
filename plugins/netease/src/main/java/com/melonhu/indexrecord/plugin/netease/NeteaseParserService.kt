package com.melonhu.indexrecord.plugin.netease

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class NeteaseParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.netease.NeteaseParser
) {}
