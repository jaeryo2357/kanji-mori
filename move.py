"""Local migration for the debug builds of KanjiMori. Python 3.9+, no pip."""
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import shutil
import sqlite3
import subprocess
import sys
from tempfile import TemporaryDirectory
from contextlib import closing

HERE = Path(__file__).resolve().parent
HOME = Path.home()
KEY = HOME / "kanji-personal.jks"
PACKAGES = ["dev.kanjimori" + suffix for suffix in (
    ".preview.tap", ".preview.levels", ".preview.cup", ".preview.daily",
    ".preview.retry", ".preview.adaptive", ".preview", ".quiz", "")]
SDK = [Path(os.environ[k]) for k in ("ANDROID_HOME", "ANDROID_SDK_ROOT") if os.environ.get(k)]
SDK += [HOME/"AppData/Local/Android/Sdk", HOME/"Library/Android/sdk", HOME/"Android/Sdk"]
JDK = [Path(os.environ["JAVA_HOME"])] if os.environ.get("JAVA_HOME") else []
JDK += [Path("C:/Program Files/Android/Android Studio/jbr"),
        Path("/Applications/Android Studio.app/Contents/jbr/Contents/Home"), Path("/opt/android-studio/jbr")]

def tool(name):
    exe = name + (".exe" if os.name == "nt" else "")
    choices = [s/"platform-tools"/exe for s in SDK] if name == "adb" else [j/"bin"/exe for j in JDK]
    result = next((str(x) for x in choices if x.is_file()), None) or shutil.which(name)
    if not result:
        raise RuntimeError(f"{name} 경로를 찾지 못했어요. ANDROID_HOME 또는 JAVA_HOME을 확인해 주세요.")
    return result

def call(*args):
    return subprocess.run(args, stdout=subprocess.PIPE, check=True).stdout

def adb(*args):
    return call(tool("adb"), *args)

def snapshot(package):
    def read(*cmd):
        return adb("shell", "-T", "run-as", package, *cmd)
    read("id")
    adb("shell", "am", "force-stop", package)
    names = read("ls", "-1", "databases").decode().splitlines()
    if "study.db" not in names:
        raise ValueError("study.db가 없는 이전 버전이에요.")
    with TemporaryDirectory() as tmp:
        db = Path(tmp) / "study.db"
        for name in ("study.db", "study.db-wal", "study.db-journal"):
            if name in names:
                data = read("cat", "databases/" + name)
                if len(data) != int(read("stat", "-c", "%s", "databases/" + name)):
                    raise ValueError("복사 중 파일이 달라졌어요. 앱을 열지 말고 다시 실행하세요.")
                (Path(tmp)/name).write_bytes(data)
        with closing(sqlite3.connect(db)) as conn:
            if conn.execute("PRAGMA quick_check").fetchall() != [("ok",)]:
                raise ValueError("복사본 무결성 검사 실패")
            row = conn.execute("SELECT payload FROM Snapshot WHERE id=1").fetchone()
            if not row:
                raise ValueError("저장된 학습 기록이 없어요.")
            p = json.loads(row[0])
            if not (any(p.get(k) for k in ("daily","visits","reviews","scores")) or p.get("session",{}).get("ids")):
                raise ValueError("비어 있는 기록이에요.")
            return p

def backup():
    installed = set(adb("shell","pm","list","packages","dev.kanjimori").decode().splitlines())
    files = []
    for package in PACKAGES:
        if "package:" + package not in installed:
            continue
        try:
            print("백업 중", package)
            p = snapshot(package)
            total = sum(day.get("total",0) for day in p.get("daily",{}).values())
            stamp = dt.datetime.now().strftime("%Y%m%d-%H%M%S-%f")
            file = HOME / "KanjiMoriBackups" / f"Kanji-{package.split('.')[-1]}-{total}q-{stamp}.json"
            file.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
            data = json.dumps(dict(format="kanjimori-v1",progress=p),ensure_ascii=False,allow_nan=False,separators=(",",":")).encode()
            if len(data) > 8388608:
                raise ValueError("8MB 초과. 별도 이전이 필요해요.")
            with file.open("xb") as dst:
                dst.write(data)
            if file.read_bytes() != data:
                raise IOError("백업 저장 확인 실패")
            print("PC 저장 완료",file)
            target = "/sdcard/Download/"+file.name
            adb("push",str(file),target)
            if adb("shell","-T","cat",target) != data:
                raise IOError("휴대폰 사본 확인 실패")
            files.append(file)
            print(f"휴대폰 다운로드 폴더 복사 완료 · {total}문제")
        except (OSError, ValueError, sqlite3.Error, subprocess.CalledProcessError) as err:
            print(package, "건너뜀",err)
    if not files:
        raise RuntimeError("복사된 기록이 없어 설치를 멈췄어요. 기존 앱을 삭제하지 마세요.")
    return files

def install():
    unsigned = HERE / "unsigned.apk"
    if hashlib.sha256(unsigned.read_bytes()).hexdigest() != (HERE/"sha256.txt").read_text().strip():
        raise RuntimeError("APK 무결성 검사 실패")
    jars = [p for root in SDK for p in root.glob("build-tools/*/lib/apksigner.jar")]
    if not jars:
        raise RuntimeError("Android SDK Build-Tools 경로를 확인해 주세요.")
    jar = max(jars,key=lambda x:int(x.parents[1].name.split(".")[0]))
    java = tool("java")
    keytool = tool("keytool")
    packages = adb("shell","pm","list","packages","dev.kanjimori.personal").decode().splitlines()
    if not KEY.exists():
        if "package:dev.kanjimori.personal" in packages:
            raise RuntimeError("기존 personal 앱의 키를 복구한 후 다시 실행해 주세요.")
        print("테스트 서명 키를 이 PC에 만들어요.", KEY)
        call(keytool,"-genkeypair","-storetype","JKS","-keystore",str(KEY),"-storepass","android",
             "-keypass","android","-alias","kanji","-keyalg","RSA","-keysize","3072",
             "-validity","10000","-dname","CN=KanjiMori Personal")
    cert = call(keytool,"-exportcert","-keystore",str(KEY),"-storepass","android","-alias","kanji")
    print("테스트 인증서 SHA-256", hashlib.sha256(cert).hexdigest())
    signed = HERE / "KanjiMori.apk"
    call(java,"-jar",str(jar),"sign","--ks",str(KEY),"--ks-key-alias","kanji",
         "--ks-pass","pass:android","--out",str(signed),str(unsigned))
    call(java,"-jar",str(jar),"verify",str(signed))
    result = adb("install","-r",str(signed)).decode(errors="replace")
    if "Success" not in result:
        raise RuntimeError(result)
    adb("shell","am","start","-n","dev.kanjimori.personal/dev.kanjimori.MainActivity")
    print("새 앱에서 기록 → 기록 불러오기 → 다운로드 → Kanji-...json을 선택하세요.")
    print("키를 안전하게 백업하세요. 누구에게도 공유하지 마세요.",KEY)

if __name__ == "__main__":
    try:
        os.umask(0o077)
        if sys.argv[1:] not in ([],["--backup-only"],["--install-only"]):
            raise ValueError("사용법: python move.py [--backup-only | --install-only]")
        if adb("get-state").strip() != b"device":
            raise RuntimeError("USB 디버깅이 허용된 기기 한 대를 연결해 주세요.")
        if "--install-only" not in sys.argv:
            backup()
        if "--backup-only" not in sys.argv:
            install()
    except Exception as error:
        print("중단",error,"기존 앱과 키는 삭제하지 마세요.")
        sys.exit(1)
