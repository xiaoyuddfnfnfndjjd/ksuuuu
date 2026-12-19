package com.maplesu.core.ui.screen.yuyu

import java.io.File

/** yuyu 守护引擎：环境自检打分 + 一键过环境 + 终端命令 */
object YuyuGuard {
    data class Item(val name: String, val ok: Boolean, val weight: Int, val detail: String)

    fun check(): Pair<Int, List<Item>> {
        if (YuyuDemo.FORCE_INSTALLED) return 100 to listOf(
            Item("Root 权限", true, 25, "uid=0（演示数据）"),
            Item("主模块 yuyu_hide", true, 20, "已安装并启用（演示数据）"),
            Item("检测器就绪", true, 10, "已安装（演示数据）"),
            Item("SELinux 强制模式", true, 15, "Enforcing（演示数据）"),
            Item("隐藏脚本就绪", true, 10, "就绪（演示数据）"),
            Item("清理脚本就绪", true, 5, "就绪（演示数据）"),
            Item("WebUI 面板", true, 10, "就绪（演示数据）"),
        )
        val modDir = YuyuBuiltin.moduleDir
        val items = ArrayList<Item>()

        val idu = Shell.run("id -u").trim()
        val root = idu == "0"
        items += Item("Root 权限", root, 25, if (root) "uid=0" else "uid=" + idu.ifEmpty { "未知" })

        val installed = File("$modDir/module.prop").exists()
        items += Item("主模块已部署", installed, 15, if (installed) modDir else "未找到 module.prop")

        val enabled = installed && !File("$modDir/disable").exists()
        items += Item("模块已启用", enabled, 10, if (enabled) "无 disable 标记" else "存在 disable 或未安装")

        val web = File("$modDir/webroot/index.html").exists()
        items += Item("WebUI 面板", web, 10, if (web) "index.html 就绪" else "缺少 webroot/index.html")

        val det = YuyuBuiltin.isDetectorInstalled()
        items += Item("检测器就绪", det, 10, if (det) YuyuBuiltin.DETECT_PKG else "未安装检测器")

        val se = Shell.run("getenforce").trim()
        val seOk = se.equals("Enforcing", ignoreCase = true)
        items += Item("SELinux 强制模式", seOk, 15, se.ifEmpty { "无法读取" })

        val hide = File("$modDir/core/functions/hide/yuyu_hide_ctl.sh").exists()
        items += Item("隐藏脚本就绪", hide, 10, if (hide) "yuyu_hide_ctl.sh" else "缺失")

        val clean = File("$modDir/core/functions/cleaner/yuyu_clean.sh").exists()
        items += Item("清理脚本就绪", clean, 5, if (clean) "yuyu_clean.sh" else "缺失")

        val total = items.sumOf { if (it.ok) it.weight else 0 }
        return total to items
    }

    /** 一键过环境：清掉 disable、修权限，再调用模块自带的 action.sh */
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
        score >= 40 -> "一般 · 建议一键过环境"
        else -> "待守护 · 请先完成部署"
    }
}
