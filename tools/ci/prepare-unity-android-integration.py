#!/usr/bin/env python3
"""Integrate a Unity-as-a-Library Android export into the existing Znayka app workspace.

This runs only in the dedicated Unity migration workflow. It does not alter the
checked-in Godot fallback sources or the normal Android build workflow.
"""
from pathlib import Path
import re
import shutil
import sys

ROOT = Path(__file__).resolve().parents[2]
ANDROID = ROOT / "extracted/znanie3d-android"
EXPORT = ROOT / "unity-export"
UNITY_LIBRARY = EXPORT / "unityLibrary"
if not UNITY_LIBRARY.is_dir():
    raise SystemExit(f"Unity export is incomplete: missing {UNITY_LIBRARY}")

target = ANDROID / "unityLibrary"
if target.exists():
    shutil.rmtree(target)
shutil.copytree(UNITY_LIBRARY, target)

settings = ANDROID / "settings.gradle"
text = settings.read_text()
text = text.replace('include(":app", ":parent")', 'include(":app", ":parent", ":unityLibrary")')
text = text.replace("RepositoriesMode.FAIL_ON_PROJECT_REPOS", "RepositoriesMode.PREFER_SETTINGS")
text = text.replace("        mavenCentral()", "        mavenCentral()\n        flatDir { dirs(\"$rootDir/unityLibrary/libs\") }")
settings.write_text(text)

app_gradle = ANDROID / "app/build.gradle"
text = app_gradle.read_text()
text = re.sub(r"(?m)^\s*// Isolated 3D runtime prototype;[^\n]*\n\s*implementation 'org\.godotengine:godot:[^']+'\s*\n", "\n    // Unity 3D city is embedded as a library; native learning screens and sync remain in this app.\n    implementation project(':unityLibrary')\n", text)
text = re.sub(r"(?m)^\s*// Godot publishes Fragment[^\n]*\n\s*// extends FragmentActivity[^\n]*\n\s*implementation 'androidx\.fragment:fragment:[^']+'\s*\n", "", text)
if "org.godotengine:godot" in text:
    raise SystemExit("Godot runtime dependency remained after Unity integration patch")
if "implementation project(':unityLibrary')" not in text:
    text = text.replace("dependencies {", "dependencies {\n    implementation project(':unityLibrary')", 1)
app_gradle.write_text(text)

activity = ANDROID / "app/src/main/java/ru/znanie/next/World3DActivity.java"
text = activity.read_text()
text = text.replace("import androidx.activity.OnBackPressedCallback;\n", "")
text = text.replace("import org.godotengine.godot.GodotActivity;", "import com.unity3d.player.UnityPlayerActivity;")
text = text.replace("extends GodotActivity", "extends UnityPlayerActivity")
text = text.replace("        super.onCreate(savedInstanceState);\n        installWorldNavigation();", "        super.onCreate(savedInstanceState);\n        CloudSyncClient.ensureRegistered(this, \"student\");\n        installWorldNavigation();")
pattern = r"\s*getOnBackPressedDispatcher\(\)\.addCallback\(this, new OnBackPressedCallback\(true\) \{.*?\n\s*\}\);"
text, count = re.subn(pattern, "", text, count=1, flags=re.S)
if count != 1:
    raise SystemExit("Could not replace the Godot-specific back callback in World3DActivity.java")
insert = """
    @Override
    public void onBackPressed() {
        if (menuPopup != null && menuPopup.isShowing()) {
            menuPopup.dismiss();
            return;
        }
        super.onBackPressed();
    }

"""
text = text.replace("    private int dp(float value) {", insert + "    private int dp(float value) {", 1)
text = text.replace("Primary launcher for Znayka. The Godot scene remains the home screen.", "Primary launcher for Znayka. Unity renders the 3D city; native Android routes remain in the app shell.")
activity.write_text(text)

# The Unity export replaces the three small Godot scene files; no legacy runtime assets ship.
assets = ANDROID / "app/src/main/assets"
for legacy_name in ("project.godot", "world_hub.gd", "world_hub.tscn"):
    legacy_file = assets / legacy_name
    if legacy_file.exists():
        legacy_file.unlink()

manifest = ANDROID / "app/src/main/AndroidManifest.xml"
text = manifest.read_text()
legacy_features = '    <uses-feature android:glEsVersion="0x00020000" android:required="true" />\n    <uses-feature android:glEsVersion="0x00030000" android:required="false" />'
if legacy_features not in text:
    raise SystemExit("Expected legacy GLES feature declarations were not found")
text = text.replace(legacy_features, '    <uses-feature android:glEsVersion="0x00030000" android:required="true" />')
text = text.replace('android:supportsRtl="true">', 'android:supportsRtl="true"\n        android:hardwareAccelerated="true">')
text = text.replace('android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout"', 'android:configChanges="mcc|mnc|locale|touchscreen|keyboard|keyboardHidden|navigation|orientation|screenLayout|uiMode|screenSize|smallestScreenSize|fontScale|layoutDirection|density"')
text = text.replace('android:name=".World3DActivity"','android:name=".World3DActivity"')
text = text.replace('android:configChanges="mcc|mnc|locale|touchscreen|keyboard|keyboardHidden|navigation|orientation|screenLayout|uiMode|screenSize|smallestScreenSize|fontScale|layoutDirection|density">', 'android:configChanges="mcc|mnc|locale|touchscreen|keyboard|keyboardHidden|navigation|orientation|screenLayout|uiMode|screenSize|smallestScreenSize|fontScale|layoutDirection|density">\n            <meta-data android:name="unityplayer.UnityActivity" android:value="true" />')
manifest.write_text(text)

print("Unity library copied and World3DActivity switched to UnityPlayerActivity.")
