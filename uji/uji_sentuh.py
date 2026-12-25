#!/usr/bin/env python3
"""Ujian sentuhan pulau Mochi pada telefon maya (dijalankan oleh .github/workflows/uji-sentuh.yml).

Menguji perkara yang tak boleh disemak dengan compile sahaja:
panel notifikasi boleh ditarik di sebelah kapsul, dan kad masih menerima sentuhan.
"""
import os
import re
import struct
import subprocess
import sys
import time

PKG = "com.aiisland.app"
SVC = PKG + "/" + PKG + ".IslandService"
NLS = PKG + "/" + PKG + ".NotificationService"
APK = "app/build/outputs/apk/debug/app-debug.apk"
OUT = "hasil-uji"
os.makedirs(OUT, exist_ok=True)
gagal = []


def sh(*a, binary=False, t=60):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=t)
    return r.stdout if binary else (r.stdout + r.stderr).decode("utf-8", "replace")


def shell(cmd, t=60):
    return sh("shell", cmd, t=t)


def semak(nama, ok, info=""):
    print(("LULUS  " if ok else "GAGAL  ") + nama + (("  | " + str(info)) if info != "" else ""), flush=True)
    if not ok:
        gagal.append(nama)


def gambar(nama):
    with open(f"{OUT}/{nama}.png", "wb") as f:
        f.write(sh("exec-out", "screencap", "-p", binary=True))


class Skrin:
    def __init__(self):
        d = sh("exec-out", "screencap", binary=True)
        self.w, self.h = struct.unpack("<II", d[:8])
        self.off = len(d) - self.w * self.h * 4
        self.d = d

    def gelap(self, x, y):
        i = self.off + (int(y) * self.w + int(x)) * 4
        return max(self.d[i], self.d[i + 1], self.d[i + 2]) < 45

    def sampel(self):
        return self.d[self.off::997]


def beza(a, b):
    x, y = a.sampel(), b.sampel()
    return sum(abs(p - q) for p, q in zip(x, y)) / max(1, len(x))


def fokus():
    m = re.search(r"mCurrentFocus=(.*)", shell("dumpsys window"))
    return m.group(1) if m else ""


def panel_buka():
    return "NotificationShade" in fokus() or "StatusBar" in fokus()


def tunggu(fn, had=4.0):
    t = time.time()
    while time.time() - t < had:
        if fn():
            return True
        time.sleep(0.25)
    return fn()


def tutup_panel():
    shell("cmd statusbar collapse")
    tunggu(lambda: not panel_buka())
    time.sleep(0.6)


# --- sedia -------------------------------------------------------------
print(sh("install", "-r", "-g", APK, t=180))
shell("svc power stayon true")
shell("input keyevent 82")
shell("wm dismiss-keyguard")
shell("dumpsys battery unplug")
shell("cmd uimode night no")
shell("cmd notification allow_listener " + NLS)
shell("settings put secure enabled_accessibility_services " + SVC)
shell("settings put secure accessibility_enabled 1")
time.sleep(6)

W, H = map(int, re.findall(r"(\d+)x(\d+)", shell("wm size"))[-1])
D = int(re.findall(r"(\d+)", shell("wm density"))[-1]) / 160.0
API = shell("getprop ro.build.version.sdk").strip()
print(f"API {API}, skrin {W}x{H} px = {W / D:.0f}x{H / D:.0f} dp, density {D}")
CX = W / 2
KY = (8 + 19) * D  # tengah kapsul lalai (y=8, tinggi 38)


def tap(x, y):
    shell(f"input tap {int(x)} {int(y)}")


def leret(x1, y1, x2, y2, ms=220):
    shell(f"input swipe {int(x1)} {int(y1)} {int(x2)} {int(y2)} {ms}")


def kad_buka():
    """Kad = kawasan hitam lebar di atas skrin Settings yang cerah."""
    s = Skrin()
    n = g = 0
    for dx in range(-135, 136, 15):
        for y in (30, 45, 60, 75, 90):
            n += 1
            g += s.gelap(CX + dx * D, y * D)
    return g / n > 0.45


def buka_settings():
    shell("am force-stop com.android.settings")
    shell("am start -W -a android.settings.SETTINGS")
    time.sleep(2.5)


buka_settings()
gambar("01_kapsul")
s = Skrin()
semak("kapsul kelihatan", s.gelap(CX, KY) and s.gelap(CX - 40 * D, KY))
semak("kad tertutup pada mulanya", not kad_buka())
print(shell("dumpsys window windows | grep -A12 'com.aiisland.app}' | grep -E 'Window #|mAttrs|fl=|mFrame|frame=' | head -20"))

# --- 1. tarik panel notifikasi di seluruh lebar status bar ----------------
print("\n== Tarik turun dari status bar (Settings terbuka) ==")
setengah = 66 * D
for pct in (4, 10, 16, 22, 28, 72, 78, 84, 90, 96):
    x = W * pct / 100
    leret(x, 12 * D, x, 420 * D)
    ok = tunggu(panel_buka, 2.5)
    semak(f"tarik di {pct}% lebar skrin", ok)
    tutup_panel()

# --- 2. leret turun atas kapsul sendiri -----------------------------------
print("\n== Leret turun atas kapsul ==")
shell("cmd statusbar expand-notifications")
time.sleep(1.8)
ruj_notif = Skrin()
tutup_panel()
shell("cmd statusbar expand-settings")
time.sleep(1.8)
ruj_qs = Skrin()
tutup_panel()
for nama, x in (("kiri", CX - 35 * D), ("kanan", CX + 35 * D)):
    leret(x, KY, x, KY + 160 * D)
    ok = tunggu(panel_buka, 2.5)
    time.sleep(1.5)
    k = Skrin()
    gambar("02_leret_" + nama)
    a, b = beza(k, ruj_notif), beza(k, ruj_qs)
    jenis = "notifikasi" if a <= b else "quick settings"
    mahu = "notifikasi" if nama == "kiri" else "quick settings"
    semak(f"leret turun kapsul ({nama})", ok and jenis == mahu, f"{jenis} (beza {a:.1f}/{b:.1f})")
    tutup_panel()

# --- 3. kad ----------------------------------------------------------------
print("\n== Kad ==")
buka_settings()
tap(CX, KY)
semak("tekan kapsul buka kad", tunggu(kad_buka))
time.sleep(1)
gambar("03_kad")
sebelum = fokus()
tap(CX, H * 0.72)
time.sleep(1.2)
semak("tekan luar tutup kad", tunggu(lambda: not kad_buka()))
semak("app di bawah terima sentuhan yang sama", fokus() != sebelum, fokus())
gambar("04_tekan_luar")

buka_settings()
tap(CX, KY)
tunggu(kad_buka)
time.sleep(1)
tap(CX, 30 * D)
semak("tekan kad tutup kad", tunggu(lambda: not kad_buka()))

time.sleep(1)
tap(CX, KY)
tunggu(kad_buka)
time.sleep(1)
leret(CX, 150 * D, CX, 40 * D, 180)
semak("leret atas tutup kad", tunggu(lambda: not kad_buka()))

time.sleep(1)
leret(CX, KY, CX + 1, KY, 900)
time.sleep(1.2)
semak("tekan lama buka kad suara", tunggu(kad_buka))
gambar("05_suara")
time.sleep(4)
gambar("05b_suara_selepas")
shell("am force-stop com.google.android.googlequicksearchbox")
time.sleep(12)

# --- 4. notifikasi ----------------------------------------------------------
print("\n== Notifikasi ==")
buka_settings()
tunggu(lambda: not kad_buka(), 14)
shell("cmd notification post -t Ali ujian1 'Jom makan'")
semak("notifikasi kembangkan kad", tunggu(kad_buka, 5))
gambar("06_notifikasi")
leret(CX, H * 0.8, CX, H * 0.6, 250)
time.sleep(1)
semak("tatal app tak padam notifikasi", kad_buka())
for pct in (6, 94):
    leret(W * pct / 100, 200 * D, W * pct / 100, 180 * D, 80)
semak("kad tutup sendiri selepas 10 s", tunggu(lambda: not kad_buka(), 13))

# --- 5. bingkai semasa diam -------------------------------------------------
print("\n== Bateri: bingkai dilukis semasa Mochi diam (20 s) ==")
time.sleep(2)
shell(f"dumpsys gfxinfo {PKG} reset")
time.sleep(20)
m = re.search(r"Total frames rendered: (\d+)", shell("dumpsys gfxinfo " + PKG))
n = int(m.group(1)) if m else -1
semak("kurang 400 bingkai dalam 20 s", 0 <= n < 400, f"{n} bingkai")

log = shell("logcat -d -b crash")
semak("tiada crash", PKG not in log, "" if PKG not in log else log[-3000:])

print(f"\n{'SEMUA LULUS' if not gagal else str(len(gagal)) + ' GAGAL: ' + '; '.join(gagal)}")
sys.exit(1 if gagal else 0)
