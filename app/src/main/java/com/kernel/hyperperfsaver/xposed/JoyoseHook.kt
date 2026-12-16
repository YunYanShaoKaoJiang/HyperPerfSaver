package com.kernel.hyperperfsaver.xposed

import android.app.Application
import android.content.ContentResolver
import android.content.Context
import com.kernel.hyperperfsaver.ConfigProvider
import com.kernel.hyperperfsaver.ConfigProvider.Companion.JOYOSE_CONFIG_URI
import com.kernel.hyperperfsaver.Constants.JOYOSE_PKG
import com.kernel.hyperperfsaver.Constants.LOG_TAG
import com.kernel.hyperperfsaver.JoyoseProfileRule
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import org.json.JSONArray
import org.json.JSONObject
import java.io.*
import java.net.HttpURLConnection
import java.net.URL

object JoyoseHook {
    fun initHook(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != JOYOSE_PKG) return

        val joyoseContextHolder = arrayOf<Context?>(null)
        val joyoseProfileRuleHolder = arrayOf(JoyoseProfileRule.BLOCK_ALL)
        val disableCloudControlHolder = arrayOf(true)
        XposedHelpers.findAndHookMethod(Application::class.java, "onCreate",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val context = param.thisObject as Context
                    joyoseContextHolder[0] = context.applicationContext
                    val updateJoyoseConfig = fun() {
                        ConfigProvider.getJoyoseConfig(context)?.let { config ->
                            val old = joyoseProfileRuleHolder[0]
                            joyoseProfileRuleHolder[0] = config.rule
                            disableCloudControlHolder[0] = config.disableCloudControl
                            XposedBridge.log(
                                "[${LOG_TAG}] joyose config updated: rule ${old.value} -> " +
                                    "${config.rule.value}, disableCloudControl=${config.disableCloudControl}",
                            )
                        }
                    }
                    ConfigProvider.observeChange(context, JOYOSE_CONFIG_URI, updateJoyoseConfig)
                    updateJoyoseConfig()
                }
            })
        hookDisableCloudControl(lpparam, disableCloudControlHolder)
        var unHook: XC_MethodHook.Unhook? = null
        unHook = XposedHelpers.findAndHookConstructor(HttpURLConnection::class.java, URL::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    hookHttpImpl(param.thisObject::class.java)
                    unHook?.unhook() // hook once
                }
            })
        val jsonReaderClass = XposedHelpers.findClassIfExists(
            "com.google.gson.stream.JsonReader", lpparam.classLoader)
        val jsonParserClass = XposedHelpers.findClassIfExists(
            "com.google.gson.JsonParser", lpparam.classLoader)
        if (jsonReaderClass != null && jsonParserClass != null) {
            safeFindAndHookMethod(
                jsonParserClass,
                "parse",
                jsonReaderClass,
                object : XC_MethodHook() {
                    fun updateJoyoseProfile(profile: JSONObject?) {
                        joyoseContextHolder[0]?.let { context ->
                            ConfigProvider.updateJoyoseProfile(context, profile)
                        }
                    }
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val config = parseCloudConfig(param.result) ?: return
                        val hackProfile = hackProfile(config, joyoseProfileRuleHolder[0])
                        updateJoyoseProfile(hackProfile)
                        val replacedProfile = replaceCloudConfig(param.result, hackProfile)
                        val reader = XposedHelpers.findConstructorExact(jsonReaderClass, Reader::class.java)
                            .newInstance(StringReader(replacedProfile.toString()))
                        param.result = XposedBridge.invokeOriginalMethod(param.method, param.thisObject, arrayOf(reader))
                    }
                }
            )
        } else {
            XposedBridge.log("[$LOG_TAG] gson classes not found, skip cloud profile parsing hooks")
        }
        val settingsCloudDataClass = XposedHelpers.findClassIfExists(
            "android.provider.MiuiSettings\$SettingsCloudData", lpparam.classLoader)
        if (settingsCloudDataClass != null) {
            safeFindAndHookMethod(
                settingsCloudDataClass,
                "getCloudDataList",
                ContentResolver::class.java, String::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.result = null
                    }
                }
            )
        } else {
            XposedBridge.log("[$LOG_TAG] SettingsCloudData class not found, skip cloud data hooks")
        }
        XposedBridge.log("[${LOG_TAG}] process hooked: ${lpparam.processName}")
    }

    /**
     * Disable Joyose cloud control globally (ported from HyperCeiler's DisableCloudControl).
     *
     * Joyose's SyncHelper runnable (`f.h$a.run()`, the method logging "job exist, sync local...")
     * periodically pulls and applies all cloud-delivered policies. Skipping it prevents any cloud
     * strategy from being applied, not just refresh-rate related ones.
     */
    private fun hookDisableCloudControl(
        lpparam: XC_LoadPackage.LoadPackageParam,
        enabledHolder: Array<Boolean>,
    ) {
        val syncRunnableClass = XposedHelpers.findClassIfExists("f.h\$a", lpparam.classLoader)
        if (syncRunnableClass == null) {
            XposedBridge.log("[${LOG_TAG}] cloud control sync class not found: f.h\$a")
            return
        }
        val runMethod = syncRunnableClass.declaredMethods.firstOrNull {
            it.name == "run" && it.parameterTypes.isEmpty()
        }
        if (runMethod == null) {
            XposedBridge.log("[${LOG_TAG}] cloud control sync method not found: f.h\$a.run()")
            return
        }
        val skippedLogged = BooleanArray(1)
        XposedBridge.hookMethod(runMethod, object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (enabledHolder[0]) {
                    param.result = null
                    if (!skippedLogged[0]) {
                        skippedLogged[0] = true
                        XposedBridge.log(
                            "[${LOG_TAG}] cloud control sync skipped: " +
                                "${syncRunnableClass.name}.${runMethod.name}()",
                        )
                    }
                }
            }
        })
        XposedBridge.log(
            "[${LOG_TAG}] cloud control sync hooked: ${syncRunnableClass.name}.${runMethod.name}()",
        )
    }

    /**
     * parse cloud configs from Gson's JsonObject to JSONObject
     */
    private fun parseCloudConfig(gsonJsonObject: Any?): JSONObject? {
        gsonJsonObject ?: return null
        val resultJson = JSONObject(gsonJsonObject.toString())
        val commonConfig = resultJson.optJSONObject("common_config")
            ?.takeIf { it.optString("config_name") == "common_config" }
            ?: resultJson.optJSONObject("data")?.optJSONObject("common_config")
                ?.takeIf { it.optString("config_name") == "common_config" }
        val boosterConfig = resultJson.optJSONObject("booster_config")
            ?.takeIf { it.optString("config_name") == "booster_config" }
        if (commonConfig == null && boosterConfig == null) {
            return null
        }
        return JSONObject().apply {
            commonConfig?.let { put("common_config", it) }
            boosterConfig?.let { put("booster_config", it) }
        }
    }

    /**
     * replace cloud configs witch hacked values
     */
    private fun replaceCloudConfig(gsonJsonObject: Any, hackProfile: JSONObject): JSONObject {
        val resultJson = JSONObject(gsonJsonObject.toString())
        val commonConfig = hackProfile.optJSONObject("common_config") ?: JSONObject()
        val boosterConfig = hackProfile.optJSONObject("booster_config") ?: JSONObject()
        if (resultJson.optJSONObject("common_config") != null) {
            resultJson.put("common_config", commonConfig)
        } else if (resultJson.optJSONObject("data")?.optJSONObject("common_config") != null) {
            resultJson.getJSONObject("data").put("common_config", commonConfig)
        }
        if (resultJson.optJSONObject("booster_config") != null) {
            resultJson.put("booster_config", boosterConfig)
        }
        return resultJson
    }

    /**
     * Hook HttpURLConnection used to block tracking and ad request
     */
    private fun hookHttpImpl(httpImplClass: Class<*>) {
        val blockRequestHook = object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val con = param.thisObject as HttpURLConnection
                val url = con.url?.toString() ?: return
                if (url.contains(Regex("(tracking|ad)(\\.[^/]+)*\\.(miui|xiaomi)\\.com/"))) {
                    param.throwable = IOException() // stop tracking and ad requests
                }
            }
        }
        safeFindAndHookMethod(httpImplClass, "connect", blockRequestHook)
        safeFindAndHookMethod(httpImplClass, "getOutputStream", blockRequestHook)
        safeFindAndHookMethod(httpImplClass, "getInputStream", blockRequestHook)
        XposedBridge.log("[${LOG_TAG}] HttpURLConnection hooked, impl: ${httpImplClass.name}")
    }

    /**
     * Hack joyose profile here.
     * Not sure what it does exactly, but "dynamic_fps" is known to be used to limit game FPS
     */
    private fun hackProfile(profile: JSONObject, profileRule: JoyoseProfileRule): JSONObject {
        XposedBridge.log("[$LOG_TAG] apply cloud profile rule: ${profileRule.value}")
        if (profileRule == JoyoseProfileRule.KEEP_ALL) {
            XposedBridge.log("[$LOG_TAG] cloud profile kept")
            return profile
        }
        if (profileRule == JoyoseProfileRule.BLOCK_ALL) {
            XposedBridge.log("[$LOG_TAG] cloud profile blocked")
            // return empty profile with correct name and version
            return JSONObject().apply {
                arrayOf("common_config", "booster_config").forEach { name ->
                    profile.optJSONObject(name)?.let { oldConf ->
                        put(name, JSONObject().also { newConf ->
                            newConf.put("config_name", oldConf.opt("config_name"))
                            newConf.put("version", oldConf.optInt("version"))
                            newConf.put("group_name", oldConf.opt("group_name"))
                            newConf.put("enable", false)
                            newConf.put("with_model", false)
                            newConf.put("params", JSONObject())
                        })
                    }
                }
            }
        }
        val gameBooster = profile.optJSONObject("booster_config")
            ?.optJSONObject("params")
            ?.optJSONObject("game_booster")
        gameBooster?.optJSONObject("dynamic_fps_global")?.let { o -> handleDynamicFps(o, profileRule) }
        val boosterConfig = gameBooster?.optJSONObject("booster_config")
        val overrideConfig = boosterConfig?.optJSONArray("ovrride_config")
        if (overrideConfig != null){
            if (profileRule == JoyoseProfileRule.RM_APP_DFPS || profileRule == JoyoseProfileRule.MOD_APP_DFPS) {
                for (i in 0 until overrideConfig.length()) {
                    overrideConfig.optJSONObject(i)?.let { o -> handleDynamicFps(o, profileRule) }
                }
            } else if (profileRule == JoyoseProfileRule.RM_APP_LIST) {
                boosterConfig.put("ovrride_config", JSONArray())
            }
            XposedBridge.log("[$LOG_TAG] cloud profile rule processed: ${overrideConfig.length()}")
        }
        return profile
    }

    private fun handleDynamicFps(o: JSONObject, profileRule: JoyoseProfileRule) {
        val iterator = o.keys()
        while (iterator.hasNext()) {
            val key = iterator.next()
            val value = o.optString(key)
            if (
                "dynamic.+fps".toRegex(RegexOption.IGNORE_CASE).containsMatchIn(key) &&
                "\\d+:\\d+".toRegex().containsMatchIn(value)
            ) {
                if (profileRule == JoyoseProfileRule.MOD_APP_DFPS) {
                    o.putOpt(key, o.optString(key).split(";").map { rule ->
                        return@map rule.replace(":(\\d+)".toRegex(RegexOption.MULTILINE), ":999")
                    }.joinToString(";"))
                } else {
                    iterator.remove()
                }
            }
        }
    }
}
