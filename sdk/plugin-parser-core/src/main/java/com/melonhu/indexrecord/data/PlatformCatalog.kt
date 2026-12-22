package com.melonhu.indexrecord.data


/** Shared platform vocabulary. Capture protocols and UI colors deliberately stay outside this catalog. */
object PlatformCatalog {
    data class Platform(val id: String, val name: String, val defaultPackage: String)

    public const val BILIBILI_PACKAGE = "tv.danmaku.bili"
    public const val BILIBILI_INTERNATIONAL_PACKAGE = "com.bilibili.app.in"
    public const val PILIPLUS_PACKAGE = "com.example.piliplus"
    public const val NETEASE_PACKAGE = "com.netease.cloudmusic"
    public const val ZHIHU_PLUS_PACKAGE = "com.github.zly2006.zhplus"
    public const val ZHIHU_PLUS_LITE_PACKAGE = "com.github.zly2006.zhplus.lite"
    public const val TIEBA_LITE_PACKAGE = "com.huanchengfly.tieba.post"

    val platforms: List<Platform> = listOf(
        Platform("zhihu", "知乎", "com.zhihu.android"),
        Platform("douban", "豆瓣", "com.douban.frodo"),
        Platform("tieba", "贴吧", "com.baidu.tieba"),
        Platform("twitter", "X", "com.twitter.android"),
        Platform("threads", "Threads", "com.instagram.barcelona"),
        Platform("reddit", "Reddit", "com.reddit.frontpage"),
        Platform("weibo", "微博", "com.sina.weibo"),
        Platform("coolapk", "酷安", "com.coolapk.market"),
        Platform("hupu", "虎扑", "com.hupu.games"),
        Platform("xiaoheihe", "小黑盒", "com.max.xiaoheihe"),
        Platform("bluesky", "Bluesky", "xyz.blueskyweb.app"),
        Platform("nga", "NGA", "gov.pianzong.androidnga"),
        Platform("bilibili", "Bilibili", BILIBILI_PACKAGE),
        Platform("netease", "网易云音乐", NETEASE_PACKAGE)
    )
    private val byId = platforms.associateBy { it.id }
    private val packageNames = platforms.associate { it.defaultPackage to it.name } + mapOf(
        "com.weico.international" to "微博国际版",
        BILIBILI_INTERNATIONAL_PACKAGE to "Bilibili 国际版",
        PILIPLUS_PACKAGE to "PiliPlus",
        ZHIHU_PLUS_PACKAGE to "知乎++",
        ZHIHU_PLUS_LITE_PACKAGE to "知乎++ Lite",
        TIEBA_LITE_PACKAGE to "Tieba Lite"
    )
    val hostPackages: List<String> = packageNames.keys.toList()

    fun displayName(platform: String): String = byId[platform]?.name
        ?: platform.trim().ifEmpty { "平台未知" }

    fun defaultPackage(platform: String): String = byId[platform]?.defaultPackage.orEmpty()

    fun packageLabel(packageName: String): String? = packageNames[packageName]
    fun knownDisplayName(platform: String): String? = byId[platform]?.name

    fun platformForPackage(packageName: String): String? {
        if (packageName == "com.weico.international") return "weibo"
        if (packageName.equals(BILIBILI_INTERNATIONAL_PACKAGE, ignoreCase = true) ||
            packageName.equals(PILIPLUS_PACKAGE, ignoreCase = true)
        ) return "bilibili"
        if (packageName.equals(ZHIHU_PLUS_PACKAGE, ignoreCase = true) ||
            packageName.equals(ZHIHU_PLUS_LITE_PACKAGE, ignoreCase = true)
        ) return "zhihu"
        if (packageName.equals(TIEBA_LITE_PACKAGE, ignoreCase = true)) return "tieba"
        return platforms.firstOrNull { it.defaultPackage.equals(packageName, ignoreCase = true) }?.id
            ?: byId[packageName]?.id
    }

    private val typeNames = mapOf(
        "question" to "问题", "answer" to "回答", "article" to "文章", "pin" to "想法",
        "comment" to "评论", "lou" to "主帖", "thread" to "帖子", "floor" to "楼层",
        "topic" to "帖子", "post" to "帖子", "review" to "长评", "interest" to "短评",
        "subject" to "条目", "note" to "日记", "tweet" to "推文", "status" to "微博",
        "feed" to "动态", "rating" to "点评", "feedArticle" to "图文", "video" to "视频", "opus" to "图文",
        "song" to "歌曲", "playlist" to "歌单", "album" to "专辑", "program" to "播客"
    )

    fun typeLabel(platform: String, type: String): String = when {
        type == "comment" && platform == "tieba" -> "楼中楼"
        type == "comment" && platform in setOf("reddit", "threads", "hupu", "xiaoheihe", "bluesky", "nga") -> "回复"
        else -> typeNames[type] ?: type.trim().ifEmpty { "类型未知" }
    }

    fun recordLabel(platform: String, type: String): String =
        "${displayName(platform)} · ${typeLabel(platform, type)}"

    // Filters identify the source as well as the type; list cards already show a platform badge.
    fun filterTypeLabel(type: String): String = when (type) {
        "question", "answer", "article", "pin" -> "知乎${typeLabel("zhihu", type)}"
        "topic", "review", "interest", "subject", "note" -> "豆瓣${typeLabel("douban", type)}"
        "post" -> "Reddit 帖子"
        "lou", "floor" -> "贴吧${typeLabel("tieba", type)}"
        "thread" -> "Threads 帖子"
        "tweet" -> "X 推文"
        "feed", "rating", "feedArticle" -> "酷安${typeLabel("coolapk", type)}"
        "video", "opus" -> "Bilibili${typeLabel("bilibili", type)}"
        "song", "playlist", "album", "program" -> "网易云音乐${typeLabel("netease", type)}"
        else -> typeLabel("", type)
    }

}
