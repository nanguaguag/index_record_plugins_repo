package com.melonhu.indexrecord.data.model

enum class RecordBodyFormat(val storageValue: String) {
    PLAIN_TEXT("plain_text"),
    HTML("html"),
    MARKDOWN("markdown"),
    MARKDOWN_MATH("markdown_math");

    companion object {
        fun fromStorage(value: String): RecordBodyFormat =
            entries.firstOrNull { it.storageValue == value }
                ?: throw IllegalArgumentException("Unknown content format: '$value'")
    }
}

data class RawData(
    var id: Long = 0,
    var url: String = "",
    var json: String = "",
    var hostApp: String = "",
    var timestamp: Long = System.currentTimeMillis(),
    var isParsed: Boolean = false
)

data class UniversalRecord(
    var id: Long = 0,
    var platform: String = "",
    var recordType: String = "",
    var sourceApp: String? = null,
    var platformId: String = "",
    var title: String = "",
    var content: String = "",
    var authorId: String = "",
    var authorName: String = "",
    var authorAvatar: String = "",
    var sourceUrl: String = "",
    var parentId: String = "",
    var publishTime: Long = 0,
    var captureTime: Long = System.currentTimeMillis(),
    var extraMetadata: String = "{}",
    var contentFormat: String = RecordBodyFormat.PLAIN_TEXT.storageValue
)
