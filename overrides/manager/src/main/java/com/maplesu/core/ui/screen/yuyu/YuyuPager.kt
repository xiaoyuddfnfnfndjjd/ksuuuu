package com.maplesu.core.ui.screen.yuyu

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maplesu.core.ui.screen.module.ShortcutType
import com.maplesu.core.ui.util.module.Shortcut
import com.maplesu.core.ui.webui.WebUIActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

private val RED_DEEP = Color(0xFF6E0808)
private val RED_MAIN = Color(0xFFB01515)
private val GOLD = Color(0xFFFFD54F)
private val CREAM = Color(0xFFFFF3E0)
private val INK = Color(0xFF2A0000)

private data class FixItem(val title: String, val body: String)

private fun loadSolutions(context: Context): List<FixItem> = try {
    val text = context.assets.open("builtin/yuyu_solutions.json").bufferedReader().use { it.readText() }
    val arr = JSONArray(text)
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        FixItem(o.optString("t"), o.optString("s"))
    }
} catch (t: Throwable) {
    emptyList()
}

private val FIX_GROUPS = listOf(
    "SELinux / 域与日志" to listOf("selinux", "sepolicy", "域", "avc"),
    "Root / SU 痕迹" to listOf("su", "root", "magisk", "ksu", "ksu", "守护", "挂载", "mount"),
    "内核 / 驱动探针" to listOf("内核", "kernel", "jit", "kmid", "私有接口", "驱动", "kallsyms"),
    "应用 / 包与权限" to listOf("应用", "包", "权限", "pm ", "app", "pid", "uid"),
    "属性 / 指纹与 TEE" to listOf("属性", "prop", "指纹", "tee", "锁", "密钥", "证书"),
    "伪装模块 / 结构" to listOf("伪装", "模块", "xposed", "zygisk", "riru", "shamiko", "lsp"),
    "版本与误报修正" to listOf("补丁", "误报", "撤销", "版本", "bootstrap", "模拟器", "emulator"),
)

private fun groupOf(title: String): String {
    val t = title.lowercase()
    for ((name, keys) in FIX_GROUPS) {
        for (k in keys) {
            if (t.contains(k)) return name
        }
    }
    return "其他 / 通用排查"
}

/** 红色海报风按钮 */
@Composable
private fun PosterButton(
    text: String,
    primary: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = when {
        !enabled -> Color(0x33FFFFFF)
        primary -> GOLD
        else -> Color(0x22FFFFFF)
    }
    val fg = when {
        !enabled -> Color(0x88FFF3E0)
        primary -> INK
        else -> CREAM
    }
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, if (enabled) GOLD.copy(alpha = if (primary) 1f else 0.6f) else Color(0x33FFFFFF), RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StatusLine(label: String, value: String, ok: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .height(8.dp)
                .width(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (ok) Color(0xFF7CFC00) else Color(0xFFFF5252))
        )
        Spacer(Modifier.width(8.dp))
        Text(label, color = CREAM.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        Text(value, color = if (ok) GOLD else Color(0xFFFF8A80), fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * yuyu 主模块页 —— 底部「主模块」入口。
 * 红色海报风格 + 内置模块零触摸安装 + 检测器入口 + 82 条修复方案速查。
 */
@Composable
fun YuyuPager(bottomPadding: Dp, isCurrentPage: Boolean) {
    val context = LocalContext.current
    val moduleDir = YuyuBuiltin.moduleDir
    var installed by remember { mutableStateOf(YuyuBuiltin.isInstalled()) }
    var detector by remember { mutableStateOf(YuyuBuiltin.isDetectorInstalled()) }
    var webroot by remember { mutableStateOf(File("$moduleDir/webroot/index.html").exists()) }
    var disabled by remember { mutableStateOf(File("$moduleDir/disable").exists()) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    var openGroup by remember { mutableStateOf<String?>(null) }
    val solutions = remember { loadSolutions(context) }

    fun refresh() {
        installed = YuyuBuiltin.isInstalled()
        detector = YuyuBuiltin.isDetectorInstalled()
        webroot = File("$moduleDir/webroot/index.html").exists()
        disabled = File("$moduleDir/disable").exists()
    }

    // 首页/本页显示时自动补齐：模块 + 检测器（root 下静默完成）
    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage && (!installed || !detector) && !busy) {
            busy = true
            msg = withContext(Dispatchers.IO) { YuyuBuiltin.bootstrap(context) }
            refresh()
            busy = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RED_DEEP, RED_MAIN, RED_DEEP)))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = bottomPadding + 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 顶部海报头
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("★", color = GOLD, fontSize = 34.sp, fontWeight = FontWeight.Black)
                Text(
                    "yuyu 主控",
                    color = GOLD,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "环境管理 · 功能控制 · 状态总览",
                    color = CREAM,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CREAM)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text("为人民服务", color = RED_MAIN, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
            }

            // 状态卡
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x33000000))
                    .border(1.dp, GOLD.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("环境状态", color = GOLD, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                StatusLine("主模块 yuyu_hide", if (installed) "已内置安装" else "未安装", installed)
                StatusLine("模块开关", if (disabled) "已停用" else "已启用", !disabled)
                StatusLine("WebUI 面板", if (webroot) "文件就绪" else "缺失", webroot)
                StatusLine("检测器 com.maple.detect", if (detector) "已安装" else "未安装", detector)
                Text(moduleDir, color = CREAM.copy(alpha = 0.55f), fontSize = 11.sp)
                if (msg.isNotBlank()) {
                    Text("本次自动执行：$msg", color = GOLD, fontSize = 11.sp)
                }
            }

            // 操作区
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterButton(
                    text = "打开主模块面板",
                    primary = true,
                    enabled = installed && webroot,
                    modifier = Modifier.weight(1f)
                ) {
                    val intent = Intent(context, WebUIActivity::class.java).apply {
                        data = Shortcut.buildShortcutUri("yuyu_hide", ShortcutType.WebUI)
                    }
                    context.startActivity(intent)
                }
                PosterButton(
                    text = if (busy) "处理中…" else "一键安装/修复",
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) {
                    busy = true
                    BusyRunner.run {
                        msg = YuyuBuiltin.bootstrap(context)
                        refresh()
                        busy = false
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterButton(
                    text = "打开检测器",
                    enabled = true,
                    modifier = Modifier.weight(1f)
                ) {
                    val li = context.packageManager.getLaunchIntentForPackage(YuyuBuiltin.DETECT_PKG)
                    if (li != null) {
                        li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(li)
                    } else {
                        busy = true
                        BusyRunner.run {
                            YuyuBuiltin.installDetector(context)
                            refresh()
                            busy = false
                        }
                    }
                }
                PosterButton(
                    text = "刷新状态",
                    enabled = true,
                    modifier = Modifier.weight(1f)
                ) {
                    busy = true
                    BusyRunner.run { refresh(); busy = false }
                }
            }

            // 修复方案
            Text("检测对抗速查 · ${solutions.size} 条", color = GOLD, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            val grouped = remember(solutions) { solutions.groupBy { groupOf(it.title) } }
            for ((group, items) in grouped.entries.sortedByDescending { it.value.size }) {
                val expanded = openGroup == group
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, GOLD.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { openGroup = if (expanded) null else group }
                        .padding(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(group, color = CREAM, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${items.size} 条 ${if (expanded) "▲" else "▼"}", color = GOLD, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    if (expanded) {
                        Spacer(Modifier.height(8.dp))
                        for (fx in items) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text("· ${fx.title}", color = GOLD, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    fx.body.replace("`", "").take(320),
                                    color = CREAM.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "自力更生 · 艰苦奋斗 · 星星之火，可以燎原",
                color = GOLD.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "全世界无产者，联合起来！",
                color = CREAM.copy(alpha = 0.75f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** 轻量后台执行器：避免在 Compose 点击回调里阻塞主线程 */
private object BusyRunner {
    fun run(block: () -> Unit) {
        Thread {
            try {
                block()
            } catch (_: Throwable) {
            }
        }.start()
    }
}
