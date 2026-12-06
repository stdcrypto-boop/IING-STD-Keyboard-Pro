# IING-STD Keyboard Pro 1.0

Fork of [Unexpected Keyboard](https://github.com/Julow/Unexpected-Keyboard) at
commit 561e06208b0e1a04a3a13906aa0e00a4d28edf2a, by Jules Aguillon and contributors.
GPL-3.0 terms apply. See LICENSE, upstream README and the licenses in assets/licenses.
The native cdict library is MIT-licensed. The Indonesian lexicon is CC BY 4.0.

## Penggunaan

- Aktifkan dan pilih keyboard di Pengaturan Android. Paket id.iing.keyboardpro
  terpisah dari Unexpected Keyboard asli dan IING-STD Auto Keyboard.
- Layout otomatis menyediakan QWERTY IING-STD pada profil bahasa Inggris dan
  Indonesia, dengan angka, koma, titik dan tombol terminal yang bisa ditekan langsung.
  Termux otomatis memakai baris kendali di atas. Layout eksplisit yang dipilih
  tetap berlaku. Profil Termux menonaktifkan prediksi dan ekspansi shortcut.
- Tombol clipboard membuka riwayat asli dan daftar pin yang persisten. Salin teks
  ke clipboard Android, lalu pin di halaman data atau di panel keyboard.
- Text Shortcut memperluas kode saat Spasi ditekan di editor teks yang mendukung
  saran. Bidang password dan terminal dikecualikan.
- Prediksi bahasa Indonesia tersedia tanpa unduhan. Koreksi otomatis opsional,
  menggunakan daftar typo konservatif saat kamus lain tidak dipilih.
- Data SwiftKey dapat dipindahkan melalui clipboard Android dan file TSV
  buatan pengguna. Database privat SwiftKey tidak dapat dibaca oleh fork ini.
- Backup JSON mencakup preferensi, tata letak kustom yang tersimpan sebagai
  preferensi, clipboard tersemat, dan shortcut. Riwayat clipboard sementara
  dan file kamus tambahan diimpor ulang secara terpisah. JSON berisi teks
  terbaca, simpan di lokasi pribadi.
- Kamus tambahan dapat dipasang secara offline dari berkas .dict resmi yang
  cocok dengan checksum rilis. Tidak ada izin internet pada aplikasi ini.

## Build

Siapkan JDK 17, SDK 36, Build Tools 35.0.0, NDK 27.3.13750724, Gradle 8.9.
Jika vendor/cdict tidak disertakan, jalankan `git submodule update --init`.
Jalankan `./gradlew testDebugUnitTest assembleDebug` serta
`python3 scripts/test-iing-layouts.py`. Workflow CI tersedia di .github.

## Revisi 1.1

Centang Tambahkan tombol mengendalikan binding tambahan yang berasal dari
layout, bahasa, dan daftar kustom. Melepas centang tidak mengubah tombol
utama yang menjadi bagian layout, seperti Alt, Esc, atau Tab pada layout
IING-STD. Tampilkan simbol gestur kecil hanya mengatur label sudut. Pengaturan
Gestur geser tetap mengatur fungsi gesturnya secara terpisah.

## Revisi 1.2
Toolbar diperkecil pada CandidatesView.set_sizes; ukuran tombol utama tidak diubah. Menu data lanjutan dapat dibuka terpisah. Menu migrasi menjelaskan keterbatasan dan menyediakan impor TSV, bukan migrasi otomatis. Pengaturan label gestur sudah tersedia sejak 1.1.
