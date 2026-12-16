package com.kernel.hyperperfsaver

import android.app.Application
import android.util.Log
import androidx.annotation.Keep
import com.kernel.hyperperfsaver.Constants.LOG_TAG

class MainApplication: Application() {
    companion object {
        lateinit var application: MainApplication
        @Keep
        fun getActiveXposedVersion(): Int {
            Log.d(LOG_TAG, "Xposed framework is inactive.")
            return -1
        }
    }

    init {
        application = this
    }

    override fun onCreate() {
        super.onCreate()
        Configuration.init()
    }
}