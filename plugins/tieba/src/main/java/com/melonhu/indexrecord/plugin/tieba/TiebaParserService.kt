package com.melonhu.indexrecord.plugin.tieba

import com.melonhu.indexrecord.plugin.parser.LegacyRawParserService
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class TiebaParserService : LegacyRawParserService(
    parser = com.melonhu.indexrecord.parser.tieba.TiebaParser, wrapBinaryAsBase64JsonEnvelope = true
) {}
