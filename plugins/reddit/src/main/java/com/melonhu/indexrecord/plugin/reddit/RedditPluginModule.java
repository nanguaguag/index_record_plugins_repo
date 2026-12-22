package com.melonhu.indexrecord.plugin.reddit;

import com.melonhu.indexrecord.hook.BasePluginModule;
import com.melonhu.indexrecord.hook.PlatformHook;
import com.melonhu.indexrecord.hook.RedditHook;

public final class RedditPluginModule extends BasePluginModule {
    public static final String PLUGIN_ID = "com.melonhu.indexrecord.plugin.reddit";

    @Override
    protected String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    protected String getLogTag(String packageName) {
        return "RedditPlugin: ";
    }

    @Override
    protected PlatformHook resolveHook(String packageName) {
        switch (packageName) {
            case "com.reddit.frontpage":
                return new RedditHook();
            default:
                return null;
        }
    }
}
