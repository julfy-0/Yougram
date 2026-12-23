"""Подготовить каталог для slimchat.me/you/app/yougram локально, без отправки на сервер."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import zipfile

root = Path(__file__).resolve().parents[2]
sdk = Path(os.environ.get("ANDROID_HOME", Path.home() / "Library/Android/sdk"))
tools = sdk / "build-tools/36.0.0"
if len(sys.argv) != 2:
    sys.exit("Укажите файл подписанного release APK")
apk = Path(sys.argv[1]).resolve(strict=True)
badging = subprocess.check_output([tools / "aapt", "dump", "badging", apk], text=True)
# Пакет, версия и архитектура на странице должны соответствовать файлу.
package = re.search(r"^package: name='me\.slimchat\.yougram' versionCode='(\d+)' versionName='([\d.]+)'", badging, re.M)
if not package or "application-debuggable" in badging or "testOnly=" in badging or "native-code: 'arm64-v8a'" not in badging or "sdkVersion:'29'" not in badging:
    sys.exit("Нужен релизный APK SlimChat Yougram для Android 10+ ARM64")
cert = subprocess.check_output([tools / "apksigner", "verify", "--print-certs", apk], text=True)
expected = "998a0899318e94e266cec36863fa37846e2495e7ffb167b12b7a63b92d6de94b"
signers = re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([0-9a-f]+)$", cert, re.M | re.I)
if [s.lower() for s in signers] != [expected]:
    sys.exit("Подпись APK не совпадает с ключом SlimChat Yougram")
config = (root / "app/build/generated/source/buildConfig/release/app/yougram/BuildConfig.java").read_text()
api_hash = re.search(r'TG_API_HASH = "([a-fA-F0-9]{32})";', config)
if not api_hash or not re.search(r"TG_API_ID = [1-9][0-9]*;", config):
    sys.exit("Не настроены параметры Telegram для релиза")
with zipfile.ZipFile(apk) as archive:
    if any(n.lower().endswith((".jks", ".p12", ".keystore", "local.properties", "signing.properties")) for n in archive.namelist()):
        sys.exit("Посторонние файлы внутри APK")
    dex = [n for n in archive.namelist() if re.fullmatch(r"classes\d*\.dex", n)]
    if not any(api_hash.group(1).encode() in archive.read(n) for n in dex):
        sys.exit("Параметры Telegram в APK не соответствуют настройкам релиза")
code, version = package.groups()
name = f"Yougram-{version}-{code}-arm64.apk"
out = root / "build" / "yougram-site" / code
out.mkdir(parents=True, exist_ok=False)
shutil.copyfile(apk, out / name)
digest = hashlib.sha256()
with (out / name).open("rb") as f:
    for block in iter(lambda: f.read(1024 * 1024), b""):
        digest.update(block)
size = (out / name).stat().st_size
manifest = dict(versionName=version, versionCode=int(code), size=size, sha256=digest.hexdigest(),
                apkUrl="https://slimchat.me/you/app/yougram/" + name,
                notes="Выровняли заголовок «Чаты» и папки по краю списка. Замок, поиск и «Прочитать всё» теперь одного размера. Убрали прямоугольную подсветку вкладок и исправили обрезание счётчика.")
page = Path(__file__).with_name("index.html.in").read_text(encoding="utf-8")
for field, value in dict(version=version, code=code, apk=name, sha=digest.hexdigest(),
                         size=f"{size / 1_000_000:.1f}".replace(".", ",")).items():
    page = page.replace("{{" + field + "}}", value)
shutil.copyfile(root / "app/src/main/res/drawable-nodpi/ic_launcher_default_foreground.png", out / "icon.png")
(out / "update.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
(out / "index.html").write_text(page, encoding="utf-8")
print(out)
