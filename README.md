# Aplikasi RT 01 Jeruk, Kepek

PWA (Progressive Web App) untuk pengurus RT: data warga, iuran, surat, undangan,
**bank sampah dengan sedekah sampah yang menjadi Kas RT**, dan **notulen rapat
yang bisa diketik maupun direkam suaranya**. Semua data tersimpan di HP
masing-masing (localStorage) dan bisa disinkronkan lewat Google Sheets
(Google Apps Script).

Berkas utama hanya tiga: `index.html` (seluruh aplikasi), `sw.js` (service
worker untuk offline + auto-update), dan `manifest.json` (identitas PWA).

## Fitur

**Beranda** — ringkasan Kas RT, jumlah warga lunas/nunggak, sedekah sampah
bulan ini, tombol aksi cepat, dan daftar warga yang perlu ditagih.

**Warga** — data KK (bisa dari foto/PDF KK dengan OCR), pencarian, urutan,
penanda KK Tempel, tabungan bank sampah per KK, dan pencarian golongan darah.

**Iuran** — tandai lunas/nunggak per bulan, catatan kurang/lebih bayar,
reminder WhatsApp (satu-satu atau pilih beberapa warga).

**Sampah (bank sampah → Kas RT)** — tiga jenis pencatatan:
1. **Setoran** — hasil sampah masuk tabungan bank sampah warga.
2. **Sedekah sampah** — hasil sampah warga langsung disedekahkan ke **Kas RT**,
   tidak pernah masuk tabungan pribadi.
3. **Pindahan** — saldo tabungan dipindahkan ke Kas RT, bisa sekaligus
   melunasi iuran bulan berjalan.

Ada **Buku Kas RT** (filter sedekah / pindahan) dan tombol bagikan ringkasan
kas ke WhatsApp.

**Notulen** — buat notulen rapat dengan dua cara:
- **Ketik** seperti biasa.
- **Rekam suara** — memakai SpeechRecognition bawaan HP/browser (Android/Chrome
  mendukung penuh); ucapan langsung menjadi teks di kolom Pembahasan atau
  Keputusan (kolom terakhir yang diketuk). Kalau perangkat tidak mendukung,
  aplikasi memberi tahu dan menyarankan tombol mikrofon di keyboard HP.

Notulen bisa dicetak/PDF dengan kop surat RT, disalin sebagai teks, atau dikirim
ke WhatsApp.

**Lainnya** (menu ⋯ di kanan atas): Surat Pengantar, Undangan Kumpulan,
Pengumuman, Data Keluarga, Laporan Keuangan (PDF/Excel/Word), Pengaturan RT,
dan Keluar.

## Scan Kartu Keluarga

Pembacaan KK dibuat lebih "sensitif" berlapis:

1. **Praporses gambar** — diperbesar sampai lebar ±2200 px, dipertajam
   (unsharp mask), lalu diambang secara **adaptif lokal** (integral image),
   sehingga foto yang gelap di satu sisi / kena bayangan tetap terbaca.
2. **Dua tahap OCR** — tahap pertama membaca semua teks; kalau No. KK atau NIK
   belum lengkap 16 digit, dibaca ulang dengan mode "hanya angka".
3. **Pembacaan isi yang lebih tahan salah** — deret 16 digit dicari walau
   terpisah spasi/titik, nama diambil dari kolom sebelum NIK (dengan cadangan
   kolom sesudahnya), dan alamat digabung dari kolom Alamat + RT/RW + Desa +
   Kecamatan.

Hasil scan selalu ditampilkan di formulir untuk **diperiksa dulu** sebelum
disimpan — angka NIK/No. KK tetap perlu dicek manusia.

## Menjalankan / deploy

Buka `index.html` lewat hosting statis apa pun (GitHub Pages, Netlify, dsb).
Untuk memasang sebagai aplikasi: buka di Chrome/Safari HP → "Add to Home Screen".

Setiap kali `index.html`, `sw.js`, atau `manifest.json` diubah dan di-deploy,
**naikkan angka `CACHE_NAME` di `sw.js`** (mis. `aplikasi-rt-cache-v24`) supaya
HP pengguna mengambil versi terbaru.

## Catatan

- Login dan kata sandi dicek di sisi aplikasi (bukan server) — cukup untuk
  memisahkan tampilan pengurus dan warga di lingkungan RT yang saling percaya.
- Sinkronisasi memakai Google Apps Script (`Code.gs`). Entity `notulen`
  diperlakukan sama seperti `pengumuman`: kalau server belum mengenalnya, data
  tetap aman di HP dan tidak ditimpa saat penarikan data.
