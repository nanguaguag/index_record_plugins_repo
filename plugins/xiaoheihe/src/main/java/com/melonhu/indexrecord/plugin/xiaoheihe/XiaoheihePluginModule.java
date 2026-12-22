package com.melonhu.indexrecord.plugin.xiaoheihe;

import com.melonhu.indexrecord.hook.BasePluginModule;
import com.melonhu.indexrecord.hook.PlatformHook;
import com.melonhu.indexrecord.hook.XiaoheiheHook;

public final class XiaoheihePluginModule extends BasePluginModule {
    public static final String PLUGIN_ID = "com.melonhu.indexrecord.plugin.xiaoheihe";

    @Override
    protected String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    protected String getLogTag(String packageName) {
        return "XiaoheihePlugin: ";
    }

    @Override
    protected PlatformHook resolveHook(String packageName) {
        switch (packageName) {
            case "com.max.xiaoheihe":
                return new XiaoheiheHook();
            default:
                return null;
        }
    }
}
