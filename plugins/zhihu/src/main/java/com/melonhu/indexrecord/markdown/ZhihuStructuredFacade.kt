package com.melonhu.indexrecord.markdown

import com.google.gson.JsonElement
import com.melonhu.indexrecord.parser.zhihu.markdown.zhihuStructuredContentToMarkdown as internalConvert

fun zhihuStructuredContentToMarkdown(scElement: JsonElement?): String = internalConvert(scElement)
