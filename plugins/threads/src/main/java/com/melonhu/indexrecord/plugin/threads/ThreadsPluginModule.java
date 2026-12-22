package com.melonhu.indexrecord.plugin.threads;

import com.melonhu.indexrecord.hook.BasePluginModule;
import com.melonhu.indexrecord.hook.PlatformHook;
import com.melonhu.indexrecord.hook.ThreadsHook;

public final class ThreadsPluginModule extends BasePluginModule {
    public static final String PLUGIN_ID = "com.melonhu.indexrecord.plugin.threads";

    @Override
    protected String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    protected String getLogTag(String packageName) {
        return "ThreadsPlugin: ";
    }

    @Override
    protected PlatformHook resolveHook(String packageName) {
        switch (packageName) {
            case "com.instagram.barcelona":
                return new ThreadsHook();
            default:
                return null;
        }
    }
}
