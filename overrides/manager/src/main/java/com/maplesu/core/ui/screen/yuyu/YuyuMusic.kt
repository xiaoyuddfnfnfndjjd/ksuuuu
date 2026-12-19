package com.maplesu.core.ui.screen.yuyu

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

/** 极简旋律合成器：不依赖任何音频文件，用 AudioTrack 生成音调。 */
object YuyuMusic {
    data class Song(val title: String, val desc: String, val bpm: Int, val notes: IntArray)

    // notes: [freqHz, 时长ms, freqHz, 时长ms, ...]，0 = 休止
    val songs = listOf(
        Song("东方红（节选）", "5 5 6 2 · 1 6 5 2", 92, intArrayOf(
            784, 400, 784, 400, 880, 400, 1175, 600,
            1046, 900, 880, 400, 784, 400, 1175, 600,
            784, 600, 1046, 400, 880, 400, 784, 400, 659, 900,
        )),
        Song("国际歌（节选）", "起来，饥寒交迫的奴隶", 100, intArrayOf(
            392, 500, 392, 500, 523, 500, 659, 500,
            587, 900, 523, 500, 494, 500, 392, 500,
            440, 500, 494, 500, 523, 500, 523, 500,
            440, 900,
        )),
        Song("星星点灯（童谣节选）", "一闪一闪亮晶晶", 110, intArrayOf(
            523, 400, 523, 400, 784, 400, 784, 400,
            880, 400, 880, 400, 784, 700,
            659, 400, 659, 400, 587, 400, 587, 400,
            523, 700,
        )),
    )

    @Volatile var playingSong: String? = null
    @Volatile private var stopFlag = false
    private var thread: Thread? = null

    fun isPlaying(title: String): Boolean = playingSong == title

    fun play(song: Song) {
        stop()
        stopFlag = false
        playingSong = song.title
        thread = Thread {
            val sr = 22050
            val buf = ShortArray(sr / 20)
            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sr)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buf.size * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.play()
                var i = 0
                while (i + 1 < song.notes.size && !stopFlag) {
                    val freq = song.notes[i]
                    val ms = song.notes[i + 1]
                    val n = (sr * ms / 1000).coerceAtLeast(1)
                    for (j in 0 until n) {
                        if (stopFlag) break
                        val t = j.toDouble() / sr
                        val v = if (freq <= 0) 0.0 else sin(2.0 * PI * freq * t) * 0.5
                        buf[j % buf.size] = (v * Short.MAX_VALUE).toInt().toShort()
                        if (j % buf.size == buf.size - 1) track.write(buf, 0, buf.size)
                    }
                    i += 2
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
                playingSong = null
            }
        }.apply { start() }
    }

    fun stop() {
        stopFlag = true
        runCatching { thread?.join(300) }
        thread = null
        runCatching { cloud?.stop() }
        runCatching { cloud?.release() }
        cloud = null
        playingSong = null
    }

    private var cloud: android.media.MediaPlayer? = null

    /** 云端听歌：直接播放 http/https 音频直链（mp3 / m4a 等）。 */
    fun playCloud(url: String): String {
        if (url.isBlank()) return "请输入音频直链 URL"
        stop()
        return try {
            val mp = android.media.MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(url)
            mp.setOnPreparedListener { playingSong = "云端音乐" }
            mp.setOnCompletionListener { playingSong = null; runCatching { it.release() } }
            mp.setOnErrorListener { _, _, _ -> playingSong = null; true }
            mp.prepareAsync()
            cloud = mp
            playingSong = "云端音乐"
            ""
        } catch (t: Throwable) {
            "播放失败：${t.message ?: t.javaClass.simpleName}"
        }
    }
}

/** 音乐播放页（内置旋律，无外部资源）。 */
@Composable
fun YuyuMusicScreen(onBack: () -> Unit) {
    var now by remember { mutableStateOf(YuyuMusic.playingSong) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .height(44.dp)
                    .width(96.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x22FFFFFF))
                    .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable {
                        YuyuMusic.stop()
                        now = null
                        onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("← 返回", color = Color(0xFFFFF3E0), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(Modifier.width(12.dp))
            Text("音乐播放", color = Color(0xFFFFD54F), fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Text("内置旋律 · 点击即可播放，不读取任何文件", color = Color(0xFFFFF3E0).copy(alpha = 0.75f), fontSize = 12.sp)
        var cloudUrl by remember { mutableStateOf("") }
        var cloudMsg by remember { mutableStateOf("") }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x33000000))
                .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("云端听歌 · 音频直链", color = Color(0xFFFFD54F), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            androidx.compose.material3.OutlinedTextField(
                value = cloudUrl,
                onValueChange = { cloudUrl = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("https://.../song.mp3") },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFFFD54F))
                        .clickable {
                            cloudMsg = YuyuMusic.playCloud(cloudUrl.trim())
                            now = YuyuMusic.playingSong
                        },
                    contentAlignment = Alignment.Center,
                ) { Text("播放链接", color = Color(0xFF2A0000), fontWeight = FontWeight.Black, fontSize = 13.sp) }
                Box(
                    Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0x22FFFFFF))
                        .clickable { YuyuMusic.stop(); now = null }
                        .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text("停止", color = Color(0xFFFFF3E0), fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            }
            if (cloudMsg.isNotBlank()) Text(cloudMsg, color = Color(0xFFFF8A80), fontSize = 11.sp)
        }
        for (song in YuyuMusic.songs) {
            val playing = YuyuMusic.isPlaying(song.title)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0x33B01515), Color(0x33000000))))
                    .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable {
                        if (playing) {
                            YuyuMusic.stop()
                        } else {
                            YuyuMusic.play(song)
                        }
                        now = YuyuMusic.playingSong
                    }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (playing) "♪ 播放中" else "▶", color = Color(0xFFFFD54F), fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(10.dp))
                    Text(song.title, color = Color(0xFFFFF3E0), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }
                Text(song.desc, color = Color(0xFFFFF3E0).copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFB01515))
                .clickable {
                    YuyuMusic.stop()
                    now = null
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("停止播放", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
    }
}
