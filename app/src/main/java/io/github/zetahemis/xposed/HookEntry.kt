package io.github.zetahemis.xposed

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import io.github.zetahemis.util.HookStatus

class HookEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        when (lpparam.packageName) {
            "io.github.zetahemis" -> hookSelfStatus(lpparam.classLoader)
            HookStatus.TARGET_PACKAGE -> hookHemis(lpparam.classLoader)
        }
    }

    private fun hookSelfStatus(classLoader: ClassLoader) {
        runCatching {
            XposedHelpers.findAndHookMethod(
                "io.github.zetahemis.util.HookStatus",
                classLoader,
                "isModuleActive",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.result = true
                    }
                }
            )
        }
    }

    private fun hookHemis(classLoader: ClassLoader) {
        AvatarProvider.logInfo("Initializing ZetaHemis hooks for ${HookStatus.TARGET_PACKAGE}")
        runCatching { OkHttpHook.install(classLoader) }
        runCatching { UiAvatarHook.install() }
    }
}
