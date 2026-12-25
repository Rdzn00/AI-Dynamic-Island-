# Mochi Dynamic Island (AI Dynamic Island untuk Android)

Letak fail ini di root repo (`Rdzn00/AI-Dynamic-Island-`). Claude Code akan baca secara automatik.

## Apa app ni
Robot mascot "Mochi" duduk dalam pill di kamera cutout. Pill mengembang jadi kad untuk notifikasi, muzik, panggilan, cas, Face ID, balas suara/teks, dan kad status besar dengan butang pantas. Terinspirasi daripada Coucou (github.com/louis-cfm/coucou). Nama/watak "Mochi" milik penulis Coucou: OK untuk guna peribadi, tukar nama sebelum publish.

- Pakej: `com.aiisland.app`, versi semasa **v1.0.4** (teks versi dibaca terus daripada `versionName` melalui `Updater.installed()`; `versionCode`/`versionName` dalam `app/build.gradle.kts`, **naikkan versionCode setiap keluaran**)
- Stack: Kotlin + Jetpack Compose, minSdk 26, targetSdk/compileSdk 35
- Pemilik hanya ada telefon (tiada PC). Semua kerja melalui GitHub web/mobile + GitHub Actions.

## Build
- GitHub Actions (`.github/workflows/build.yml`): ubuntu-24.04, Java 17, Gradle 8.11.1, SDK 35, `gradle assembleDebug`.
- Tandatangan tetap: `signing/debug.keystore` (alias `androiddebugkey`, password `android`), dikunci terus dalam `signingConfigs` di `app/build.gradle.kts`. **Jangan tukar** supaya update boleh dipasang atas versi lama tanpa uninstall. Workflow cetak SHA-256 APK; mesti `180bc018…aa4016`.
- Sandbox Claude tak boleh compile Kotlin. Semak sendiri dengan baca log Actions.
- `.github/workflows/uji-sentuh.yml` + `uji/uji_sentuh.py`: pasang APK pada telefon maya (API 30, 31, 33, 34) dan cuba sentuhan sebenar. Jalan bila `app/` atau `uji/` berubah pada branch selain `main`. Gambar skrin ada dalam artifact `hasil-uji-api*`. Jangan guna `uiautomator` dalam ujian: ia mematikan AccessibilityService.
- Jangan guna fail base64/patch (disyaki punca akaun GitHub pertama digantung). Hantar fail `.kt` penuh sahaja.

## Peta fail (`app/src/main/java/com/aiisland/app/`)
| Fail | Tugas | Baris (v1.0.0) |
|---|---|---|
| `Island.kt` | UI overlay: lapisan goo + kad (`AnimatedContent` kabur/pudar), mata Mochi (`MochiEyes`), aktiviti hidup, buih kedua, semua kad, cahaya tepi, tekan luar untuk tutup | 2257 |
| `IslandService.kt` | AccessibilityService, tetingkap overlay saiz tetap (`Bus.bigWin`), sensor, suara, ringer/DND/fon, bunyi pemasa, semakan kemas kini setiap 30 min | 563 |
| `Screens.kt` | Skrin app v1.0 (palet `K`): Menu, Sembang AI (arahan tempatan), Alat, Tetapan (Kemas kini paling atas, Kapsul, Aktiviti hidup, Cuba kad, Bahasa, Kebenaran, Projek) | 1431 |
| `Updater.kt` | Kemas kini dalam app: GitHub Releases API, DownloadManager, skrin pasang | 223 |
| `Tests.kt` | Butang Cuba kad: data contoh berkunci `Tests.KEY` | 85 |
| `Clock.kt` | Pemasa & jam randik (`Clock.state`, AlarmManager + Handler), `clockText()` | 143 |
| `Bus.kt` | Keadaan kongsi + prefs `"mochi"`, `LiveCall`, `Progress`, `Nav`, `Flash.icon`, `liveOff`, `bigWin` | 178 |
| `Robot.kt` | Lukisan robot (Canvas) + semua mood (dipakai dalam kad & app) | 275 |
| `Mood.kt` | enum `Mood`, `Phone`, `moodOf()` | 43 |
| `Actions.kt` | `setTorch`, `watchTorch`, `cycleRinger` | 64 |
| `Strings.kt` | Objek `L`: ms/en/zh, `L.t(key, args)`, `L.mood(m)` (266 kunci) | 739 |
| `Theme.kt` | Warna `C`, `glass`, `Ico(kind)` ikon Canvas, `TabBar` terapung | 467 |
| `NotificationService.kt` | Notifikasi, balas, panggilan masuk & berjalan, progress, navigasi, MediaSession | 351 |
| `MainActivity.kt`, `ReplyActivity.kt`, `AppPicker.kt`, `Stats.kt` | Activity utama (tab beranimasi), balas teks, senarai hitam app, statistik | 139/123/170/84 |

Jumlah baris di atas boleh dipakai untuk kesan kandungan berganda (ralat "Conflicting overloads"/"Syntax error" dulu berpunca daripada paste berganda dalam editor GitHub).

## Reka bentuk yang mesti dikekalkan
1. Overlay = `TYPE_ACCESSIBILITY_OVERLAY`, gravity TOP|CENTER_HORIZONTAL, offset dari `Bus.offX/offY` (y tolak `ISLAND_PAD`). **Saiz tetingkap tetap** (jangan `WRAP_CONTENT`, ia buat kapsul melompat): saiz kapsul bila tertutup, `MATCH_PARENT x BIG_WIN_H` bila `Bus.bigWin` (ditetapkan sebelum kad kembang, dibuang 720 ms selepas kad kecut). Tetingkap ini **tembus sentuhan** (`FLAG_NOT_TOUCHABLE`, tajuk `MochiLukisan`).
1b. Sentuhan diterima oleh tetingkap kedua yang lut sinar (`TouchView`, tajuk `MochiSentuh`), sebesar `Bus.touchBox` sahaja, lalu dihantar ke ComposeView. `Island()` menerbitkan `touchBox` daripada saiz **akhir** (bukan animasi). **Jangan** jadikan tetingkap lukisan boleh disentuh: kawasan kosongnya menyekat status bar (bug v1.0.0–v1.0.3, teruk pada Android 11).
1c. Bila skrin off/AOD/landscape tetingkap **dibuang sepenuhnya** (`attachIsland/detachIsland`) supaya pill tak beku atau lari dari tengah.
2. `Island.kt` (v1.0): kandungan setiap mod dilukis pada **saiz akhir** (`sz(m)` = asas x `Bus.cardScale`) dari atas-tengah dan **dipotong oleh bentuk** semasa kembang. Peralihan isi guna `AnimatedContent`: isi lama pudar 120 ms, isi baru masuk dengan kabur 8dp→0 + skala 0.9→1 (lewat 80 ms). Sudut = `min(h/2, 42 x skala)` daripada tinggi semasa (bukan animasi sendiri). Spring `Bus.bounce`: 0 lembut (1.0/200), 1 iOS (0.82/224, lalai), 2 jelly (0.55/260).
3. Semua teks UI melalui `L.t("kunci")`. Kunci baru **mesti** ada dalam ketiga-tiga peta `ms`, `en`, `zh`.
4. Tiada Bank App Shield (sengaja dibuang). Jangan tambah semula.
5. DND (`Bus.dndMode`: 0 mati, 1 pengecualian, 2 sorok semua = lalai): `NotificationService.dndBlocks()` semak DND dari NotificationManager + listener + `Bus.dndNow` (sesetengah OEM tak konsisten). Mod 2 sorok semua notifikasi biasa; mod 1 perlukan `matchesInterruptionFilter()` DAN tiada `SUPPRESSED_EFFECT_PEEK`. Panggilan dibenarkan jika `matchesInterruptionFilter()`. `Island.quiet()` halang kad kembang sendiri bila mod != 0.
5b. Fungsi sedia ada yang mesti terus berfungsi: Face ID scan, panggilan masuk Angkat/Tolak, balas Teks/Suara dengan butang Hantar manual (tiada had 10 saat semasa mendengar), tekan notifikasi untuk buka app, seret untuk buang, tekan lama untuk suara, pemasa/jam randik, panggilan berjalan, buih aktiviti kedua (leret kapsul untuk tukar).
7. Gaya iOS: kapsul melebar `pw + 88` bila ada aktiviti hidup (CALL > NAV > CLOCK > PROGRESS > MUSIC; CHARGE tak melebar; boleh dimatikan melalui `Bus.liveOff`). Kapsul rehat = dua mata Mochi (`MochiEyes`), bukan robot. Buih kedua diletak dengan `offset` dari tengah; kesan goo = `RenderEffect` kabur + ambang alfa pada lapisan bentuk sahaja (API 31+, hanya bila tertutup dan buih ada). Tekan di luar kad = tutup (`Bus.outside`, daripada `FLAG_WATCH_OUTSIDE_TOUCH`), hanya untuk kad yang dibuka pengguna (`byHand`); kad kembang sendiri kekal. Leret turun atas kapsul tertutup = `Bus.openPanel(kanan)` bila jari diangkat; pada Android 12 ke atas sistem membuka panel sendiri daripada tarikan itu (kita terima `ACTION_CANCEL` selepas 30–140 ms, `openPanel` tak dipanggil), dan menutup semula tarikan pendek (160 dp) dengan atau tanpa Mochi. Cahaya tepi dalam `drawWithContent` (baca `pulse.value` dalam fasa lukis sahaja).
8. Kemas kini dalam app bergantung pada repo **public** dan release yang ada aset `.apk` (workflow melampirkannya). Tag `V1.2.3` dibanding dengan `versionName`.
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

## Ujian manual selepas pasang (v1.0.4)
- Buka app Settings telefon. Tarik turun dari status bar betul-betul di sebelah kiri dan kanan kapsul: panel mesti turun.
- Leret turun atas kapsul: panel mesti turun (Android lama: kiri = notifikasi, kanan = Quick Settings).
- Notifikasi WhatsApp sebenar: balas Teks dan Suara, tekan untuk buka app, seret untuk buang (balas tidak diliputi ujian automatik).
- Kad terbuka: tatal app di bawahnya. Kad yang kau buka tertutup, app tetap menatal.
- Tetapan > Projek > Lapor masalah > Salin, kemudian tampal di mana-mana.

## Ujian manual selepas pasang (v1.0.3)
- Hidupkan Jangan Ganggu: Tetapan › Aktiviti hidup patut tulis "Sekarang: Jangan Ganggu HIDUP". Hantar mesej WhatsApp: island TIDAK boleh tunjuk banner (mod Sorok semua). Tukar ke Mati: banner muncul semula.

## Ujian manual selepas pasang (v1.0.0)
- Kapsul: tekan untuk kembang/kecut berkali-kali. Kapsul TIDAK boleh bergerak ke kiri/kanan, dan tiada kotak hitam kosong. Tekan di luar kad untuk tutup.
- Mainkan muzik + mula pemasa: buih tercabut dengan kesan cecair (Android 12+).
- App: tukar tab (gelongsor + pudar), Menu (cincin, Sedang berjalan), Sembang (cuba "Set pemasa 5 min"), Alat (jubin), Tetapan (pratonton kapsul).
- Tetapan > Kemas kini > Semak sekarang: patut kata versi terkini atau tunjuk versi baru + Pasang.

## Ujian manual (v0.9.0)
- Tetapan > Cuba kad: tekan setiap butang (panggilan palsu, pemasa 10 s, notifikasi, flash, muat turun, Maps) dan tengok pulau.
- Muat turun fail sebenar (1DM/ADM/Play Store): cincin biru + peratus dalam kapsul, "Siap" bila tamat.
- Mulakan navigasi Google Maps: kapsul kembang sekejap, kemudian anak panah + jarak; tekan untuk kad.
- Tetapan > Aktiviti hidup: matikan satu aktiviti, pastikan ia hilang dari kapsul.
- Kad besar > butang pemasa: pilih 1 min, kapsul jadi lebar (ikon oren kiri, masa kanan). Tunggu tamat: flash + getar + bunyi. Jam randik: mula, jeda, tutup.
- Mainkan muzik + mula pemasa: buih kecil muncul di kanan; leret kapsul kiri/kanan untuk tukar; tekan buih untuk buka aktivitinya.
- Angkat panggilan: kapsul tunjuk masa hijau; tekan untuk kad dengan butang tamat merah.
- Notifikasi: banner dengan ikon app; tukar mod bunyi: flash ringkas berwarna. Tetapan > Kapsul & Kad > Cahaya tepi ON/OFF.
- Tetapan > Kapsul & Kad: seret slider saiz kad, tukar gaya bounce, tekan "Cuba kad" (kad besar buka atas app).
- Kad besar: robot kiri (tekan robot = ketawa + getaran lembut), bar bateri & RAM, butang lampu suluh / mod bunyi / mikrofon / buka app.
- Dengar suara: mata & mulut robot ikut kuat suara; bar suara turun naik.
- Panggilan masuk, notifikasi (balas suara & teks), muzik, cas, Face ID masih jalan.
- Skrin off / AOD / landscape: pill hilang, bila balik ia tepat di tengah.

## Isu terbuka / idea seterusnya
- Android 12 ke atas: leret turun yang bermula **atas kapsul** kadang-kadang tak kekalkan panel (telefon maya: 125/136 kekal dengan Mochi, 134/136 tanpa Mochi). Sistem mengambil alih tarikan separuh jalan, kemudian menutup panel bila jari diangkat. Sebab itu semakan "leret kapsul ... tak lebih teruk daripada tanpa Mochi" boleh gagal sekali-sekala; jangan longgarkan ujian, cari pembetulan.
- Sekali (commit `dfb00c4`, Android 14) panel telefon maya tersangkut: arahan sistem `expand-settings` pun tak membukanya. Tak berulang dalam 3 larian selepasnya; punca tak diketahui.
- Pastikan update dipasang atas versi lama tanpa uninstall (keystore tetap sudah disahkan sama; jika masih gagal, tambah langkah cetak SHA-256 APK dalam workflow).
- Ringer silent perlu kebenaran "Jangan Ganggu"; tanpa itu butang mod bunyi hanya pusing Berdering/Getar.
- Kad besar (Mode.INFO, `InfoCard`) = susunan "Robot besar": komen Mochi datang dari `mochiSays()` (urutan keutamaan dalam fungsi tu). Tambah situasi baru di situ + kunci `say_*` dalam 3 bahasa.
- Sembang AI kini hanya arahan tempatan (pemasa, jam randik, lampu suluh, bateri) dalam `reply()` di `Screens.kt`.
- Belum ada: jawapan AI (guna proksi backend untuk kunci API Claude, jangan letak kunci dalam APK), "Hey Mochi", rakaman skrin/hotspot sebagai aktiviti hidup. Format notifikasi Maps berbeza ikut versi/bahasa: jika jarak/arahan tertukar, laras `handleNav()`.
- Repo mesti kekal **public** untuk kemas kini dalam app. Tukar nama/watak sebelum publish.

## Cara kerja dengan pemilik
Bahasa Melayu santai. Beri fail penuh (bukan potongan) dan nyatakan bilangan baris jangkaan. Terangkan langkah GitHub mobile secara ringkas: Add file > Upload files > commit sekali.
