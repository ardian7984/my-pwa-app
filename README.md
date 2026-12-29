# Aplikasi RT 01 Jeruk, Kepek

PWA (Progressive Web App) untuk pengurus RT: data warga, iuran, surat, undangan,
**bank sampah dengan sedekah sampah yang menjadi Kas RT**, dan **notulen rapat
yang bisa diketik maupun direkam suaranya**. Semua data tersimpan di HP
masing-masing (localStorage) dan bisa disinkronkan lewat Google Sheets
(Google Apps Script).

Berkas utama hanya tiga: `index.html` (seluruh aplikasi), `sw.js` (service
worker untuk offline + auto-update), dan `manifest.json` (identitas PWA).

**Tautan siap dibagikan ke warga** (lihat juga `tautan.md`):

- Aplikasi web (PWA): https://ardian7984.github.io/my-pwa-app/
- Unduh APK Android langsung:
  https://github.com/ardian7984/my-pwa-app/releases/latest/download/aplikasi-rt.apk
- Semua rilis APK: https://github.com/ardian7984/my-pwa-app/releases

## APK Android siap pasang

Folder `android/` berisi pembungkus Android (WebView) yang **membundel** seluruh
aplikasi web ke dalam APK, jadi warga cukup mengunduh lalu memasangnya tanpa
mengatur apa pun: URL & token sinkronisasi, profil RT, dan pengaturan bawaan
sudah terisi otomatis (berkas `index.html` ikut di dalam APK).

APK dibangun otomatis oleh GitHub Actions (`.github/workflows/android-apk.yml`)
setiap kali `index.html`/`sw.js`/isi `android/` berubah di branch `main`:

- Buka tab **Actions** → **Bangun APK Android** → pilih run terbaru →
  unduh **Artifacts → Aplikasi-RT-APK** (`aplikasi-rt.apk`).
- Di HP Android: buka berkas APK itu, izinkan pemasangan dari sumber ini bila
  diminta, lalu pasang dan buka aplikasinya. Saat pertama dibuka, aplikasi
  meminta izin kamera, mikrofon, berkas, dan notifikasi.
- Berkas yang diunduh dari aplikasi (PDF, Word, Excel, gambar) tersimpan di
  folder **Download** HP; tautan WhatsApp dibuka di aplikasi WhatsApp.

### Tanda tangan tetap & pembaruan otomatis

- APK ditandatangani dengan **kunci tetap** `android/aplikasi-rt.jks` (dibuat
  sekali oleh workflow dan disimpan di repo, kata sandi `aplikasirt123`) —
  jadi APK baru bisa dipasang sebagai **pembaruan** di atas aplikasi lama,
  data warga tidak hilang. Jangan hapus/ubah berkas kunci itu.
- Nomor versi naik otomatis setiap build (versionCode = nomor run Actions).
- **Android**: saat dibuka, aplikasi mengecek rilis terbaru di GitHub; bila ada
  versi lebih baru, APK diunduh lalu muncul konfirmasi "Perbarui aplikasi?"
  (pada pembaruan pertama kali mungkin diminta izin "pasang dari sumber ini").
- **PWA**: sudah memperbarui sendiri lewat service worker (network-first +
  reload otomatis saat ada versi baru).
- Catatan: APK lama yang ditandatangani dengan kunci debug pernah berbeda
  tanda tangannya, jadi perlu **hapus & pasang sekali** ke APK bertanda tangan
  tetap ini; setelah itu pembaruan berjalan mulus.

## Fitur

**Beranda** — ringkasan Kas RT, jumlah warga lunas/nunggak, sedekah sampah
bulan ini, tombol aksi cepat, dan daftar warga yang perlu ditagih.

**Warga** — data KK (bisa dari foto/PDF KK dengan OCR), pencarian, urutan,
penanda KK Tempel, tabungan bank sampah per KK, dan pencarian golongan darah.

**Iuran** — tandai lunas/nunggak per bulan, catatan kurang/lebih bayar,
reminder WhatsApp (satu-satu atau pilih beberapa warga). Begitu iuran ditandai
lunas, aplikasi menawarkan **kuitansi pembayaran**: nomor otomatis (urut per
tahun), kop RT, nama & No KK warga, bulan iuran, jumlah dibayar, keterangan
kurang/lebih bayar, serta tanda tangan bendahara dan ketua — bisa dicetak/PDF,
diunduh Word, atau dikirim ke WhatsApp.

**Sampah (bank sampah → Kas RT)** — tiga jenis pencatatan:
1. **Setoran** — hasil sampah masuk tabungan bank sampah warga.
2. **Sedekah sampah** — hasil sampah warga langsung disedekahkan ke **Kas RT**,
   tidak pernah masuk tabungan pribadi.
3. **Pindahan** — saldo tabungan dipindahkan ke Kas RT, bisa sekaligus
   melunasi iuran bulan berjalan.

Ada **Buku Kas RT** (filter sedekah / pindahan / pengeluaran), pencatatan
**pengeluaran Kas RT** (santunan/sosial, ATK, listrik & kebersihan, perbaikan,
lain-lain) yang mengurangi saldo, dan tombol bagikan ringkasan
kas ke WhatsApp.

**Notulen** — buat notulen rapat dengan dua cara:
- **Ketik** seperti biasa.
- **Rekam suara** — memakai SpeechRecognition bawaan HP/browser (Android/Chrome
  mendukung penuh); ucapan langsung menjadi teks di kolom Pembahasan,
  Keputusan, atau Tindak lanjut (kolom terakhir yang diketuk). Bisa **dijeda
  lalu dilanjut** tanpa kehilangan teks. Kalau perangkat tidak mendukung,
  aplikasi memberi tahu dan menyarankan tombol mikrofon di keyboard HP.

Notulen kini juga punya (terinspirasi pola aplikasi notulen/dikte *OpenWhispr*,
dengan mesin sendiri dan tetap tanpa server):
- **Kamus nama & istilah** — nama pengurus/warga dan istilah RT otomatis
  membetulkan salah dengar; bisa ditambah manual.
- **Perintah suara** — ucapkan "koma", "titik", "titik dua", "tanda tanya",
  "tanda seru", atau "baris baru" saat mendikte.
- **Rapikan teks** — buang kata pengisi (eee, ehm, anu), rapikan spasi, tanda
  baca, kapitalisasi, dan betulkan nama lewat kamus.
- **Susun otomatis** — memilah kalimat menjadi Pembahasan, Keputusan, dan
  Tindak lanjut, lalu ketiganya ikut ke PDF/Word/WA.

Notulen bisa dicetak/PDF dengan kop surat RT, disalin sebagai teks, diunduh
sebagai Word (.docx), atau dikirim ke WhatsApp.

**Berita Lelayu (kematian)** — menu pengurus ⋯ → Berita Lelayu. Satu kali
mengisi formulir (nama, jenis kelamin, usia, hari & tanggal meninggal dunia,
jam, tempat, alamat duka, hari & tanggal pemakaman, jam, tempat pemakaman,
istri/suami, anak & menantu, cucu-cucu, keluarga yang berduka, dan foto
almarhum/ah yang menggantikan gambar foto bawaan) langsung menghasilkan **dua
lampiran** sekaligus:
1. **Poster berita lelayu** — desain hijau-krem dengan kaligrafi, foto bulat
   berhias bunga, nama besar, hari & tanggal meninggal dunia, doa, tempat &
   waktu pemakaman, dan daftar keluarga. Bisa disimpan sebagai gambar.
2. **Surat resmi "Pawartos Lelayu"** ke kelurahan — berkop RT, berisi data
   yang sama (ditulis manual di formulir) dengan tata letak senada.

Keduanya tercetak dalam satu PDF (2 halaman), bisa diunduh Word, atau dikirim
ke WhatsApp sebagai teks siap kirim.

## PDF, Word, dan WhatsApp (surat, undangan, pengumuman, notulen)

Setiap dokumen punya tombol yang sama:

- **🖨️ PDF / Cetak** — aplikasi membuat berkas PDF sendiri di HP (tanpa
  library, tanpa internet), lalu menyerahkannya ke **menu bagikan HP**. Di
  menu itu ada **Cetak** (AirPrint) dan **Simpan ke File** untuk menyimpan
  PDF-nya; berkas PDF-nya juga bisa langsung dikirim ke WhatsApp sebagai
  lampiran. Ini dipakai karena `window.print()` **tidak melakukan apa pun** di
  iPhone saat aplikasi dibuka dari Home Screen (mode standalone).
- **📄 Unduh Word (.docx)** — file Word asli dibuat **di HP sendiri, tanpa
  internet** (ZIP + WordprocessingML ditulis langsung oleh aplikasi), jadi bisa
  dibuka, **diimpor**, dan diedit di Microsoft Word, WPS, atau Google Docs.
  Kop surat ikut persis: **logo RT di kiri**, teks rata tengah, **aksara Jawa**
  sebagai gambar di antara nama kelurahan dan nama RT, serta garis ganda di
  bawah kop (gambar disimpan di dalam paket `.docx` pada `word/media/`).
- **💬 Kirim ke WA** — teks rapi siap ditempel/dikirim ke grup warga.

Pengumuman sekarang punya pratinjau sendiri (kop surat + isi + tanda tangan),
jadi bisa dicetak, jadi PDF, atau dijadikan Word — bukan hanya teks WA.

**Lainnya** (menu ⋯ di kanan atas): Surat Pengantar, Undangan Kumpulan,
Pengumuman, Data Keluarga, Laporan Keuangan (PDF/Excel/Word), Pengaturan RT,
dan Keluar.

## Sinkronisasi cepat

- **Kirim langsung**: setiap perubahan (warga, iuran, surat, undangan,
  pengumuman, notulen, profil) langsung dikirim ke Google Sheets tanpa menunggu
  jadwal; perubahan yang terjadi berdekatan digabung dalam **satu permintaan**
  (format `batch`, maks. 25 perubahan per permintaan). Bila server `Code.gs`
  belum mengenal format `batch`, aplikasi otomatis mengirim satu per satu lalu
  mengingatnya.
- **Tarik lebih sering**: data terbaru ditarik tiap **10 detik** saat aplikasi
  tampil di layar, dan langsung ditarik setiap kali aplikasi dibuka atau dibawa
  ke depan. Polling berhenti saat aplikasi di belakang layar.
- **Terakhir tersinkron**: waktu sinkron terakhir ditampilkan di Beranda
  ("Tersinkron 2 menit lalu") dan di Pengaturan; diperbarui berkala.
- **Tetap offline**: bila internet putus, perubahan diantre dan dikirim otomatis
  begitu internet kembali (lalu data terbaru langsung ditarik).

## Masuk dengan PIN & sidik jari/Face ID

- Layar masuk memakai **papan angka PIN** (bukan username/password): semua
  warga memakai PIN **1111**, Pengurus RT memakai PIN **202701**.
- Pengurus bisa mengganti kedua PIN di **Pengaturan RT → PIN Masuk** (4–8 angka).
- Bila HP mendukung, tersedia tombol **Buka dengan sidik jari / Face ID**
  (WebAuthn). Pada login pertama lewat PIN, aplikasi menawarkan sekali untuk
  mendaftarkannya; tombolnya lalu muncul di layar masuk.
- Sesi (peran terakhir) tersimpan di HP, jadi saat aplikasi dibuka lagi cukup
  memasukkan PIN.
- PIN dan kredensial diperiksa di HP sendiri (bukan server) — cukup untuk
  memisahkan tampilan pengurus dan warga di lingkungan RT yang saling percaya.

## Notifikasi pengumuman & agenda terdekat

- **Izin notifikasi** diminta sekali saat aplikasi dibuka (di iPhone bisa
  diminta pada sentuhan pertama layar karena Safari mensyaratkan sentuhan).
- Setiap pengumuman baru dari pengurus memunculkan **notifikasi HP** warga
  (lewat Service Worker / Android di dalam APK). Pengumuman yang sudah pernah
  dibunyikan dicatat supaya tidak dobel.
- **Konfirmasi kehadiran acara** — pada pengumuman yang ditandai acara, warga
  menekan **✅ Hadir** (dengan jumlah orang) atau **❌ Tidak hadir**, dan bisa
  mengubahnya kapan saja. Jawaban disimpan per HP dan ikut sinkron, sehingga
  pengurus melihat jumlah & daftar nama yang hadir di kartu acara dan Agenda
  Terdekat, dengan tombol **Salin daftar hadir**.

- Pengurus bisa menandai pengumuman sebagai **acara** (tanggal & jam). Acara
  yang belum lewat tampil di **Agenda terdekat** di Beranda (dan halaman
  Laporan untuk akun warga) berisi nama acara, tanggal, jam, dan **hitung
  mundur** ("3 hari 2 jam lagi", "Sedang berlangsung", dst.).
- Service worker juga menangani event **push** dan klik notifikasi, sehingga
  bila server Web Push tersedia, pengumuman tetap berbunyi walau aplikasi
  tertutup. Langganan push dibuat otomatis bila browser mendukung.

## Scan Kartu Keluarga

Pembacaan KK dibuat berlapis, karena KK adalah dokumen paling sulit dibaca
(font kecil, tabel rapat, NIK 16 digit, dan NIK sering tercetak **di baris
terpisah di bawah nama** — bukan di kolom yang sama).

1. **Praporses gambar** — diperbesar sampai ±2400 px lebar, dipertajam, latarnya
   diratakan (bayangan/abu-abu jadi putih), lalu garis tabel panjang dihapus.
   Dihasilkan dua versi: abu-abu berkontras tinggi dan hitam-putih murni.
2. **Beberapa kali baca** — versi abu-abu (mode blok), lalu versi hitam-putih
   (mode kolom), lalu gambar diputar 90°/270°/180° bila tidak ada anggota
   terbaca, lalu mode "hanya angka" untuk deret NIK, lalu bagian kop saja untuk
   No. KK. Semua hasil digabung; tahap tambahan hanya jalan bila perlu.
3. **Penyusunan data**
   - Nama dan NIK yang tercetak di baris berbeda **dipasangkan** (nomor urut,
     lalu urutan blok).
   - Jarak antarkolom (2+ spasi) dipakai sebagai penanda batas kolom; tempat
     lahir, agama, jenis kelamin, dan kata kolom dibuang dari nama.
   - No. KK dibaca dari kop (termasuk angka berhuruf hias) dengan pemungutan
     suara; nomor KK tidak bisa lagi tertukar menjadi NIK anggota.
   - Status hubungan keluarga (Kepala Keluarga/Istri/Anak/…) diambil dari tabel
     kedua dan dicocokkan per nomor urut, bukan per urutan teks.
4. **Validasi NIK** — 16 digit, tanggal lahir masuk akal (hari 1–31, perempuan
   +40), potongan yang terpisah spasi digabung, salah baca O/I/S/B/Z/G
   diperbaiki, dan NIK dicocokkan dengan kolom tanggal lahir & jenis kelamin.

Hasil scan selalu ditampilkan di formulir untuk **diperiksa dulu** sebelum
disimpan — angka NIK/No. KK tetap perlu dicek manusia.

### Halaman uji pembaca KK

`selftest.html` menjalankan pembaca KK dengan empat contoh teks OCR (NIK di
baris terpisah, kolom berjarak ganda, nama+NIK menyatu, dan NIK terpotong +
salah baca O/I). Buka `/selftest.html` di hosting yang sama; setiap pemeriksaan
menampilkan PASS/GAGAL. Halaman ini memakai `index.html?raw=1` supaya selalu
menguji berkas terbaru, bukan salinan dari cache.

`dokcheck.html` menguji pembuat file Word (.docx): struktur ZIP, CRC tiap entri,
keabsahan XML `word/document.xml`, dan apakah isi surat (kop, nomor, tabel NIK,
bold, garis bawah, ukuran A4) benar-benar ikut tertulis. Semua pemeriksaan harus
PASS.

`pdfcheck.html` menguji mesin PDF: header `%PDF-1.4`, tabel `xref` (setiap
offset harus menunjuk objek yang benar), panjang tiap `/Length` stream,
jumlah halaman, teks yang harus ada di dalam berkas, footer nomor halaman, dan
penambahan halaman otomatis untuk dokumen panjang. Halaman ini juga menyediakan
tombol unduh hasil ujinya supaya bisa dibuka di pembaca PDF.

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
