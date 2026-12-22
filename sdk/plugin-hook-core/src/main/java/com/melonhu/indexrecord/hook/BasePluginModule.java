package com.melonhu.indexrecord.hook;

import androidx.annotation.NonNull;
import io.github.libxposed.api.XposedModule;

/**
 * Base XposedModule entry point for all Index Record plugins (LibXposed API 102).
 * Subclasses supply their pluginId (matching applicationId) and resolve a PlatformHook per package.
 */
public abstract class BasePluginModule extends XposedModule {

    protected abstract String getPluginId();

    protected String getLogTag(String packageName) {
        return getPluginId() + ": ";
    }

    protected abstract PlatformHook resolveHook(String packageName);

    @Override
    public void onPackageReady(@NonNull PackageReadyParam param) {
        String packageName = param.getPackageName();
        String processName = param.getApplicationInfo().processName;
        ClassLoader classLoader = param.getClassLoader();

        PlatformHook hook = resolveHook(packageName);
        if (hook == null) {
            detach();
            return;
        }

        HookContext context = new HookContext(
            this,
            getPluginId(),
            packageName,
            processName,
            getLogTag(packageName)
        );
        context.log("Loaded plugin " + getPluginId() + " in " + packageName + " (" + processName + ")");
        hook.init(context, classLoader);
    }
}
