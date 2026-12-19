import os, re, zipfile, shutil, subprocess

WS = '/storage/emulated/0/MelonCode/1 (2)/dsh_migration/workspace'
MS = WS + '/MapleSU'
MAIN = MS + '/manager/src/main'

# ---------- 1. YuyuPager: insert guard score + terminal ----------
p = MAIN + '/java/com/maplesu/core/ui/screen/yuyu/YuyuPager.kt'
s = open(p, encoding='utf-8').read()
s = s.replace('yuyu 主控', 'yuyu 守护引擎')
anchor = '            // 修复方案'
if 'YuyuGuard' not in s and anchor in s:
    block = '''            var score by remember { mutableStateOf(-1) }
            var guardItems by remember { mutableStateOf(listOf<YuyuGuard.Item>()) }
            var termCmd by remember { mutableStateOf("") }
            var termOut by remember { mutableStateOf("") }

            // 环境守护评分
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
                    PosterButton(text = "一键过环境", enabled = !busy, modifier = Modifier.weight(1f)) {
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

'''
    s = s.replace(anchor, block + anchor)
    open(p, 'w', encoding='utf-8').write(s)
    print('pager patched with guard+terminal:', 'YuyuGuard' in s)
else:
    open(p, 'w', encoding='utf-8').write(s)
    print('pager already patched or anchor missing:', 'YuyuGuard' in s, anchor in s)

# ---------- 2. rename yuyu 主控 -> yuyu 守护引擎 in res ----------
ren = 0
for dirpath, dirs, fs in os.walk(MAIN + '/res'):
    if '/values' not in dirpath:
        continue
    for f in fs:
        if not f.endswith('.xml'):
            continue
        fp = os.path.join(dirpath, f)
        t = open(fp, encoding='utf-8').read()
        t2 = t.replace('yuyu 主控', 'yuyu 守护引擎')
        if t2 != t:
            open(fp, 'w', encoding='utf-8').write(t2)
            ren += 1
print('renamed res files:', ren)

# ---------- 3. rebuild module zip with new name ----------
src_zip = WS + '/yuyu-repo/yuyu_hide.zip'
tmp_zip = '/tmp/yuyu_hide_new.zip'
zin = zipfile.ZipFile(src_zip)
zout = zipfile.ZipFile(tmp_zip, 'w', zipfile.ZIP_DEFLATED)
changed = 0
for item in zin.infolist():
    data = zin.read(item.filename)
    if item.filename.endswith(('.prop', '.html', '.js', '.css', '.sh', '.json', '.md', '.txt')) or 'webroot' in item.filename:
        try:
            t = data.decode('utf-8')
            t2 = t.replace('yuyu 主控', 'yuyu 守护引擎')
            if item.filename == 'module.prop':
                t2 = t2.replace('name=yuyu 主控 | 环境管理', 'name=yuyu 守护引擎 | 环境管理')
            if t2 != t:
                data = t2.encode('utf-8')
                changed += 1
        except UnicodeDecodeError:
            pass
    zi = zipfile.ZipInfo(item.filename, date_time=item.date_time)
    zi.external_attr = item.external_attr
    zi.compress_type = zipfile.ZIP_DEFLATED
    zout.writestr(zi, data)
zout.close()
print('module zip text entries changed:', changed)
shutil.move(tmp_zip, src_zip)
zz = zipfile.ZipFile(src_zip)
print('new module.prop:', zz.read('module.prop').decode()[:200].replace('\n', ' | '))
print('entries', len(zz.namelist()))
