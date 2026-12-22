package com.melonhu.indexrecord.plugin.tieba;

import com.melonhu.indexrecord.hook.BasePluginModule;
import com.melonhu.indexrecord.hook.PlatformHook;
import com.melonhu.indexrecord.hook.TiebaHook;

public final class TiebaPluginModule extends BasePluginModule {
    public static final String PLUGIN_ID = "com.melonhu.indexrecord.plugin.tieba";

    @Override
    protected String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    protected String getLogTag(String packageName) {
        return "TiebaPlugin: ";
    }

    @Override
    protected PlatformHook resolveHook(String packageName) {
        switch (packageName) {
            case "com.baidu.tieba":
            case "com.huanchengfly.tieba.post":
                return new TiebaHook();
            default:
                return null;
        }
    }
}
