# Changelog

## v1.0.4 (versionCode 104) · 2026-12-25
Pembetulan: **panel notifikasi susah ditarik** pada sesetengah telefon (dilaporkan oleh pengguna MIUI 13).
- **Punca:** sejak v1.0.0, kapsul duduk dalam tetingkap lut sinar yang hampir selebar skrin, dan kawasan kosongnya menelan sentuhan pada status bar.
- **Sentuhan diasingkan daripada lukisan:** hanya kapsul, buih dan kad menerima sentuhan. Status bar dan app di sekelilingnya boleh disentuh seperti biasa, walaupun kad sedang terbuka.
- **Leret turun atas kapsul** juga buka panel. Pada Android lama (diuji pada Android 11): separuh kiri buka notifikasi, separuh kanan buka Quick Settings. Pada Android 12, 13 dan 14, sistem telefon sendiri yang membuka panel. Had yang diketahui: kalau tarikan bermula tepat atas kapsul, panel kadang-kadang tertutup semula. Tarik dari sebelah kapsul tidak terjejas.
- **Tekan di luar kad** masih menutup kad yang kau buka, dan app di bawah turut menerima sentuhan itu. Kad yang kembang sendiri (notifikasi, lagu, cas) kekal, supaya ia tak hilang semasa menaip.
- **Tetapan › Projek › Lapor masalah:** salin model telefon, versi Android, versi Mochi dan tetapan kapsul. Tiada apa-apa dihantar sendiri.
- **Jimat bateri:** animasi mata hanya hidup semasa berkelip atau menjeling.
- **Ujian automatik** (`uji/`): setiap perubahan dicuba pada telefon maya Android 11, 12, 13 dan 14.

## v1.0.3 (versionCode 103) · 2026-12-22
Pembetulan DND lebih ketat (notifikasi masih muncul semasa DND pada sesetengah telefon, cth ColorOS/OxygenOS).
- **Lalai baru "Sorok semua":** bila Jangan Ganggu hidup, tiada notifikasi langsung muncul di island. Panggilan yang dibenarkan berdering tetap muncul.
- **"Pengecualian":** hanya notifikasi yang dibenarkan DND *dan* yang sistem sendiri akan pop up.
- **"Mati":** island abaikan DND.
- DND dikesan daripada dua sumber (NotificationManager + listener) kerana sesetengah telefon melaporkannya berbeza.
- Tetapan › Aktiviti hidup kini tunjuk status DND semasa ("Sekarang: Jangan Ganggu HIDUP").

## v1.0.2 (versionCode 102) · 2026-12-22
Pembetulan: **mod Jangan Ganggu (DND) kini dihormati** (dilaporkan oleh pengguna).
- Notifikasi dan panggilan masuk yang disekat DND **tidak lagi muncul** di island. Keputusan diambil daripada sistem Android sendiri, jadi pengecualian DND kau (kenalan berbintang, panggilan berulang, app yang dibenarkan) tetap jalan.
- Semasa DND, kad **tidak kembang sendiri** untuk lagu baru, navigasi atau cas. Aktiviti hidup (muzik, pemasa, muat turun, Maps) masih duduk senyap dalam kapsul.
- Suis baru: **Tetapan › Aktiviti hidup › Ikut Jangan Ganggu** (hidup secara lalai).

## v1.0.1 (versionCode 101) · 2026-12-21
Kad besar baru: **"Robot besar"** (gabungan Pusat Kawalan + Mochi Bercakap).
- **Mochi besar di kiri** dengan cahaya warna mood dan cip mood. Tekan = Mochi ketawa dan melompat; tekan lama = buka app.
- **Mochi bercakap** ikut keadaan sebenar telefon: pemasa/jam randik, lampu suluh, cas & bateri penuh, bateri lemah, lagu sedang main, mod senyap, dan waktu (pagi, petang, malam, lewat malam). Komen bertukar dengan animasi.
- Jam besar + bar Bateri dan RAM.
- **4 butang pil berlabel** yang bertukar warna bila hidup: Lampu, mod bunyi (Berdering/Getar/Senyap), Pemasa (tunjuk masa mengira turun) dan Suara.

## v1.0.0 (versionCode 100) · 2026-12-20
Reka bentuk semula penuh: kapsul dan app.

**Kapsul**
- **Tak melompat lagi:** tetingkap overlay saiz tetap semasa animasi (dulu diubah saiz setiap frame).
- **Tiada kotak hitam kosong:** isi lama pudar 120 ms, isi baru masuk dengan kesan kabur → jelas + skala, serentak dengan bentuk.
- **Spring ala iOS** (redaman 0.82, respon 0.42 s) jadi lalai; pilihan Lembut / iOS / Jelly.
- **Wajah Mochi jadi dua mata bercahaya** dalam kapsul: berkelip, menjeling, ^ ^ bila gembira, garis bila tidur, ikut suara bila mendengar.
- **Buih kedua dengan kesan cecair (goo)** pada Android 12+.
- **Tekan di luar kad untuk tutup**, macam iOS.

**App**
- Reka bentuk baru: latar grafit, kad lembut, bar navigasi terapung, peralihan tab beranimasi, kad muncul satu-satu.
- **Menu:** kad utama dengan robot terapung, cincin Bateri/RAM/CPU, kad "Sedang berjalan" dengan kawalan (muzik, pemasa, muat turun, Maps).
- **Sembang AI:** gaya chat, cadangan pantas, mikrofon, arahan tempatan (set pemasa, jam randik, lampu suluh, bateri).
- **Alat:** senarai hitam app dengan ikon, jubin Pemasa / Lampu suluh / Mod bunyi / Jam randik.
- **Tetapan:** Kemas kini (paling atas), pratonton kapsul langsung, aktiviti hidup, Cuba kad, bahasa, kebenaran, Projek (GitHub, Tentang Mochi).

**Kemas kini dalam app**
- Semak GitHub setiap 3 jam (boleh dimatikan) atau tekan "Semak sekarang". Versi baru = flash di kapsul + butang Pasang.
- Muat turun APK dari release dan buka skrin pasang. Kebenaran baru: `INTERNET`, `REQUEST_INSTALL_PACKAGES`.

## v0.9.0 (versionCode 90) · 2026-12-20
- **Muat turun / progress** (baru): mana-mana notifikasi dengan bar progress (1DM, ADM, Play Store, upload WhatsApp) jadi aktiviti hidup: cincin biru + peratus dalam kapsul; kad dengan ikon app, nama fail, bar dan butiran; tanda betul hijau "Siap" bila tamat.
- **Navigasi Google Maps / Waze** (baru): anak panah belok (dari Maps) + jarak dalam kapsul; kad dengan arahan, masa tiba dan butang Tamat/Buka. Kembang sekejap bila navigasi bermula.
- **Tetapan > Aktiviti hidup**: suis hidup/mati untuk panggilan, pemasa, muzik, cas, muat turun dan navigasi.
- **Tetapan > Cuba kad**: lihat terus setiap kad (panggilan palsu, pemasa 10 s, notifikasi, flash senyap, muat turun, Maps).
- Keutamaan kapsul: panggilan > navigasi > pemasa > muat turun > muzik > cas.
- Workflow: bila release GitHub diterbitkan, APK (`Mochi_Dynamic_Island.apk`) dilampirkan secara automatik.

## v0.8.0 (versionCode 80) · 2026-12-07
Reka bentuk semula gaya iOS Dynamic Island dengan kelainan Mochi.

- **Kapsul aktiviti hidup**: kapsul melebar bila ada aktiviti; kiri ikon (gagang hijau, cincin pemasa oren, kulit album), kanan nilai (masa panggilan, baki pemasa, gelombang muzik). Bila tiada aktiviti, robot Mochi kekal di kiri.
- **Buih aktiviti kedua**: bila dua aktiviti serentak (cth muzik + pemasa), buih bulat kecil muncul di kanan. Leret kapsul untuk tukar; tekan buih untuk buka.
- **Pemasa & jam randik** (baru): butang dalam kad besar; pilih 1/3/5/10/15/30 min. Kad pemasa: +1 min, jeda/sambung, tutup. Bila tamat: flash, getaran dan bunyi penggera 5 saat (berjalan walau skrin mati).
- **Panggilan sedang berjalan** (baru): masa hijau dalam kapsul; kad dengan butang tamat merah.
- **Panggilan masuk**: kad nipis gaya iOS dengan butang bulat merah/hijau.
- **Banner notifikasi**: ikon app sebenar, nama app, tajuk tebal, robot kecil mengintai; butang Suara/Teks.
- **Flash ringkas**: mod bunyi, fon kepala, Jangan Ganggu dengan ikon & warna; amaran **bateri lemah** pada 20% dan 10%.
- **Kad besar (INFO)**: jam & tarikh besar, bateri/RAM, 6 butang pantas (lampu suluh, mod bunyi, pemasa, jam randik, mikrofon, app).
- **Muzik**: bar kemajuan putih, masa berbaki, butang tanpa latar macam iOS.
- **Cas & Face ID**: kad cas lebar dengan glif bateri hijau; Face ID jadi kad segi empat.
- **Kelainan Mochi**: cahaya tepi berdenyut ikut warna aktiviti (Tetapan > Kapsul & Kad > Cahaya tepi).
- Kebenaran baru: `VIBRATE`, `USE_EXACT_ALARM` (penggera pemasa tepat).

## v0.7.0 (versionCode 70) · 2026-12-04
- Tandatangan APK dikunci pada `signing/debug.keystore` dalam Gradle; workflow cetak SHA-256 untuk semakan.
- `quadraticBezierTo` (lapuk) ditukar ke `quadraticTo`.
