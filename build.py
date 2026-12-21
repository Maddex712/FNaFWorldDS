"""Build FNaFWorldDS with JDK 21 and Android SDK 34. No game files needed."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
APP = ROOT / "app"
BUILD = ROOT / "build"
sys.path.insert(0, str(APP))
from interfaces import make_stubs
from render_api import renderer_stubs


def run(*args):
    subprocess.run([str(arg) for arg in args], cwd=ROOT, check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--test", action="store_true", help="Run layout tests only")
    parser.add_argument("--unsigned", action="store_true", help="Skip local debug signing")
    parser.add_argument("--sdk", default=os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT"))
    args = parser.parse_args()
    compiler = shutil.which("javac")
    if not compiler:
        parser.error("Add the JDK bin directory to PATH.")
    jdk = Path(compiler).resolve().parent
    java = jdk / "java"
    javac = [compiler, "--release", "8", "-parameters", "-Xlint:-options", "-encoding", "UTF-8"]
    BUILD.mkdir(exist_ok=True)
    if args.test:
        checks = BUILD / "checks"
        run(*javac, "-d", checks, APP / "FieldLayout.java", APP / "PartyLayout.java",
            APP / "test/LayoutTest.java")
        run(java, "-ea", "-cp", checks, "com.refreshed.androidport.LayoutTest")
        return
    if not args.sdk:
        parser.error("Set ANDROID_HOME or pass --sdk PATH.")
    sdk = Path(args.sdk).expanduser().resolve()
    tools = sdk / "build-tools/34.0.0"
    api = sdk / "platforms/android-34/android.jar"
    if not api.is_file() or not tools.is_dir():
        parser.error("Install platforms;android-34 and build-tools;34.0.0 in " + str(sdk))

    with tempfile.TemporaryDirectory(dir=BUILD) as tmp:
        t = Path(tmp)
        stubs = t / "stubs"
        classes = t / "classes"
        # The Fusion declarations are for javac and D8 only. Package our classes alone.
        run(*javac, "-cp", api, "-d", stubs, *make_stubs(t), *renderer_stubs(t))
        run(*javac, "-cp", os.pathsep.join(map(str, [api, stubs])), "-d", classes,
            *sorted(APP.glob("*.java")), t / "ForwardRenderer.java")
        with zipfile.ZipFile(t / "launcher.jar", "w", zipfile.ZIP_DEFLATED) as jar:
            for entry in sorted(classes.rglob("*.class")):
                jar.write(entry, entry.relative_to(classes))
        run(java, "-cp", tools / "lib/d8.jar", "com.android.tools.r8.D8",
            "--min-api", "30", "--release", "--lib", api, "--classpath", stubs,
            "--output", t, t / "launcher.jar")
        aapt = tools / "aapt2"
        run(aapt, "compile", "--dir", APP / "res", "-o", t / "res.zip")
        # Leave the usual application resource ID available for the installed game.
        run(aapt, "link", "-I", api, "--manifest", APP / "AndroidManifest.xml",
            "--allow-reserved-package-id", "--package-id", "0x7e",
            "-o", t / "base.apk", t / "res.zip")
        with zipfile.ZipFile(t / "base.apk", "a") as apk:
            apk.write(t / "classes.dex", "classes.dex")
        aligned = t / "aligned.apk"
        run(tools / "zipalign", "-f", "4", t / "base.apk", aligned)
        if args.unsigned:
            result = BUILD / "FNaFWorldDS-unsigned.apk"
            shutil.copyfile(aligned, result)
        else:
            # Use the Android debug keystore only for local development.
            key = Path.home() / ".android/debug.keystore"
            key.parent.mkdir(exist_ok=True)
            if not key.exists():
                run(jdk / "keytool", "-genkeypair", "-keystore", key, "-alias", "androiddebugkey",
                    "-storepass", "android", "-keypass", "android", "-keyalg", "RSA",
                    "-keysize", "2048", "-validity", "10000", "-dname", "CN=Android Debug")
            signer = [java, "-jar", tools / "lib/apksigner.jar"]
            result = BUILD / "FNaFWorldDS-debug.apk"
            run(*signer, "sign", "--ks", key, "--ks-pass", "pass:android",
                "--key-pass", "pass:android", "--out", result, aligned)
            run(*signer, "verify", result)
        print(result)


if __name__ == "__main__":
    main()
