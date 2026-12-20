package com.maplesu.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class YuyuSpark(
    val x: Float, val phase: Float, val speed: Float,
    val swaySpeed: Float, val swayAmp: Float, val twinkleSpeed: Float,
    val size: Float, val gold: Boolean,
)

/**
 * yuyu 星火上升背景：红色/金色五角星火星从画面下方慢慢上浮，
 * 轻微闪烁、左右轻摆（不用枫叶形状、不用重力下落、不用巨魔雨）。
 * 数量 / 速度 / 大小读取自「外观工坊」的 YuyuTune。
 */
@Composable
fun YuyuSparksOverlay(modifier: Modifier = Modifier) {
    val count = com.maplesu.core.ui.screen.yuyu.YuyuTune.starCount.value.coerceIn(4, 120)
    val speed = com.maplesu.core.ui.screen.yuyu.YuyuTune.starSpeed.value
    val sizeScale = com.maplesu.core.ui.screen.yuyu.YuyuTune.starSize.value
    val sparks = remember(count) {
        val r = Random(count * 31 + 7)
        List(count) {
            YuyuSpark(
                x = r.nextFloat(),
                phase = r.nextFloat() * 6.28f,
                speed = 0.03f + r.nextFloat() * 0.05f,
                swaySpeed = 0.4f + r.nextFloat() * 0.9f,
                swayAmp = 0.012f + r.nextFloat() * 0.03f,
                twinkleSpeed = 1.2f + r.nextFloat() * 2.4f,
                size = 6f + r.nextFloat() * 10f,
                gold = r.nextFloat() < 0.45f,
            )
        }
    }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) time += (now - last) / 1_000_000_000f
                last = now
            }
        }
    }
    val star = remember {
        Path().apply {
            for (i in 0 until 10) {
                val ang = (-PI / 2 + i * PI / 5).toFloat()
                val r = if (i % 2 == 0) 1f else 0.42f
                val px = r * cos(ang)
                val py = r * sin(ang)
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        for (s in sparks) {
            val cycle = ((s.phase / 6.28f) + (time * s.speed * speed)) % 1f
            val y = h * (1f - cycle)
            val x = w * s.x + sin(time * s.swaySpeed + s.phase) * w * s.swayAmp
            val tw = 0.35f + 0.65f * abs(sin(time * s.twinkleSpeed + s.phase))
            val r = (s.size * sizeScale).coerceAtLeast(2f)
            val color = if (s.gold) Color(0xFFFFD54F) else Color(0xFFE53935)
            val fade = sin(PI.toFloat() * cycle).coerceIn(0f, 1f)
            val alpha = (tw * (0.25f + 0.75f * fade)).coerceIn(0f, 1f)
            translate(x, y) {
                scale(r, r, pivot = Offset.Zero) {
                    drawPath(star, color.copy(alpha = alpha))
                }
            }
        }
    }
}
