package com.melonhu.indexrecord.plugin.coolapk;

import com.melonhu.indexrecord.hook.BasePluginModule;
import com.melonhu.indexrecord.hook.PlatformHook;
import com.melonhu.indexrecord.hook.CoolapkHook;

public final class CoolapkPluginModule extends BasePluginModule {
    public static final String PLUGIN_ID = "com.melonhu.indexrecord.plugin.coolapk";

    @Override
    protected String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    protected String getLogTag(String packageName) {
        return "CoolapkPlugin: ";
    }

    @Override
    protected PlatformHook resolveHook(String packageName) {
        switch (packageName) {
            case "com.coolapk.market":
                return new CoolapkHook();
            default:
                return null;
        }
    }
}
