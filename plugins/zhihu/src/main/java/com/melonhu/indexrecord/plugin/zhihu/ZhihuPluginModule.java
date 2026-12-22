package com.melonhu.indexrecord.plugin.zhihu;

import com.melonhu.indexrecord.hook.BasePluginModule;
import com.melonhu.indexrecord.hook.PlatformHook;
import com.melonhu.indexrecord.hook.ZhihuHook;

public final class ZhihuPluginModule extends BasePluginModule {
    public static final String PLUGIN_ID = "com.melonhu.indexrecord.plugin.zhihu";

    @Override
    protected String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    protected String getLogTag(String packageName) {
        return "ZhihuPlugin: ";
    }

    @Override
    protected PlatformHook resolveHook(String packageName) {
        switch (packageName) {
            case "com.zhihu.android":
            case "com.github.zly2006.zhplus":
            case "com.github.zly2006.zhplus.lite":
                return new ZhihuHook();
            default:
                return null;
        }
    }
}
