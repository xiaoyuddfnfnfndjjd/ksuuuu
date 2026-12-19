package com.maplesu.core.ui.screen.yuyu

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 开机/升级/重装后自动补齐内置模块与检测器（零触摸） */
class YuyuBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        try {
            val pending = goAsync()
            Thread {
                try {
                    runCatching { YuyuBuiltin.bootstrap(app) }
                } finally {
                    pending.finish()
                }
            }.start()
        } catch (_: Throwable) {
            runCatching { YuyuBuiltin.bootstrap(app) }
        }
    }
}
