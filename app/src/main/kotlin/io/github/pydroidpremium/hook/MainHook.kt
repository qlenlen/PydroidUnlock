package io.github.pydroidpremium.hook

import android.os.Build
import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.HotReloadedParam
import io.github.libxposed.api.XposedModuleInterface.HotReloadingParam
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import io.github.lingqiqi5211.ezhooktool.xposed.EzXposed
import io.github.pydroidpremium.hook.hooks.PremiumHook
import io.github.pydroidpremium.hook.hooks.AdsHook
import io.github.pydroidpremium.hook.hooks.PromoHook

private const val TARGET_PACKAGE = "ru.iiec.pydroid3"

class MainHook : XposedModule() {
    override fun onModuleLoaded(param: ModuleLoadedParam) {
        EzXposed.initOnModuleLoaded(this, param)
        EzXposed.onTargetReady { installHooksForCurrentScope() }
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        if (!param.isFirstPackage || param.packageName != TARGET_PACKAGE) return
        EzXposed.initOnPackageLoaded(param)
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!param.isFirstPackage || param.packageName != TARGET_PACKAGE) return
        EzXposed.initOnPackageReady(param)
    }

    override fun onHotReloading(param: HotReloadingParam): Boolean =
        EzXposed.handleHotReloading(param)

    override fun onHotReloaded(param: HotReloadedParam) {
        EzXposed.handleHotReloadedWithTargetReady(
            this,
            param,
            targetReady = { installHooksForCurrentScope() },
        )
    }

    private fun installHooksForCurrentScope() {
        val switches = readHookSwitches()
        Log.i(TAG, "installHooks: premium=${switches.premium} closead=${switches.closeAd} nojump=${switches.noJump}")
        if (switches.premium) PremiumHook.init()
        if (switches.closeAd) AdsHook.init()
        if (switches.noJump) PromoHook.init()
    }

    private fun readHookSwitches(): HookSwitches {
        val prefs = EzXposed.base.getRemotePreferences("yepqqw")
        return HookSwitches(
            premium = prefs.getBoolean("Premium", true),
            closeAd = prefs.getBoolean("Closead", true),
            noJump = prefs.getBoolean("Nojump", true),
        )
    }

    private data class HookSwitches(
        val premium: Boolean,
        val closeAd: Boolean,
        val noJump: Boolean,
    )

    companion object {
        const val TAG = "PydroidPremium"
    }
}
