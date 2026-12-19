package com.maplesu.core.ui.screen.yuyu

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** 云端公告：用户自己在云端配置的公告直链，启动时拉取并弹窗。 */
object YuyuNotice {
    const val PREFS = "yuyu_ui"
    const val KEY_URL = "notice_url"

    val text = mutableStateOf<String?>(null)
    val error = mutableStateOf<String?>(null)

    fun url(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_URL, null)

    fun setUrl(context: Context, value: String?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_URL, value).apply()
    }

    val hasContent: Boolean
        get() = !text.value.isNullOrBlank()

    /** 拉取云端公告。支持两种内容：纯文本；或 JSON {"title":"...","body":"..."}。 */
    fun refresh(context: Context) {
        error.value = null
        val u = url(context)
        if (u.isNullOrBlank()) {
            text.value = null
            return
        }
        try {
            val conn = URL(u).openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.setRequestProperty("User-Agent", "yuyu-manager")
            val body = try {
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            text.value = parse(body)
        } catch (t: Throwable) {
            error.value = t.message ?: "网络错误"
        }
    }

    fun parse(body: String): String? {
        val t = body.trim()
        if (t.isEmpty()) return null
        return try {
            val j = JSONObject(t)
            j.optString("body").ifBlank { j.optString("text").ifBlank { t } }
        } catch (_: Throwable) {
            t
        }
    }
}

/** 启动时弹出云端公告（红色海报风，yuyu 公告横幅）。每次启动最多弹一次。 */
@Composable
fun YuyuNoticePopup() {
    val body = YuyuNotice.text.value
    var dismissed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(body) { dismissed = false }
    if (body.isNullOrBlank() || dismissed) return
    Dialog(onDismissRequest = { dismissed = true }) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF6E0808), Color(0xFFB01515))))
                .border(2.dp, Color(0xFFFFD54F), RoundedCornerShape(18.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            YuyuBrandBanner()
            Text(
                body,
                color = Color(0xFFFFF3E0),
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFD54F))
                    .clickable { dismissed = true },
                contentAlignment = Alignment.Center
            ) {
                Text("我知道了", color = Color(0xFF2A0000), fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }
    }
}
