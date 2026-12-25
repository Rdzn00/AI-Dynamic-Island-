"""Diagnostik sementara: apa berlaku bila leret atas kapsul gagal kekalkan panel (Android 12+)?"""
import os
import re
import time

src = open("uji/uji_sentuh.py", encoding="utf-8").read()
i = src.index("def kekal_buka():")
j = src.index("def tarik(x")
k1 = src.index("def mochi(hidup):")
k2 = src.index("def kira(n):")
exec(compile(src[: src.index("# --- 1. tarik panel notifikasi")] + src[i:j] + src[k1:k2], "sedia", "exec"))
EXPAND = os.environ["EXPAND"] == "1"
if EXPAND:
    for a in ("expand-notifications", "expand-settings"):
        shell("cmd statusbar " + a)
        time.sleep(3.5)
        print("selepas", a, "panel:", panel_buka())
        tutup_panel()
PAT = re.compile(r"Mochi|Shade|NotificationPanel|PanelView|CentralSurf|StatusBar|collapse|expand|InputDispatcher|ANR|Choreographer|pilfer|WindowManager", re.I)
hasil = {False: [0, 0], True: [0, 0]}
JAUH = 620
for blok in range(8):
    hidup = blok % 4 in (1, 2)
    mochi(hidup)
    for n in range(5):
        x = CX + (-35 if n % 2 == 0 else 35) * D
        shell("logcat -c")
        r = shell(
            f"(echo TURUN $EPOCHREALTIME; input swipe {int(x)} {int(KY)} {int(x)} {int(KY + JAUH * D)} 700; echo NAIK $EPOCHREALTIME) & "
            "for i in $(seq 1 9); do echo $EPOCHREALTIME $(dumpsys window displays 2>/dev/null | grep -o 'mCurrentFocus=.*'); sleep 0.1; done; wait")
        time.sleep(1.2)
        ok = panel_buka()
        hasil[hidup][0] += ok
        hasil[hidup][1] += 1
        log = shell("logcat -d -v time")
        ev = [l for l in log.splitlines() if "/Mochi" in l]
        print(f"blok {blok} Mochi={'hidup' if hidup else 'mati '} #{n} {'kekal' if ok else 'TUTUP'} | " + " ; ".join(l[6:18] + " " + l.split("): ", 1)[-1] for l in ev), flush=True)
        if not ok:
            print("   garis masa:")
            for l in r.splitlines():
                print("     ", re.sub(r"Window\{\w+ u0 ([^}/]*)[^}]*\}", r"\1", l)[:120])
            for l in [l for l in log.splitlines() if PAT.search(l)][-40:]:
                print("      LOG", l[:220])
            gambar(f"gagal_{blok}_{n}")
            shell("cmd statusbar collapse")
        tutup_panel()
print(f"HASIL API {API} expand={EXPAND}: mati {hasil[False][0]}/{hasil[False][1]}, hidup {hasil[True][0]}/{hasil[True][1]}")
