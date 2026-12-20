package com.maplesu.core.ui.screen.yuyu
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maplesu.core.ui.screen.home.SystemInfo

/**
 * yuyu 首页 · 设备档案（替代原版 MapleSU 的 InfoCard 纵向信息卡列表）。
 * 把 管理器版本 / 内核 / 机型 / SELinux / Seccomp / 指纹 合并成一个区域：
 * 2 列网格 + 底部通栏指纹条，红黑金三色海报风。
 */
@Composable
fun YuyuHomeDeck(systemInfo: SystemInfo, modifier: Modifier = Modifier) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
    val gold = Color(0xFFFFD54F)
    val cream = Color(0xFFFFF3E0)
    val selinux = when {
        systemInfo.selinuxStatus.equals("Enforcing", ignoreCase = true) -> "强制执行"
        systemInfo.selinuxStatus.equals("Permissive", ignoreCase = true) -> "宽容模式"
        systemInfo.selinuxStatus.equals("Disabled", ignoreCase = true) -> "已禁用"
        systemInfo.selinuxStatus.isBlank() -> "未知"
        else -> systemInfo.selinuxStatus
    }
    val selinuxOk = systemInfo.selinuxStatus.equals("Enforcing", ignoreCase = true)
    val seccomp = when (systemInfo.seccompStatus) {
        -1 -> "不支持"
        0 -> "已关闭"
        1 -> "严格"
        2 -> "过滤模式"
        else -> "未知"
    }
    Column(
        modifier = modifier
            .graphicsLayer {
                alpha = appear.value
                scaleX = 1.03f - 0.03f * appear.value
                scaleY = 1.03f - 0.03f * appear.value
                translationY = (1f - appear.value) * 6.dp.toPx()
            }
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2E0A0A), Color(0xFF150303), Color(0xFF0E0202))))
            .border(1.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("★", color = gold, fontSize = 17.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(6.dp))
            Text("yuyu 设备档案", color = gold, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            if (YuyuDemo.FORCE_INSTALLED) {
                Text("演示模式 · 仅 UI 预览", color = Color(0xFFFF8A80), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
            }
            Text("yuyu 主控 · 设备信息", color = cream.copy(alpha = 0.55f), fontSize = 10.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeckCell("管理器版本", systemInfo.managerVersion, Modifier.weight(1f), gold, cream)
            DeckCell("设备型号", systemInfo.deviceModel, Modifier.weight(1f), gold, cream)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeckCell("内核版本", systemInfo.kernelVersion, Modifier.weight(1.35f), gold, cream, mono = true, maxLines = 2)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DeckChip("SELinux", selinux, selinuxOk, Modifier.weight(1f), gold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DeckChip("Seccomp", seccomp, true, Modifier.weight(1f), gold)
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x33FFD54F))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text("系统指纹", color = gold.copy(alpha = 0.9f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                systemInfo.fingerprint.ifBlank { "未知" },
                color = cream.copy(alpha = 0.85f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 14.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DeckCell(
    label: String,
    value: String,
    modifier: Modifier,
    gold: Color,
    cream: Color,
    mono: Boolean = false,
    maxLines: Int = 2,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x26FFFFFF))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = gold.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(
            value.ifBlank { "未知" },
            color = cream,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DeckChip(
    label: String,
    value: String,
    ok: Boolean,
    modifier: Modifier,
    gold: Color,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (ok) Color(0x2E00E676) else Color(0x33FF5252))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(label, color = gold.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(
            value,
            color = if (ok) Color(0xFFB9F6CA) else Color(0xFFFF8A80),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
