# Changelog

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
