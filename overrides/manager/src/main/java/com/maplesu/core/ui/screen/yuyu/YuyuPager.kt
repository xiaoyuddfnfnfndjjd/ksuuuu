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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
    "Root / SU 痕迹" to listOf("su", "root", "magisk", "ksu", "守护", "挂载", "mount"),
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

/** 声明与致谢页 */
@Composable
private fun DeclarationScreen(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PosterButton(text = "← 返回", modifier = Modifier.width(96.dp)) { onBack() }
            Spacer(Modifier.width(12.dp))
            Text("声明与致谢", color = GOLD, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x33000000))
                .border(1.dp, GOLD.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("关于本项目", color = GOLD, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "本软件由 阿良 基于开源项目 MapleSU（作者 MapleAutumn，仓库 FengQiuFQ/MapleSU）二次修改与定制：" +
                    "重新设计了界面风格，内置了 yuyu守护引擎 主模块与检测器，补充了开机自动部署、环境守护评分、终端管理器与环境检测速查等功能。",
                color = CREAM, fontSize = 13.sp, lineHeight = 20.sp
            )
            Text(
                "在此向原作者 MapleAutumn 以及 MapleSU、KernelSU（weishu）、KernelPatch、Magisk 等全部上游开源作者致以诚挚的感谢。" +
                    "本版本沿用并保留原项目及其上游组件的开源许可与署名。",
                color = CREAM, fontSize = 13.sp, lineHeight = 20.sp
            )
            Text("修改者与维护", color = GOLD, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "作者圈名：阿良｜TG 频道：@yuyuxm66\n" +
                    "二次修改范围：界面风格与品牌、主模块页、内置模块与检测器打包、开机自动部署逻辑、环境守护评分、终端管理器、云端公告与环境检测速查资料。",
                color = CREAM, fontSize = 13.sp, lineHeight = 20.sp
            )
            Text("使用声明", color = GOLD, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "1. 本软件仅供个人学习、研究与技术交流使用，请勿用于商业用途或任何违法用途。\n" +
                    "2. 修改、刷机、Root 存在风险，请自行评估并承担相应后果。\n" +
                    "3. 原项目版权归原作者所有；本版本对源码的修改部分由 阿良 负责。\n" +
                    "4. 若原项目作者认为本二次修改存在不妥，可联系修改者处理。",
                color = CREAM, fontSize = 13.sp, lineHeight = 20.sp
            )
        }
        Text(
            "感谢所有开源贡献者",
            color = GOLD.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** 云端公告配置页 */
@Composable
private fun NoticeConfigScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var url by remember { mutableStateOf(YuyuNotice.url(context).orEmpty()) }
    var msg by remember { mutableStateOf("") }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PosterButton(text = "← 返回", modifier = Modifier.width(96.dp)) { onBack() }
            Spacer(Modifier.width(12.dp))
            Text("云端公告", color = GOLD, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Text(
            "把公告内容放到任意直链（推荐 GitHub Gist 的 Raw 链接、对象存储、图床文本），支持纯文本，或 JSON：{\"body\":\"公告内容\"}。保存后每次打开 App 都会拉取并弹出。",
            color = CREAM.copy(alpha = 0.8f), fontSize = 12.sp, lineHeight = 18.sp
        )
        androidx.compose.material3.OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("公告直链 URL") },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PosterButton(text = "保存并生效", primary = true, modifier = Modifier.weight(1f)) {
                YuyuNotice.setUrl(context, url.ifBlank { null })
                YuyuNotice.refresh(context)
                msg = YuyuNotice.error.value ?: if (YuyuNotice.hasContent) "已保存，公告已拉取" else "已保存（内容为空）"
            }
            PosterButton(text = "清除公告", modifier = Modifier.weight(1f)) {
                YuyuNotice.setUrl(context, null)
                YuyuNotice.text.value = null
                url = ""
                msg = "已清除"
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x33000000))
                .border(1.dp, GOLD.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("当前公告预览", color = GOLD, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                YuyuNotice.text.value ?: "（暂无公告内容）",
                color = CREAM, fontSize = 12.sp, lineHeight = 18.sp
            )
            if (msg.isNotBlank()) Text(msg, color = GOLD.copy(alpha = 0.85f), fontSize = 11.sp)
        }
    }
}

/** 全局 UI 管理页（主题色 / 明暗 / 皮肤） */
@Composable
private fun GlobalUiScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { com.maplesu.core.data.repository.SettingsRepositoryImpl() }
    var currentColor by remember { mutableStateOf(repo.keyColor) }
    var currentMode by remember { mutableStateOf(repo.themeMode) }
    var currentSkin by remember { mutableStateOf(repo.uiMode) }
    val presets = listOf(
        "红色经典" to 0xFFB01515.toInt(),
        "鎏金" to 0xFFFFC107.toInt(),
        "墨青" to 0xFF455A64.toInt(),
        "竹绿" to 0xFF2E7D32.toInt(),
        "靛蓝" to 0xFF1565C0.toInt(),
        "暗紫" to 0xFF6A1B9A.toInt(),
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PosterButton(text = "← 返回", modifier = Modifier.width(96.dp)) { onBack() }
            Spacer(Modifier.width(12.dp))
            Text("全局 UI 管理", color = GOLD, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Text("这里调整的是整个管理器的外观（所有页面），立即生效。", color = CREAM.copy(alpha = 0.75f), fontSize = 12.sp)

        Text("主色调", color = GOLD, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        for ((name, color) in presets) {
            val chosen = currentColor == color
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (chosen) Color(0x55FFFFFF) else Color(0x33000000))
                    .border(if (chosen) 2.dp else 1.dp, Color(color), RoundedCornerShape(12.dp))
                    .clickable {
                        repo.keyColor = color
                        currentColor = color
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.height(28.dp).width(44.dp).clip(RoundedCornerShape(6.dp)).background(Color(color)))
                Spacer(Modifier.width(12.dp))
                Text(name, color = CREAM, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (chosen) Text("已选", color = Color(color), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text("明暗模式", color = GOLD, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        val modes = listOf("跟随系统" to 0, "浅色" to 1, "深色" to 2, "纯黑 AMOLED" to 6)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((label, value) in modes) {
                PosterButton(
                    text = label,
                    primary = currentMode == value,
                    modifier = Modifier.weight(1f)
                ) {
                    repo.themeMode = value
                    currentMode = value
                }
            }
        }

        Text("界面皮肤", color = GOLD, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PosterButton(text = "Material 现代风", primary = currentSkin == "material", modifier = Modifier.weight(1f)) {
                repo.uiMode = "material"
                currentSkin = "material"
            }
            PosterButton(text = "Miuix 圆润风", primary = currentSkin == "miuix", modifier = Modifier.weight(1f)) {
                repo.uiMode = "miuix"
                currentSkin = "miuix"
            }
        }
        Text("主题设置将自动保存并立即生效", color = CREAM.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}

private data class YuyuThemePreset(val key: String, val label: String, val top: Long, val bottom: Long, val accent: Long)

private val YUYU_PRESETS = listOf(
    YuyuThemePreset("red", "红色经典", 0xFF6E0808, 0xFFB01515, 0xFFFFD54F),
    YuyuThemePreset("gold", "暗金", 0xFF2B1A00, 0xFF7A4F00, 0xFFFFD54F),
    YuyuThemePreset("ink", "曜石黑", 0xFF0E0E0E, 0xFF2A2A2A, 0xFFE53935),
    YuyuThemePreset("jade", "竹青", 0xFF0B2E1F, 0xFF1B5E20, 0xFFFFD54F),
    YuyuThemePreset("azure", "靛蓝", 0xFF0A1F3D, 0xFF0D47A1, 0xFFFFD54F),
)

private object YuyuUi {
    val gradTop = mutableStateOf(Color(0xFF6E0808))
    val gradBottom = mutableStateOf(Color(0xFFB01515))
    val accent = mutableStateOf(Color(0xFFFFD54F))
    val showStar = mutableStateOf(true)
    val compact = mutableStateOf(false)
    var themeKey: String = "red"

    fun apply(key: String) {
        val p = YUYU_PRESETS.firstOrNull { it.key == key } ?: YUYU_PRESETS[0]
        themeKey = p.key
        gradTop.value = Color(p.top)
        gradBottom.value = Color(p.bottom)
        accent.value = Color(p.accent)
    }

    fun load(context: Context) {
        val sp = context.getSharedPreferences("yuyu_ui", Context.MODE_PRIVATE)
        apply(sp.getString("theme", "red") ?: "red")
        showStar.value = sp.getBoolean("star", true)
        compact.value = sp.getBoolean("compact", false)
    }

    fun persist(context: Context) {
        val sp = context.getSharedPreferences("yuyu_ui", Context.MODE_PRIVATE)
        sp.edit().putString("theme", themeKey).putBoolean("star", showStar.value).putBoolean("compact", compact.value).apply()
    }
}

@Composable
private fun CustomUiScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PosterButton(text = "← 返回", modifier = Modifier.width(96.dp)) { onBack() }
            Spacer(Modifier.width(12.dp))
            Text("自定义外观", color = YuyuUi.accent.value, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Text("选中立即生效并自动保存，返回即可看效果", color = CREAM.copy(alpha = 0.75f), fontSize = 12.sp)

        Text("主题配色", color = YuyuUi.accent.value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        for (p in YUYU_PRESETS) {
            val chosen = YuyuUi.themeKey == p.key
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (chosen) Color(0x55FFFFFF) else Color(0x33000000))
                    .border(if (chosen) 2.dp else 1.dp, Color(p.accent), RoundedCornerShape(12.dp))
                    .clickable {
                        YuyuUi.apply(p.key)
                        YuyuUi.persist(context)
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .height(30.dp)
                        .width(46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.horizontalGradient(listOf(Color(p.top), Color(p.bottom), Color(p.accent))))
                )
                Spacer(Modifier.width(12.dp))
                Text(p.label, color = CREAM, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(if (chosen) "已选" else "选择", color = Color(p.accent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text("显示选项", color = YuyuUi.accent.value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PosterButton(text = if (YuyuUi.showStar.value) "顶部星标：开" else "顶部星标：关", modifier = Modifier.weight(1f)) {
                YuyuUi.showStar.value = !YuyuUi.showStar.value
                YuyuUi.persist(context)
            }
            PosterButton(text = "恢复默认", modifier = Modifier.weight(1f)) {
                YuyuUi.apply("red")
                YuyuUi.showStar.value = true
                YuyuUi.compact.value = false
                YuyuUi.persist(context)
            }
        }
        Text("说明：本页只作用于「主模块」页；整个管理器的配色在「全局 UI 管理」里调。", color = CREAM.copy(alpha = 0.65f), fontSize = 11.sp, lineHeight = 16.sp)
    }
}

/**
 * yuyu 主模块页 —— 底部「主模块」入口。
 * 红色海报风格 + 内置模块零触摸安装 + 检测器入口 + 环境守护评分 + 终端管理器 +
 * 82 条修复方案速查 + 声明与致谢 + 自定义外观 + 全局 UI 管理 + 音乐播放 + 云端公告。
 */
@Composable
fun YuyuPager(bottomPadding: Dp, isCurrentPage: Boolean) {
    val context = LocalContext.current
    val moduleDir = YuyuBuiltin.moduleDir
    var installed by remember { mutableStateOf(YuyuDemo.FORCE_INSTALLED || YuyuBuiltin.isInstalled()) }
    var detector by remember { mutableStateOf(YuyuDemo.FORCE_INSTALLED || YuyuBuiltin.isDetectorInstalled()) }
    var webroot by remember { mutableStateOf(YuyuDemo.FORCE_INSTALLED || File("$moduleDir/webroot/index.html").exists()) }
    var disabled by remember { mutableStateOf(File("$moduleDir/disable").exists()) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    var openGroup by remember { mutableStateOf<String?>(null) }
    var showDeclare by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    var showGlobalUi by remember { mutableStateOf(false) }
    var showMusic by remember { mutableStateOf(false) }
    var showNoticeCfg by remember { mutableStateOf(false) }
    var showLab by remember { mutableStateOf(false) }
    val solutions = remember { loadSolutions(context) }
    LaunchedEffect(Unit) { YuyuUi.load(context) }
    val yTop = YuyuUi.gradTop.value
    val yBottom = YuyuUi.gradBottom.value
    val yAccent = YuyuUi.accent.value
    val yShowStar = YuyuUi.showStar.value

    fun refresh() {
        installed = YuyuDemo.FORCE_INSTALLED || YuyuBuiltin.isInstalled()
        detector = YuyuDemo.FORCE_INSTALLED || YuyuBuiltin.isDetectorInstalled()
        webroot = YuyuDemo.FORCE_INSTALLED || File("$moduleDir/webroot/index.html").exists()
        disabled = File("$moduleDir/disable").exists()
    }

    // 首页/本页显示时自动补齐：模块 + 检测器（root 下静默完成）
    LaunchedEffect(isCurrentPage) {
        if (!YuyuDemo.FORCE_INSTALLED && isCurrentPage && (!installed || !detector) && !busy) {
            busy = true
            msg = withContext(Dispatchers.IO) { YuyuBuiltin.bootstrap(context) }
            refresh()
            busy = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(yTop, yBottom, yTop)))
    ) {
        when {
            showNoticeCfg -> NoticeConfigScreen(onBack = { showNoticeCfg = false })
            showGlobalUi -> GlobalUiScreen(onBack = { showGlobalUi = false })
            showMusic -> YuyuMusicScreen(onBack = { showMusic = false })
            showCustom -> CustomUiScreen(onBack = { showCustom = false })
            showDeclare -> DeclarationScreen(onBack = { showDeclare = false })
            showLab -> YuyuLabScreen(onBack = { showLab = false })
            else -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = bottomPadding + 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (YuyuDemo.FORCE_INSTALLED) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0x33FF5252)).padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("演示模式 · 仅 UI 预览", color = Color(0xFFFF8A80), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                // 顶部海报头
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (yShowStar) Text("★", color = yAccent, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text(
                        "yuyu 主控",
                        color = yAccent,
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
                        Text("yuyu 主控 · 环境与模块管理", color = RED_MAIN, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PosterButton(
                        text = "全局 UI 管理",
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    ) { showGlobalUi = true }
                    PosterButton(
                        text = "音乐播放",
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    ) { showMusic = true }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PosterButton(
                        text = "云端公告",
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    ) { showNoticeCfg = true }
                    PosterButton(
                        text = "声明与致谢",
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    ) { showDeclare = true }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PosterButton(
                        text = "自定义外观",
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    ) { showCustom = true }
                    PosterButton(
                        text = "外观工坊",
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    ) { showLab = true }
                }

                // 环境守护评分
                var score by remember { mutableStateOf(-1) }
                var guardItems by remember { mutableStateOf(listOf<YuyuGuard.Item>()) }
                var termCmd by remember { mutableStateOf("") }
                var termOut by remember { mutableStateOf("") }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, GOLD.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("环境守护评分", color = GOLD, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(if (score < 0) "未检测" else "$score / 100", color = GOLD, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    }
                    if (score >= 0) {
                        Text(YuyuGuard.grade(score), color = CREAM, fontSize = 12.sp)
                        for (gi in guardItems) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (gi.ok) "OK" else "XX", color = if (gi.ok) Color(0xFF7CFC00) else Color(0xFFFF5252), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Text(gi.name + " (" + gi.weight + ")", color = CREAM, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                Text(gi.detail.take(26), color = CREAM.copy(alpha = 0.6f), fontSize = 10.sp)
                            }
                        }
                    } else {
                        Text("点击下方按钮，自动检测当前环境并打分", color = CREAM.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PosterButton(text = "自动检测打分", primary = true, enabled = !busy, modifier = Modifier.weight(1f)) {
                            busy = true
                            BusyRunner.run {
                                val r = YuyuGuard.check()
                                score = r.first
                                guardItems = r.second
                                busy = false
                            }
                        }
                        PosterButton(text = "一键优化环境", enabled = !busy, modifier = Modifier.weight(1f)) {
                            busy = true
                            BusyRunner.run {
                                termOut = YuyuGuard.harden()
                                val r = YuyuGuard.check()
                                score = r.first
                                guardItems = r.second
                                refresh()
                                busy = false
                            }
                        }
                    }
                }

                // 终端管理器
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, GOLD.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("终端管理器", color = GOLD, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    androidx.compose.material3.OutlinedTextField(
                        value = termCmd,
                        onValueChange = { termCmd = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("命令：id / getenforce / ls /data/adb/modules") },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PosterButton(text = "执行", primary = true, enabled = !busy, modifier = Modifier.weight(1f)) {
                            val c = termCmd.ifBlank { "id" }
                            busy = true
                            BusyRunner.run {
                                termOut = YuyuGuard.terminal(c)
                                busy = false
                            }
                        }
                        PosterButton(text = "清空输出", enabled = true, modifier = Modifier.weight(1f)) { termOut = "" }
                    }
                    Text(
                        termOut.ifEmpty { "终端输出会显示在这里" }.take(4000),
                        color = CREAM, fontSize = 11.sp, lineHeight = 16.sp
                    )
                }

                // 修复方案
                Text("环境检测速查 · ${solutions.size} 条", color = GOLD, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
