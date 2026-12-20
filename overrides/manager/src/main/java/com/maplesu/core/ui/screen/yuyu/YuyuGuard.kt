package com.maplesu.core.ui.screen.yuyu

import java.io.File

/**
 * yuyu 守护引擎：环境安全检测打分（Root / 隐藏痕迹检测）+ 一键优化环境 + 终端命令。
 * 检测项参考环境检测器的判据分组：Root/SU 路径、内核模块特征、SELinux、挂载、Xposed/LSPosed、
 * Zygisk、调试属性、Bootloader/TEE、SU 进程、检测器包等；分数越高表示环境痕迹越少。
 */
object YuyuGuard {
    data class Item(val name: String, val ok: Boolean, val weight: Int, val detail: String)

    private fun sh(cmd: String): String = runCatching { Shell.run(cmd).trim() }.getOrDefault("")

    private fun exists(path: String): Boolean = try { File(path).exists() } catch (_: Throwable) { false }

    fun check(): Pair<Int, List<Item>> {
        if (YuyuDemo.FORCE_INSTALLED) {
            val demo = listOf(
                Item("Root/SU 路径暴露", true, 15, "su 路径未暴露（演示）"),
                Item("内核 KSU 模块特征", true, 15, "未发现 kernelsu 模块（演示）"),
                Item("SELinux 状态", true, 15, "Enforcing（演示）"),
                Item("挂载痕迹", true, 10, "无异常挂载（演示）"),
                Item("Xposed/LSPosed 痕迹", true, 10, "未发现（演示）"),
                Item("Zygisk 痕迹", true, 10, "未发现（演示）"),
                Item("调试属性", true, 10, "ro.debuggable=0（演示）"),
                Item("Bootloader/TEE", true, 5, "verifiedbootstate=green（演示）"),
                Item("SU 进程残留", true, 5, "无 su 进程（演示）"),
                Item("环境检测器", true, 5, "已安装（演示）"),
            )
            return 100 to demo
        }
        val items = ArrayList<Item>()

        // 1) Root / SU 路径暴露
        val suPaths = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su",
            "/data/adb/ksu", "/data/adb/ksud", "/data/adb/magisk",
            "/data/adb/modules", "/data/adb/ap",
        )
        val hitPaths = suPaths.filter { exists(it) }
        items += Item(
            "Root/SU 路径暴露", hitPaths.isEmpty(), 15,
            if (hitPaths.isEmpty()) "su 路径未暴露"
            else hitPaths.joinToString(" ") { it.substringAfterLast('/') },
        )

        // 2) 内核 KSU 模块特征
        val modules = sh("cat /proc/modules 2>/dev/null | grep -iE 'kernelsu|kpatch' | head -2")
        val ksu = modules.isNotBlank() || exists("/sys/module/kernelsu")
        items += Item(
            "内核 KSU 模块特征", !ksu, 15,
            if (!ksu) "未发现 kernelsu 模块" else modules.ifBlank { "/sys/module/kernelsu" }.take(24),
        )

        // 3) SELinux 状态
        val se = sh("getenforce")
        val seOk = se.equals("Enforcing", ignoreCase = true)
        items += Item("SELinux 状态", seOk, 15, se.ifEmpty { "无法读取" })

        // 4) 挂载痕迹
        val mountCount = sh("grep -icE 'magisk|kernelsu|ksu|overlay' /proc/mounts 2>/dev/null").toIntOrNull() ?: 0
        items += Item(
            "挂载痕迹", mountCount == 0, 10,
            if (mountCount == 0) "无异常挂载" else "${mountCount} 条异常挂载",
        )

        // 5) Xposed / LSPosed
        val lsp = exists("/data/adb/lspd") || exists("/system/framework/XposedBridge.jar")
        items += Item("Xposed/LSPosed 痕迹", !lsp, 10, if (!lsp) "未发现" else "发现 lspd 痕迹")

        // 6) Zygisk
        val zyg = exists("/data/adb/modules/zygisksu") || exists("/debug_ramdisk/zygisk") || exists("/data/adb/zygisksu")
        items += Item("Zygisk 痕迹", !zyg, 10, if (!zyg) "未发现" else "发现 zygisk 痕迹")

        // 7) 调试属性
        val dbg = sh("getprop ro.debuggable")
        val secure = sh("getprop ro.secure")
        val dbgOk = dbg == "0" && secure != "0"
        items += Item("调试属性", dbgOk, 10, "debuggable=${dbg.ifEmpty { "?" }} secure=${secure.ifEmpty { "?" }}")

        // 8) Bootloader / TEE 启动状态
        val vb = sh("getprop ro.boot.verifiedbootstate")
        val locked = sh("getprop ro.boot.flash.locked")
        val bootOk = vb.equals("green", ignoreCase = true) && locked == "1"
        items += Item(
            "Bootloader/TEE", bootOk, 5,
            "state=${vb.ifEmpty { "?" }} locked=${locked.ifEmpty { "?" }}",
        )

        // 9) SU 进程残留
        val suProcs = sh("ps -A 2>/dev/null | grep -w su | grep -v grep | wc -l").toIntOrNull() ?: 0
        items += Item("SU 进程残留", suProcs == 0, 5, if (suProcs == 0) "无 su 进程" else "${suProcs} 个 su 进程")

        // 10) 环境检测器
        val det = YuyuBuiltin.isDetectorInstalled()
        items += Item("环境检测器", det, 5, if (det) YuyuBuiltin.DETECT_PKG else "未安装检测器")

        val total = items.sumOf { if (it.ok) it.weight else 0 }
        return total to items
    }

    /** 一键优化环境：清掉 disable、修权限，再调用模块自带的 action.sh */
    fun harden(): String {
        val modDir = YuyuBuiltin.moduleDir
        val sb = StringBuilder()
        sb.append(Shell.run("rm -f $modDir/disable 2>/dev/null; chmod -R 755 $modDir 2>/dev/null; echo done").trim())
        if (File("$modDir/action.sh").exists()) {
            sb.append("\n")
            sb.append(Shell.run("sh $modDir/action.sh 2>&1 | tail -20").trim())
        }
        return sb.toString().trim()
    }

    fun terminal(cmd: String): String = Shell.run(cmd).trim()

    fun grade(score: Int): String = when {
        score >= 90 -> "优秀 · 环境隐藏到位"
        score >= 70 -> "良好 · 还有提升空间"
        score >= 40 -> "一般 · 建议一键优化环境"
        else -> "待守护 · 环境存在明显痕迹"
    }
}
