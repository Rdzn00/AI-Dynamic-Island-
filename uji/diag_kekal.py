"""Diagnostik sementara: adakah panel KEKAL terbuka, dengan dan tanpa Mochi?"""
import os
import time

src = open("uji/uji_sentuh.py", encoding="utf-8").read()
i = src.index("def mochi(hidup):")
j = src.index("def kira(n):")
exec(compile(src[: src.index("# --- 1. tarik panel notifikasi")] + src[i:j], "sedia", "exec"))

JAUH = int(os.environ["JAUH"])
TEMPAT = {"sebelah 16%": (W * 0.16, 12 * D), "kapsul kiri": (CX - 35 * D, KY), "kapsul kanan": (CX + 35 * D, KY)}
jumlah = {}
ULANG = 5
for u in range(ULANG):
    for hidup in ((False, True) if u % 2 == 0 else (True, False)):
        mochi(hidup)
        ada = Skrin().gelap(CX, KY)
        for nama, (x, y) in TEMPAT.items():
            shell("logcat -c")
            leret(x, y, x, y + JAUH * D)
            buka = tunggu(panel_buka, 1.5)
            time.sleep(2.5)
            kekal = panel_buka()
            kita = "openPanel" in shell("logcat -d -s Mochi")
            k = (nama, hidup)
            a = jumlah.setdefault(k, [0, 0, 0])
            a[0] += buka
            a[1] += kekal
            a[2] += kita
            print(f"  pusingan {u} Mochi={'hidup' if hidup else 'mati '} kapsul_nampak={ada} {nama}: buka={buka} kekal={kekal} openPanel={kita}", flush=True)
            tutup_panel()
print(f"\nRINGKASAN jarak {JAUH} dp (daripada {ULANG})")
for (nama, hidup), a in sorted(jumlah.items()):
    print(f"HASIL {JAUH}dp | {nama} | Mochi {'hidup' if hidup else 'mati'} | buka {a[0]} | kekal {a[1]} | openPanel {a[2]}")
