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

    def cari(self, rgb, x1, x2, y1, y2, had=24):
        """Pusat kawasan berwarna `rgb` dalam kotak (px), atau None."""
        xs, ys = [], []
        for y in range(int(y1), int(y2), 3):
            for x in range(int(x1), int(x2), 3):
                i = self.off + (y * self.w + x) * 4
                if all(abs(self.d[i + k] - rgb[k]) < had for k in range(3)):
                    xs.append(x)
                    ys.append(y)
        return (sum(xs) / len(xs), sum(ys) / len(ys)) if len(xs) > 8 else None

    def sampel(self):
        return self.d[self.off::997]


def beza(a, b):
    x, y = a.sampel(), b.sampel()
    return sum(abs(p - q) for p, q in zip(x, y)) / max(1, len(x))


def fokus():
    # "displays" sahaja: dumpsys window penuh bermula dengan keadaan lama daripada ANR terakhir.
    m = re.search(r"mCurrentFocus=(.*)", shell("dumpsys window displays"))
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
shell("dumpsys battery set status 3")
shell("dumpsys battery set level 80")
shell("cmd uimode night no")
shell("settings put global hide_error_dialogs 1")
shell("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS")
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


# 700 ms: jika terlalu pantas, mesin perlahan tak sempat hantar MOVE dan leret jadi tekan.
def leret(x1, y1, x2, y2, ms=700):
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
semak("kapsul kelihatan", s.gelap(CX, KY) and s.gelap(CX + 30 * D, KY))
semak("kad tertutup pada mulanya", not kad_buka())
print(shell("dumpsys window windows | grep -A9 -E 'Window #.*(Mochi|aiisland)' | grep -E 'Window #|mAttrs|fl=|rame=' | head -20"))

# --- 1. tarik panel notifikasi di seluruh lebar status bar ----------------
TITIK = (4, 16, 28, 72, 84, 96)


def kekal_buka():
    """Panel terbuka DAN masih terbuka 2 s kemudian. Android menutup semula tarikan yang terlalu pendek."""
    if not tunggu(panel_buka, 5):
        return False
    time.sleep(2)
    return panel_buka()


def tarik(x, y=12 * D):
    leret(x, y, x, y + 620 * D)
    ok = kekal_buka()
    tutup_panel()
    return ok


def mochi(hidup):
    shell("settings put secure enabled_accessibility_services " + (SVC if hidup else "''"))
    time.sleep(4)


def kira(n):
    return {p: sum(tarik(W * p / 100) for _ in range(n)) for p in TITIK}


# Telefon maya kadang-kadang terlepas tarikan. Kawalan tanpa Mochi menunjukkan berapa kerap.
print("\n== Tarik turun dari status bar (Settings terbuka) ==")
mochi(False)
kawalan = kira(3)
print("tanpa Mochi (lulus/3):", kawalan)
mochi(True)
semak("kapsul kembali", tunggu(lambda: Skrin().gelap(CX, KY)))
dengan = kira(3)
print("dengan Mochi (lulus/3):", dengan)
for p in TITIK:
    semak(f"tarik di {p}% lebar skrin", dengan[p] > 0, f"{dengan[p]}/3, kawalan {kawalan[p]}/3")
semak("tak lebih teruk daripada tanpa Mochi", sum(dengan.values()) >= sum(kawalan.values()) - 3,
      f"{sum(dengan.values())}/18 lawan {sum(kawalan.values())}/18")

# --- 2. leret turun atas kapsul sendiri -----------------------------------
print("\n== Leret turun atas kapsul ==")
shell("cmd statusbar expand-notifications")
time.sleep(3.5)
ruj_notif = Skrin()
gambar("02_rujukan_notif")
tutup_panel()
shell("cmd statusbar expand-settings")
time.sleep(3.5)
ruj_qs = Skrin()
gambar("02_rujukan_qs")
tutup_panel()
# Kawalan tanpa Mochi dalam larian yang sama. Diukur pada Android 14: tarikan 160 dp sentiasa ditutup
# semula oleh Android (0/15 dengan dan tanpa Mochi); 400 dp hampir dengan ambang, 620 dp jelas penuh.
kekal = {(j, m): 0 for j in (400, 620) for m in (False, True)}
sisi = {"kiri": 0, "kanan": 0}
salah = []
for u in range(3):
    for hidup in ((False, True) if u % 2 == 0 else (True, False)):
        mochi(hidup)
        for jauh in (400, 620):
            for nama, x in (("kiri", CX - 35 * D), ("kanan", CX + 35 * D)):
                shell("logcat -c")
                leret(x, KY, x, KY + jauh * D)
                ok = kekal_buka()
                kekal[(jauh, hidup)] += ok
                info = ""
                if hidup:
                    k = Skrin()
                    gambar(f"02_leret_{nama}_{jauh}")
                    kita = "openPanel" in shell("logcat -d -s Mochi")
                    jenis = "notifikasi" if beza(k, ruj_notif) <= beza(k, ruj_qs) else "quick settings"
                    info = f", dibuka oleh {'Mochi' if kita else 'sistem'}, {jenis}" if ok else ""
                    if jauh == 620:
                        sisi[nama] += ok
                    # Android 12 ke atas mengendalikan tarikan ini sendiri; ketika itu sisi tak terpakai.
                    if ok and kita and jenis != ("notifikasi" if nama == "kiri" else "quick settings"):
                        salah.append(f"{nama} {jauh}dp: {jenis}")
                print(f"  {'dengan' if hidup else 'tanpa '} Mochi, {nama} {jauh}dp: {'kekal buka' if ok else 'TUTUP'}{info}", flush=True)
                tutup_panel()
mochi(True)
semak("kapsul kembali selepas kawalan", tunggu(lambda: Skrin().gelap(CX, KY)))
for nama in sisi:
    semak(f"leret turun kapsul ({nama})", sisi[nama] >= 2, f"kekal buka {sisi[nama]}/3 pada 620dp")
semak("leret kapsul buka panel yang betul", not salah, "; ".join(salah))
for jauh in (400, 620):
    semak(f"leret kapsul {jauh}dp tak lebih teruk daripada tanpa Mochi", kekal[(jauh, True)] >= kekal[(jauh, False)] - 1,
          f"{kekal[(jauh, True)]}/6 lawan {kekal[(jauh, False)]}/6")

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
leret(CX, 150 * D, CX, 40 * D)
semak("leret atas tutup kad", tunggu(lambda: not kad_buka()))

time.sleep(1)
leret(CX, KY, CX + 1, KY, 900)
time.sleep(1.2)
semak("tekan lama buka kad suara", tunggu(kad_buka))
gambar("05_suara")
tap(CX, H * 0.8)
time.sleep(1.5)
semak("tekan luar tak batalkan rakaman suara", kad_buka())
tap(127 * D, 111 * D)
semak("butang Batal dalam kad suara", tunggu(lambda: not kad_buka()))

# --- 4. notifikasi ----------------------------------------------------------
print("\n== Notifikasi ==")
buka_settings()
tunggu(lambda: not kad_buka(), 14)
shell("cmd notification post -t Ali ujian1 'Jom makan'")
semak("notifikasi kembangkan kad", tunggu(kad_buka, 5))
time.sleep(0.8)
gambar("06_notifikasi")
leret(CX, H * 0.8, CX, H * 0.6)
time.sleep(1)
semak("tatal app tak padam notifikasi", kad_buka())
semak("kad tutup sendiri selepas 10 s", tunggu(lambda: not kad_buka(), 13))
time.sleep(1)
shell("cmd notification post -t Abu ujian2 'Dah sampai'")
semak("notifikasi kedua kembangkan kad", tunggu(kad_buka, 5))
time.sleep(1)
leret(CX - 60 * D, 60 * D, CX + 100 * D, 60 * D)
semak("seret ke tepi buang notifikasi", tunggu(lambda: not kad_buka()))
time.sleep(1.5)
semak("notifikasi yang dibuang hilang dari panel", "ujian2" not in shell("dumpsys notification --noredact | grep -E 'NotificationRecord\\('"))

# --- 5. bingkai semasa diam -------------------------------------------------
print("\n== Bateri: bingkai dilukis semasa Mochi diam (20 s) ==")
time.sleep(2)
shell(f"dumpsys gfxinfo {PKG} reset")
time.sleep(20)
m = re.search(r"Total frames rendered: (\d+)", shell("dumpsys gfxinfo " + PKG))
n = int(m.group(1)) if m else -1
semak("kurang 400 bingkai dalam 20 s", 0 <= n < 400, f"{n} bingkai")

# --- 6. pemasa, buih dan leret kapsul lebar -----------------------------------
print("\n== Pemasa + buih ==")
buka_settings()
tap(CX, KY)
tunggu(kad_buka)
time.sleep(1)
tap(238 * D, 176 * D)
time.sleep(1.2)
gambar("07_pilih_masa")
semak("butang Pemasa kekalkan kad", kad_buka())
tap(112 * D, 99 * D)
semak("pilih masa tutup kad", tunggu(lambda: not kad_buka()))
shell("dumpsys battery set ac 1")
shell("dumpsys battery set status 2")
time.sleep(7)
gambar("08_buih")
s = Skrin()
semak("kapsul melebar + buih", s.gelap(CX - 71 * D, KY) and s.gelap(CX + 126 * D, KY))
for nama, x in (("tepi kiri kapsul lebar", 60 * D), ("tepi kanan buih", W - 20 * D), ("atas buih", CX + 135 * D)):
    y = KY if nama == "atas buih" else 12 * D
    n = sum(tarik(x, y) for _ in range(2))
    semak("tarik di " + nama, n > 0, f"{n}/2")
tap(CX + 135 * D, KY)
semak("tekan buih buka kad", tunggu(kad_buka))
time.sleep(0.8)
gambar("09_kad_buih")
tap(CX, H * 0.8)
semak("tekan luar tutup kad buih", tunggu(lambda: not kad_buka()))
time.sleep(1)
a = Skrin()
leret(CX - 50 * D, KY, CX + 50 * D, KY)
time.sleep(1.5)
gambar("10_tukar")
semak("leret sisi tukar aktiviti", not kad_buka() and not panel_buka())

# --- 7. app: Tetapan > Lapor masalah -------------------------------------------
print("\n== App: Lapor masalah ==")
CORAL, MINT = (255, 122, 107), (124, 240, 200)
shell(f"am start -W -n {PKG}/.MainActivity")
time.sleep(4)
tap(W - 52 * D, H - 78 * D)
time.sleep(2)
for _ in range(9):
    leret(CX, H * 0.75, CX, H * 0.2, 500)
time.sleep(1.5)
gambar("11_tetapan_bawah")
at = Skrin().cari(CORAL, 20 * D, 90 * D, H * 0.3, H * 0.95)
semak("baris Lapor masalah kelihatan", at is not None, at)
if at:
    tap(CX, at[1])
    time.sleep(2)
    gambar("12_lapor")
    b = Skrin().cari(MINT, W * 0.2, W * 0.9, H * 0.4, H * 0.85)
    semak("butang Salin kelihatan", b is not None, b)
    if b:
        tap(*b)
        time.sleep(1.5)
        gambar("13_disalin")

log = shell("logcat -d -b crash")
semak("tiada crash", PKG not in log, "" if PKG not in log else log[-3000:])

print(f"\n{'SEMUA LULUS' if not gagal else str(len(gagal)) + ' GAGAL: ' + '; '.join(gagal)}")
sys.exit(1 if gagal else 0)
