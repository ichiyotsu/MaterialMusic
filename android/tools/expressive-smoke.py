"""Ephemeral Android runner: capture only actual app screen state, no mock artwork or login."""
import subprocess
import time
import xml.etree.ElementTree as ET
import re
import wave
from pathlib import Path

package = "com.ichiyotsu.materialmusic.test.preview"
out = Path("smoke-evidence")
out.mkdir(exist_ok=True)
def adb(*args, check=True):
    return subprocess.run(["adb", *args], check=check, stdout=subprocess.PIPE, stderr=subprocess.STDOUT).stdout
def capture(name):
    (out / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))
    adb("shell", "uiautomator", "dump", "/sdcard/expressive-ui.xml", check=False)
    data = adb("exec-out", "cat", "/sdcard/expressive-ui.xml", check=False)
    if data.startswith(b"<?xml"):
        (out / (name + ".xml")).write_bytes(data)
        return ET.fromstring(data)
    return None
def tap_label(root, *labels):
    if root is None:
        return False
    for item in root.iter("node"):
        if item.get("text") in labels or item.get("content-desc") in labels:
            bounds = list(map(int, re.findall(r"\d+", item.get("bounds", ""))))
            if len(bounds) == 4:
                x = (bounds[0] + bounds[2]) // 2
                y = (bounds[1] + bounds[3]) // 2
                adb("shell", "input", "tap", str(x), str(y))
                time.sleep(3)
                return True
    return False

# Synthetic silence generated on this ephemeral runner is only for real local playback regression.
tone = out / "Expressive-Smoke.wav"
with wave.open(str(tone), "wb") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(22050)
    w.writeframes(b"\0\0" * (22050 * 10))
adb("shell", "mkdir", "-p", "/sdcard/Music")
adb("push", str(tone), "/sdcard/Music/Expressive-Smoke.wav")
adb("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file:///sdcard/Music/Expressive-Smoke.wav", check=False)
adb("shell", "pm", "grant", package, "android.permission.READ_MEDIA_AUDIO", check=False)
adb("logcat", "-c")
adb("shell", "am", "start", "-n", package + "/com.tokimusic.app.MainActivity")
time.sleep(8)
root = capture("01-launch")
tap_label(root, "Skip", "跳过", "スキップ", "略過")
root = capture("02-home")
explore_open = tap_label(root, "Explore", "探索", "エクスプロア")
root = capture("02b-explore")
tap_label(root, "Home", "主页", "首頁", "ホーム")
root = capture("02c-home")
settings_open = tap_label(root, "My", "我的", "マイ")
root = capture("02d-settings")
if settings_open:
    adb("shell", "input", "keyevent", "4")
    time.sleep(2)
root = capture("02e-home-return")
# No fake result: if label is not present, record failure.
library_open = tap_label(root, "Media Library", "媒体库", "媒體庫", "ライブラリ", "Library")
root = capture("03-library")
played = tap_label(root, "Expressive-Smoke", "Expressive-Smoke.wav")
if played:
    time.sleep(2)
adb("shell", "am", "start", "-n", package + "/com.tokimusic.app.MainActivity", "--ez", "open_player", "true")
time.sleep(3)
capture("04-player")
adb("shell", "input", "keyevent", "4")
time.sleep(2)
capture("05-back")
log = adb("logcat", "-d", "-s", "AndroidRuntime:E").decode(errors="replace")
(out / "crash-log.txt").write_text(log)
(out / "smoke-result.txt").write_text(f"package={package}\nprofile=Android 17 Pixel 8 Pro\nexplore_label_tapped={explore_open}\nsettings_label_tapped={settings_open}\nlibrary_label_tapped={library_open}\nsynthetic_track_tapped={played}\n")
print((out / "smoke-result.txt").read_text())
assert "FATAL EXCEPTION" not in log, log
assert library_open, "Native library navigation label not found in captured UI."
