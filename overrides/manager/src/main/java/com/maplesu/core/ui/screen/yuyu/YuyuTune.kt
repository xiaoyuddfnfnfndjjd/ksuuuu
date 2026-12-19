package com.maplesu.core.ui.screen.yuyu

import android.content.Context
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * yuyu 外观工坊：全局“红星飘落”的实时参数（数量 / 速度 / 大小 / 倾斜）。
 * 存储于 shared_prefs `yuyu_ui` 的 tune_* 键；SnowfallOverlay 直接读取这里的状态，
 * 在 App 任意页面立即生效，无需重启。
 */
object YuyuTune {
    const val PREFS = "yuyu_ui"
    val loaded = mutableStateOf(false)
    val starCount = mutableStateOf(38)
    val starSpeed = mutableStateOf(1f)
    val starSize = mutableStateOf(1f)
    val starTilt = mutableStateOf(true)

    fun load(context: Context) {
        if (loaded.value) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        starCount.value = p.getInt("tune_star_count", 38).coerceIn(0, 120)
        starSpeed.value = p.getFloat("tune_star_speed", 1f).coerceIn(0.2f, 2.5f)
        starSize.value = p.getFloat("tune_star_size", 1f).coerceIn(0.5f, 2.2f)
        starTilt.value = p.getBoolean("tune_star_tilt", true)
        loaded.value = true
    }

    fun persist(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("tune_star_count", starCount.value)
            .putFloat("tune_star_speed", starSpeed.value)
            .putFloat("tune_star_size", starSize.value)
            .putBoolean("tune_star_tilt", starTilt.value)
            .apply()
    }

    fun reset(context: Context) {
        starCount.value = 38
        starSpeed.value = 1f
        starSize.value = 1f
        starTilt.value = true
        persist(context)
    }
}

private val LAB_GOLD = Color(0xFFFFD54F)
private val LAB_CREAM = Color(0xFFFFF3E0)
private val LAB_INK = Color(0xFF2A0000)

@Composable
fun YuyuLabScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffectOnce { YuyuTune.load(context) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LabButton("← 返回", Modifier.width(96.dp)) { onBack() }
            Spacer(Modifier.width(12.dp))
            Text("外观工坊", color = LAB_GOLD, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Text("红星飘落 · 实时调节（全局页面生效，立即保存）", color = LAB_CREAM.copy(alpha = 0.75f), fontSize = 12.sp)

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x33000000))
                .border(1.dp, LAB_GOLD.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LabLabel("红星数量：${YuyuTune.starCount.value} 颗")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (n in listOf(12, 24, 38, 56, 80)) {
                    LabChip(
                        text = n.toString(),
                        selected = YuyuTune.starCount.value == n,
                        modifier = Modifier.weight(1f),
                    ) {
                        YuyuTune.starCount.value = n
                        YuyuTune.persist(context)
                    }
                }
            }

            LabLabel("下落速度：${YuyuTune.starSpeed.value}x")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (v in listOf(0.5f, 1f, 1.5f, 2f)) {
                    LabChip(
                        text = "${v}x",
                        selected = YuyuTune.starSpeed.value == v,
                        modifier = Modifier.weight(1f),
                    ) {
                        YuyuTune.starSpeed.value = v
                        YuyuTune.persist(context)
                    }
                }
            }

            LabLabel("红星大小：${YuyuTune.starSize.value}x")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (v in listOf(0.7f, 1f, 1.3f, 1.7f)) {
                    LabChip(
                        text = "${v}x",
                        selected = YuyuTune.starSize.value == v,
                        modifier = Modifier.weight(1f),
                    ) {
                        YuyuTune.starSize.value = v
                        YuyuTune.persist(context)
                    }
                }
            }

            LabLabel("重力倾斜感应")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabChip(
                    text = if (YuyuTune.starTilt.value) "已开启 · 跟随重力" else "已关闭 · 直线下落",
                    selected = true,
                    modifier = Modifier.weight(1f),
                ) {
                    YuyuTune.starTilt.value = !YuyuTune.starTilt.value
                    YuyuTune.persist(context)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabButton("恢复默认", Modifier.weight(1f)) { YuyuTune.reset(context) }
        }
        Text(
            "提示：主模块页的配色/星标在「自定义外观」调，整个管理器的主题色/明暗/皮肤在「全局 UI 管理」调。",
            color = LAB_CREAM.copy(alpha = 0.6f),
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun LaunchedEffectOnce(block: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { block() }
}

@Composable
private fun LabLabel(text: String) {
    Text(text, color = LAB_GOLD, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun LabChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) LAB_GOLD else Color(0x22FFFFFF))
            .border(1.dp, if (selected) LAB_GOLD else LAB_GOLD.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) LAB_INK else LAB_CREAM,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun LabButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x22FFFFFF))
            .border(1.dp, LAB_GOLD.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = LAB_CREAM, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
