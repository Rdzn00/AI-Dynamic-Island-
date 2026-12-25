"""Diagnostik sementara: kenapa panel tertutup semula pada Android 14."""
import re
import sys
import time

sys.argv = ["diag"]
src = open("uji/uji_sentuh.py", encoding="utf-8").read()
exec(compile(src[: src.index("# --- 1. tarik panel notifikasi")], "sedia", "exec"))


def garis(nama, x, y, jauh, ms):
    tutup_panel()
    time.sleep(1.5)
    shell("logcat -c")
    cmd = (
        f"(echo TURUN $EPOCHREALTIME; input swipe {int(x)} {int(y)} {int(x)} {int(y + jauh * D)} {ms}; echo NAIK $EPOCHREALTIME) & "
        "for i in $(seq 1 26); do echo $EPOCHREALTIME $(dumpsys window | grep -m1 -o 'mCurrentFocus=.*'); sleep 0.08; done; wait"
    )
    print(f"\n--- {nama}")
    print(re.sub(r"Window\{\w+ u0 ([^}/]*)[^}]*\}", r"\1", shell(cmd)))
    log = shell("logcat -d -v time")
    pat = re.compile(r"Mochi|Shade|NotificationPanel|StatusBar|PanelView|CentralSurf|collapse|expand|GLOBAL_ACTION|InputDispatcher|aiisland", re.I)
    for l in [l for l in log.splitlines() if pat.search(l)][-45:]:
        print("   ", l[:230])


print("\n=== tetingkap input")
d = shell("dumpsys input")
i = d.find("Windows:")
for l in d[i:].splitlines()[:45]:
    print("  ", l.strip()[:330])
garis("Mochi hidup, kapsul kiri, 160dp 700ms", CX - 35 * D, KY, 160, 700)
garis("Mochi hidup, kapsul kiri, 160dp 1800ms", CX - 35 * D, KY, 160, 1800)
garis("Mochi hidup, kapsul kanan, 400dp 700ms", CX + 35 * D, KY, 400, 700)
garis("Mochi hidup, sebelah kapsul", W * 0.16, 12 * D, 160, 700)
print("\n--- buka melalui arahan sahaja")
shell("logcat -c")
shell("cmd statusbar expand-notifications")
for _ in range(6):
    time.sleep(0.4)
    print(fokus())
