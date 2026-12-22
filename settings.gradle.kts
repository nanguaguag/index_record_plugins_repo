pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://www.jitpack.io")
    }
}

rootProject.name = "index-record-plugins"

include(
    ":sdk:plugin-api",
    ":sdk:plugin-hook-core",
    ":sdk:plugin-parser-core",
    ":sdk:plugin-testing",
    ":plugins:zhihu",
    ":plugins:douban",
    ":plugins:tieba",
    ":plugins:x",
    ":plugins:threads",
    ":plugins:reddit",
    ":plugins:weibo",
    ":plugins:coolapk",
    ":plugins:hupu",
    ":plugins:xiaoheihe",
    ":plugins:bluesky",
    ":plugins:nga",
    ":plugins:bilibili",
    ":plugins:piliplus",
    ":plugins:netease"
)
