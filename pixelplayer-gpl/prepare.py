#!/usr/bin/env python3
"""Prepare a pinned GPL-3.0 PixelPlayer derivative; no network or credentials."""
from pathlib import Path
import re
import sys

root=Path(sys.argv[1]).resolve()
pin="b4e30c124f1eea91b57aaea63e9792cf373c795d"
app=root/"app"
src=app/"src/main"
java=src/"java/com/pixel/player"
res=src/"res"
def replace(path, old, new):
    p=root/path
    data=p.read_text()
    if data.count(old)!=1:
        raise ValueError(f"unexpected upstream content: {path}, count={data.count(old)}")
    p.write_text(data.replace(old,new))
assert "GNU GENERAL PUBLIC LICENSE" in (root/"LICENSE").read_text()
assert (root/"THIRD_PARTY_NOTICES.md").is_file()
assert (src/"assets/licenses/PIXELPLAYER_CONTRIBUTORS.txt").is_file()
# Preserve Kotlin/Java namespace; new application identity coexists with Test.2.
replace("app/build.gradle.kts",'applicationId = "com.pixel.player"','applicationId = "com.ichiyotsu.materialmusic.pixelpreview"')
replace("app/build.gradle.kts",'?: "vz-pixelplay.jks"','?: "materialmusic-preview.jks"')
replace("app/build.gradle.kts",'?: "1.0.0"','?: "0.0.1-pixelpreview"')
# Prevent installing upstream builds, even via explicit update screen or a worker.
p=java/"data/update/AppReleaseSource.kt"
data=p.read_text()
start=data.index("    suspend fun latest(channel:")
end=data.index("\n    companion object",start)
p.write_text(data[:start]+"    // MaterialMusic preview: no release channel has been configured.\n    @Suppress(\"UNUSED_PARAMETER\")\n    suspend fun latest(channel: UpdateChannel): AppRelease? = null\n"+data[end:])
replace("app/src/main/java/com/pixel/player/PixelPlayerApplication.kt","                updateCheckScheduler.get().start()","                // Candidate updates are intentionally disabled until MaterialMusic signs releases.")
replace("app/src/main/java/com/pixel/player/presentation/screens/SettingsMainList.kt","    add(MainSettingsEntry.Destination.UPDATES)","    // MaterialMusic preview has no update channel.")
# Keep upstream shape and route tests; update intentional candidate-policy assertions only.
test="app/src/test/java/com/pixel/player/presentation/screens/SettingsMainListTest.kt"
replace(test,"main list ends with updates followed by about","main list hides upstream updates and ends with about")
replace(test,"assertEquals(MainSettingsEntry.Destination.UPDATES, mainSettingsEntries[mainSettingsEntries.lastIndex - 1])","assertTrue(MainSettingsEntry.Destination.UPDATES !in mainSettingsEntries)")
replace(test,"MainSettingsEntry.Destination.entries\n","MainSettingsEntry.Destination.entries.filter { it != MainSettingsEntry.Destination.UPDATES }\n")
p=src/"AndroidManifest.xml"
data=p.read_text().replace('    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />\n','')
# Keep upstream namespace/class names, isolate public actions and explicit own package target.
p.write_text(data)
for p in list(java.rglob("*.kt"))+[src/"AndroidManifest.xml",res/"xml/shortcuts.xml"]:
    d=p.read_text()
    d=re.sub(r'(")com\.pixel\.player\.(action\.|automation\.|ACTION_)([^"]+)"',r'\1com.ichiyotsu.materialmusic.pixelpreview.\2\3"',d)
    if p.name=="shortcuts.xml":
        d=d.replace('android:targetPackage="com.pixel.player"','android:targetPackage="com.ichiyotsu.materialmusic.pixelpreview.debug"')
    p.write_text(d)
# Rebrand visible app labels; author/license strings remain upstream and untouched.
for p in res.glob("values*/strings*.xml"):
    data=p.read_text()
    for key in ("app_name","about_app_name","app_name_change_message","playlist_export_folder_display","presentation_batch_g_app_name","share_card_brand","setcat_about_pixelplayer_title","setup_external_services_subtitle","setup_welcome_title","easter_egg_thank_you"):
        data=re.sub(r'(<string name="'+key+r'"[^>]*>)(.*?)(</string>)',lambda m:m[1]+m[2].replace("PixelPlayer","MaterialMusic").replace("PixelPlay","MaterialMusic")+m[3],data,flags=re.S)
    p.write_text(data)
# Original MaterialMusic glyph, same motif as previous candidate; no upstream logo shape.
note="M40,38 L69,31 L69,64 C69,73 56,76 52,69 C48,62 57,57 64,59 L64,39 L45,44 L45,71 C45,80 32,83 28,76 C24,69 33,64 40,66 Z"
def vector(fill="#263238",splash=False):
    tint=' android:tint="@color/splash_glyph"' if splash else ''
    body='<path android:fillColor="#00000000" android:pathData="M1,1 L1,1"/>' if splash else ''
    return f'<vector xmlns:android="http://schemas.android.com/apk/res/android"{tint} android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">{body}<path android:fillColor="{fill}" android:pathData="{note}"/></vector>\n'
# Default and alternate icon resources are retained by name for native picker/recents.
for p in res.glob("mipmap-*/ic_launcher*.webp"): p.unlink()
mip=res/"mipmap-anydpi-v26"
(mip/"ic_launcher_foreground.xml").write_text(vector())
(mip/"ic_launcher_background.xml").write_text('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108"><path android:fillColor="#FFFFFF" android:pathData="M0,0H108V108H0Z"/></vector>\n')
for name in ("monochrome","midnight","amoled","retro","vinyl"):
    p=res/"drawable"/f"ic_launcher_{name}_foreground.xml"
    assert p.is_file()
    p.write_text(vector("#FFFFFF" if name in ("midnight","amoled") else "#263238"))
for name in ("new_monochrome","pixelplayer_base_monochrome","monochrome_player"):
    p=res/"drawable"/f"{name}.xml"
    if p.is_file(): p.write_text(vector("#000000"))
(res/"drawable/splash_icon.xml").write_text(vector("#000000",splash=True))
(src/"ic_launcher-playstore.png").unlink(missing_ok=True)
# No source screenshots/logos, publisher automation, signed keys, or bundled song/audio fixtures.
for path in root.rglob("*"):
    if path.is_file() and path.suffix.lower() in (".jks",".keystore",".pem",".p12",".apk",".lrc",".mp3",".flac",".wav",".ogg",".m4a",".opus"):
        raise ValueError(f"unexpected prohibited or private fixture: {path.relative_to(root)}")
(root/"MATERIALMUSIC-CHANGES.md").write_text(f"""# MaterialMusic (GPL-3.0 derivative)
Based on PixelPlayer, source commit {pin}, by PixelPlayerHQ contributors.
Changes dated 2026-12-24: isolated app identity, MaterialMusic labels and own icon, upstream update checks and APK installation disabled, external action namespace isolated. Original UI, animation, settings, local library and playback architecture preserved. Upstream contributors, LICENSE and THIRD_PARTY_NOTICES retained. No association with PixelPlayerHQ is claimed. Original repository: https://github.com/PixelPlayerHQ/PixelPlayer . MaterialMusic source: https://github.com/ichiyotsu/MaterialMusic .
This independent development candidate does not replace Test.2. Current scope is local library/player/UI; QQ/NetEase integrations and all existing online features require separate lawful service adapters, functional tests, and user-owned account authorization. No credential or licensed media fixture included.
""")
print("prepared pinned MaterialMusic candidate; original GPL and notices retained")
