package com.melonhu.indexrecord.plugin.bilibili;

import com.melonhu.indexrecord.hook.BasePluginModule;
import com.melonhu.indexrecord.hook.PlatformHook;
import com.melonhu.indexrecord.hook.BilibiliHook;

public final class BilibiliPluginModule extends BasePluginModule {
    public static final String PLUGIN_ID = "com.melonhu.indexrecord.plugin.bilibili";

    @Override
    protected String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    protected String getLogTag(String packageName) {
        return "BilibiliPlugin: ";
    }

    @Override
    protected PlatformHook resolveHook(String packageName) {
        switch (packageName) {
            case "tv.danmaku.bili":
            case "com.bilibili.app.in":
                return new BilibiliHook();
            default:
                return null;
        }
    }
}
