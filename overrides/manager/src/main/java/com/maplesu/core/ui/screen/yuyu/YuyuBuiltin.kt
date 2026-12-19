package com.maplesu.core.ui.screen.yuyu

import android.content.Context
import java.io.File

/** 内置模块：把 assets/builtin/yuyu_hide.zip 装进 /data/adb/modules */
object YuyuBuiltin {
    const val MODULE_ID = "yuyu_hide"
    private const val ZIP = "builtin/yuyu_hide.zip"
    val moduleDir = "/data/adb/modules/$MODULE_ID"

    private const val DETECT_ZIP = "builtin/maple_detect.apk"
    const val DETECT_PKG = "com.maple.detect"

    fun isInstalled(): Boolean = File("$moduleDir/module.prop").exists()
    fun isDetectorInstalled(): Boolean = File("/data/data/$DETECT_PKG").exists()

    /** 首次启动：装模块 + 装检测器，全自动 */
    fun bootstrap(context: Context): String {
        val log = StringBuilder()
        if (!isInstalled()) log.append("module=").append(install(context)).append(';')
        if (!isDetectorInstalled()) log.append("detector=").append(installDetector(context)).append(';')
        return log.toString()
    }

    /** assets 里的检测器 APK 装进系统 */
    fun installDetector(context: Context): Boolean {
        if (isDetectorInstalled()) return true
        val tmp = File(context.cacheDir, "maple_detect.apk")
        context.assets.open(DETECT_ZIP).use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
        val r = Shell.run("pm install -r -d '${tmp.absolutePath}' 2>&1")
        tmp.delete()
        return r.contains("Success") || isDetectorInstalled()
    }

    /** 解压到 /data/adb/modules/yuyu_hide（需 root），返回是否成功 */
    fun install(context: Context): Boolean {
        if (isInstalled()) return true
        val tmp = File(context.cacheDir, "yuyu_hide.zip")
        context.assets.open(ZIP).use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
        val cmd = "mkdir -p $moduleDir && cd $moduleDir && " +
            "unzip -o '${tmp.absolutePath}' >/dev/null 2>&1 || " +
            "(command -v busybox >/dev/null && busybox unzip -o '${tmp.absolutePath}' >/dev/null 2>&1); " +
            "chmod -R 755 $moduleDir; ls $moduleDir/module.prop >/dev/null 2>&1 && echo OK"
        val r = Shell.run(cmd)
        tmp.delete()
        return r.contains("OK") || isInstalled()
    }
}

/** 极简 root shell（KernelSU/MapleSU 系管理器自身即以 root 运行） */
object Shell {
    fun run(cmd: String): String = try {
        val p = ProcessBuilder("/system/bin/sh", "-c", cmd)
            .redirectErrorStream(true).start()
        p.inputStream.bufferedReader().readText().also { p.waitFor() }
    } catch (e: Throwable) { "" }
}
