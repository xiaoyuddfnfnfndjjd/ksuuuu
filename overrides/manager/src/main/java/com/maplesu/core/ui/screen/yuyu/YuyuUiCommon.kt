package com.maplesu.core.ui.screen.yuyu

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 安装/刷入页顶部的「镜像工坊」横幅（两套皮肤共用）。 */
@Composable
fun YuyuInstallHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF6E0808), Color(0xFFB01515))))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("★", color = Color(0xFFFFD54F), fontSize = 20.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(8.dp))
            Text("阿良守护引擎 · 镜像工坊", color = Color(0xFFFFF3E0), fontSize = 16.sp, fontWeight = FontWeight.Black)
        }
        Text("修补即正义 · 刷入即新生", color = Color(0xFFFFD54F), fontSize = 12.sp)
        Text(
            "修补产物统一以「阿良-patched-」前缀命名",
            color = Color(0xFFFFF3E0).copy(alpha = 0.75f),
            fontSize = 11.sp,
        )
    }
}

/**
 * yuyu 品牌横幅 —— 替换原 MapleSU 枫叶 Banner（公告弹窗 / 品牌对话框顶部）。
 * 红色海报风：深红到正红渐变 + 金色五角星 + yuyu 字标。
 */
@Composable
fun YuyuBrandBanner(modifier: Modifier = Modifier, soft: Boolean = true) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF6E0808), Color(0xFFB01515), Color(0xFF8A0F0F))))
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("★", color = Color(0xFFFFD54F), fontSize = 30.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "yuyu 公告",
                color = Color(0xFFFFF3E0),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "阿良出品 · 官方通知",
                color = Color(0xFFFFD54F),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
        }
    }
}
