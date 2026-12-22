package com.melonhu.indexrecord.plugin.nga

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class NgaParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.nga.NgaParser
) {}
