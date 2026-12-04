# Mochi Dynamic Island (AI Dynamic Island untuk Android)

Letak fail ini di root repo (`Rdzn00/AI-Dynamic-Island-`). Claude Code akan baca secara automatik.

## Apa app ni
Robot mascot "Mochi" duduk dalam pill di kamera cutout. Pill mengembang jadi kad untuk notifikasi, muzik, panggilan, cas, Face ID, balas suara/teks, dan kad status besar dengan butang pantas. Terinspirasi daripada Coucou (github.com/louis-cfm/coucou). Nama/watak "Mochi" milik penulis Coucou: OK untuk guna peribadi, tukar nama sebelum publish.

- Pakej: `com.aiisland.app`, versi semasa **v0.7.0** (teks versi ada dalam `Screens.kt` Header)
- Stack: Kotlin + Jetpack Compose, minSdk 26, targetSdk/compileSdk 35
- Pemilik hanya ada telefon (tiada PC). Semua kerja melalui GitHub web/mobile + GitHub Actions.

## Build
- GitHub Actions (`.github/workflows/build.yml`): ubuntu-24.04, Java 17, Gradle 8.11.1, SDK 35, `gradle assembleDebug`.
- Tandatangan tetap: `signing/debug.keystore` (alias `androiddebugkey`, password `android`). **Jangan tukar** supaya update boleh dipasang atas versi lama tanpa uninstall.
- Sandbox Claude tak boleh compile Kotlin. Semak sendiri dengan baca log Actions.
- Jangan guna fail base64/patch (disyaki punca akaun GitHub pertama digantung). Hantar fail `.kt` penuh sahaja.

## Peta fail (`app/src/main/java/com/aiisland/app/`)
| Fail | Tugas | Baris (v0.7.0) |
|---|---|---|
| `Island.kt` | UI overlay: pill + semua kad (spring, liquid scaling, INFO card, muzik, panggilan, Face ID, suara) | 1207 |
| `IslandService.kt` | AccessibilityService, tetingkap overlay, sensor, suara (SpeechRecognizer), ringer/DND/fon | 497 |
| `Bus.kt` | Keadaan kongsi (`mutableStateOf`) + prefs `SharedPreferences "mochi"` | 129 |
| `Robot.kt` | Lukisan robot (Canvas) + semua mood | 275 |
| `Mood.kt` | enum `Mood`, `Phone`, `moodOf()` | 43 |
| `Actions.kt` | `setTorch`, `watchTorch`, `cycleRinger` (baru) | 64 |
| `Screens.kt` | Skrin app (Menu/Sembang/Alat/Tetapan), kad "Kapsul & Kad" | 650 |
| `Strings.kt` | Objek `L`: ms/en/zh, `L.t(key, args)`, `L.mood(m)` | 421 |
| `Theme.kt` | Warna `C`, `glass`, `Ico(kind)` ikon Canvas, `TabBar` | 342 |
| `NotificationService.kt` | Baca notifikasi, balas (RemoteInput), panggilan, MediaSession | 242 |
| `MainActivity.kt`, `ReplyActivity.kt`, `AppPicker.kt`, `Stats.kt` | Activity utama, balas teks, senarai hitam app, statistik | 122/123/170/84 |

Jumlah baris di atas boleh dipakai untuk kesan kandungan berganda (ralat "Conflicting overloads"/"Syntax error" dulu berpunca daripada paste berganda dalam editor GitHub).

## Reka bentuk yang mesti dikekalkan
1. Overlay = `TYPE_ACCESSIBILITY_OVERLAY`, `WRAP_CONTENT`, gravity TOP|CENTER_HORIZONTAL, offset dari `Bus.offX/offY`. Bila skrin off/AOD/landscape tetingkap **dibuang sepenuhnya** (`attachIsland/detachIsland`) supaya pill tak beku atau lari dari tengah.
2. `Island.kt`: kandungan kad dilukis pada **saiz asas** (`bw x bh`) dalam `requiredSize`, kemudian diskalakan `graphicsLayer` mengikut saiz kad sebenar (`fit = min(w/bw, h/bh)`) supaya kandungan membesar serentak dengan kad (liquid) dan tak terpotong. Saiz kad = saiz asas x `Bus.cardScale`. Spring dipilih oleh `Bus.bounce` (0 lembut, 1 kenyal, 2 jelly).
3. Semua teks UI melalui `L.t("kunci")`. Kunci baru **mesti** ada dalam ketiga-tiga peta `ms`, `en`, `zh`.
4. Tiada Bank App Shield (sengaja dibuang). Jangan tambah semula.
5. Fungsi sedia ada yang mesti terus berfungsi: Face ID scan, panggilan masuk Angkat/Tolak, balas Teks/Suara dengan butang Hantar manual (tiada had 10 saat semasa mendengar), tekan notifikasi untuk buka app, seret untuk buang, tekan lama untuk suara.
6. Haptic: guna `buzz(view, Bus.haptic.value, firm)`; jangan panggil `performHapticFeedback` terus.

## Semakan pantas sebelum commit
```bash
python3 - <<'PY'
import re,glob
d='app/src/main/java/com/aiisland/app/'
used=set(); 
for f in glob.glob(d+'*.kt'): used|=set(re.findall(r'L\.t\("([a-z_0-9]+)"',open(f).read()))
s=open(d+'Strings.kt').read()
for n in ['ms','en','zh']:
    i=s.index('private val %s = mapOf('%n); j=s.index('\n    )\n',i)
    ks=set(re.findall(r'^\s+"([a-z_0-9]+)" to ',s[i:j],re.M))
    print(n,len(ks),'hilang:',sorted(used-ks))
PY
```
Semak juga kurungan `{}` `()` seimbang dalam setiap fail yang diubah.

## Ujian manual selepas pasang (v0.7.0)
- Tetapan > Kapsul & Kad: seret slider saiz kad, tukar gaya bounce, tekan "Cuba kad" (kad besar buka atas app).
- Kad besar: robot kiri (tekan robot = ketawa + getaran lembut), bar bateri & RAM, butang lampu suluh / mod bunyi / mikrofon / buka app.
- Dengar suara: mata & mulut robot ikut kuat suara; bar suara turun naik.
- Panggilan masuk, notifikasi (balas suara & teks), muzik, cas, Face ID masih jalan.
- Skrin off / AOD / landscape: pill hilang, bila balik ia tepat di tengah.

## Isu terbuka / idea seterusnya
- Pastikan update dipasang atas versi lama tanpa uninstall (keystore tetap sudah disahkan sama; jika masih gagal, tambah langkah cetak SHA-256 APK dalam workflow).
- Ringer silent perlu kebenaran "Jangan Ganggu"; tanpa itu butang mod bunyi hanya pusing Berdering/Getar.
- Belum ada: jawapan AI (guna proksi backend untuk kunci API Claude, jangan letak kunci dalam APK), "Hey Mochi", pemasa/stopwatch, navigasi Maps.
- Cadangan: jadikan repo Private; tukar nama/watak sebelum publish.

## Cara kerja dengan pemilik
Bahasa Melayu santai. Beri fail penuh (bukan potongan) dan nyatakan bilangan baris jangkaan. Terangkan langkah GitHub mobile secara ringkas: Add file > Upload files > commit sekali.
