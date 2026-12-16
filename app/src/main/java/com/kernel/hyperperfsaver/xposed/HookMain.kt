package com.kernel.hyperperfsaver.xposed

import androidx.annotation.Keep
import com.kernel.hyperperfsaver.Constants.LOG_TAG
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage

@Keep
class HookMain : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        try {
            JoyoseHook.initHook(lpparam)
        } catch (e: Throwable) {
            XposedBridge.log("[${LOG_TAG}] failed to hook joyose in ${lpparam.processName}. ${e.message}")
        }
        try {
            PowerKeeperHook.initHook(lpparam)
        } catch (e: Throwable) {
            XposedBridge.log("[${LOG_TAG}] failed to hook powerkeeper in ${lpparam.processName}. ${e.message}")
        }
    }
}
