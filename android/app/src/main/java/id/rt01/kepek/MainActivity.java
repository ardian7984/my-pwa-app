package id.rt01.kepek;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Base64;
import android.util.Log;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pembungkus APK: menampilkan aplikasi web (index.html) di dalam WebView,
 * meminta izin kamera/mikrofon/berkas/notifikasi saat pertama dibuka, membuka
 * tautan WhatsApp di aplikasi luar, dan menyimpan hasil unduhan (PDF, Word,
 * Excel, gambar) ke folder Download HP lewat jembatan AndroidRT.
 */
public class MainActivity extends Activity {

    // Origin internal WebView: berkas web dibundel di assets/www dan dilayani
    // lewat https supaya localStorage tetap bekerja seperti di browser.
    private static final String ASAL = "appassets.androidplatform.net";
    private static final String URL_MULAI = "https://" + ASAL + "/www/index.html";
    private static final int REQ_FILE = 1001;
    private static final int REQ_IZIN = 1002;

    // Pembaruan otomatis: cek rilis terbaru di GitHub; bila ada versi lebih
    // baru (versionCode di catatan rilis), unduh APK lalu pasang sebagai
    // pembaruan (tanda tangan APK tetap sama, data warga tidak hilang).
    private static final String URL_RILIS_API =
            "https://api.github.com/repos/ardian7984/my-pwa-app/releases/latest";
    private static final String URL_UNDUH_APK =
            "https://github.com/ardian7984/my-pwa-app/releases/latest/download/aplikasi-rt.apk";
    private static final String AKSI_HASIL_PASANG = "id.rt01.kepek.HASIL_PASANG";

    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private Sink sink;
    private File apkTertunda = null;

    private static class Sink {
        OutputStream out;
        Uri uri;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        web = new WebView(this);
        web.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowContentAccess(true);
        s.setAllowFileAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setUserAgentString(s.getUserAgentString() + " AplikasiRT/1.0");

        web.addJavascriptInterface(new Bridge(), "AndroidRT");
        web.setWebChromeClient(new Chrome());
        web.setWebViewClient(new Client());
        web.loadUrl(URL_MULAI);

        mintaIzinAwal();
        daftarkanPenerimaPasang();
        cekPembaruan();
    }

    /* ================= PEMBARUAN OTOMATIS =================
       Aplikasi web (PWA) sudah memperbarui dirinya lewat service worker.
       Untuk APK: tiap kali dibuka, aplikasi mengecek rilis terbaru di GitHub
       (catatan rilis memuat "versionCode: N"). Bila lebih baru dari versi
       terpasang, APK diunduh lalu dipasang lewat PackageInstaller — muncul
       konfirmasi "Perbarui aplikasi?" dari sistem, data tetap utuh. */
    private long versiSekarang() {
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                return getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode();
            }
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private void cekPembaruan() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection c = null;
                try {
                    c = (HttpURLConnection) new URL(URL_RILIS_API).openConnection();
                    c.setConnectTimeout(12000);
                    c.setReadTimeout(15000);
                    c.setRequestProperty("Accept", "application/vnd.github+json");
                    if (c.getResponseCode() != 200) return;
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(c.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String baris;
                    while ((baris = br.readLine()) != null) sb.append(baris).append('\n');
                    br.close();
                    Matcher m = Pattern.compile("versionCode:\\s*(\\d+)").matcher(sb.toString());
                    if (!m.find()) return;
                    long versiServer = Long.parseLong(m.group(1));
                    if (versiServer <= versiSekarang()) return;
                    unduhPembaruan();
                } catch (Exception e) {
                    Log.w("AplikasiRT", "cek pembaruan gagal", e);
                } finally {
                    if (c != null) c.disconnect();
                }
            }
        }).start();
    }

    private void unduhPembaruan() {
        HttpURLConnection c = null;
        try {
            File tujuan = new File(getCacheDir(), "pembaruan-aplikasi-rt.apk");
            c = (HttpURLConnection) new URL(URL_UNDUH_APK).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(15000);
            c.setReadTimeout(60000);
            if (c.getResponseCode() != 200) return;
            InputStream masuk = c.getInputStream();
            FileOutputStream keluar = new FileOutputStream(tujuan);
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = masuk.read(buf)) > 0) keluar.write(buf, 0, n);
            } finally {
                try { masuk.close(); } catch (Exception e) {}
                try { keluar.close(); } catch (Exception e) {}
            }
            pasangPembaruan(tujuan);
        } catch (Exception e) {
            Log.w("AplikasiRT", "unduh pembaruan gagal", e);
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private void pasangPembaruan(final File apk) {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            apkTertunda = apk;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    toast("Ada pembaruan aplikasi. Izinkan pemasangan dari sumber ini dulu ya.");
                    try {
                        Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Exception e) {
                        Log.w("AplikasiRT", "buka pengaturan izin gagal", e);
                    }
                }
            });
            return;
        }
        PackageInstaller.Session sesi = null;
        try {
            PackageInstaller pemasang = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                    PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            int idSesi = pemasang.createSession(params);
            sesi = pemasang.openSession(idSesi);
            OutputStream keluar = sesi.openWrite("base.apk", 0, apk.length());
            InputStream masuk = new FileInputStream(apk);
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = masuk.read(buf)) > 0) keluar.write(buf, 0, n);
                sesi.fsync(keluar);
            } finally {
                try { keluar.close(); } catch (Exception e) {}
                try { masuk.close(); } catch (Exception e) {}
            }
            int flag = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 31) flag |= PendingIntent.FLAG_MUTABLE;
            PendingIntent pi = PendingIntent.getBroadcast(MainActivity.this, 1,
                    new Intent(AKSI_HASIL_PASANG).setPackage(getPackageName()), flag);
            sesi.commit(pi.getIntentSender());
            sesi.close();
            sesi = null;
        } catch (Exception e) {
            Log.w("AplikasiRT", "pasang pembaruan gagal", e);
            if (sesi != null) {
                try { sesi.close(); } catch (Exception ex) {}
            }
        }
    }

    private void daftarkanPenerimaPasang() {
        BroadcastReceiver penerima = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
                        PackageInstaller.STATUS_FAILURE);
                if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    Intent konfirmasi = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                    if (konfirmasi != null) {
                        konfirmasi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        try { startActivity(konfirmasi); } catch (Exception e) {}
                    }
                }
            }
        };
        IntentFilter filter = new IntentFilter(AKSI_HASIL_PASANG);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(penerima, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(penerima, filter);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (apkTertunda != null && apkTertunda.exists()
                && (Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls())) {
            File f = apkTertunda;
            apkTertunda = null;
            pasangPembaruan(f);
        }
    }

    /* Izin saat pertama dibuka: kamera, mikrofon, berkas, notifikasi. */
    private void mintaIzinAwal() {
        List<String> perlu = new ArrayList<>();
        tambahIzin(perlu, Manifest.permission.CAMERA);
        tambahIzin(perlu, Manifest.permission.RECORD_AUDIO);
        if (Build.VERSION.SDK_INT >= 33) {
            tambahIzin(perlu, Manifest.permission.POST_NOTIFICATIONS);
            tambahIzin(perlu, Manifest.permission.READ_MEDIA_IMAGES);
        } else {
            tambahIzin(perlu, Manifest.permission.READ_EXTERNAL_STORAGE);
            if (Build.VERSION.SDK_INT <= 28) {
                tambahIzin(perlu, Manifest.permission.WRITE_EXTERNAL_STORAGE);
            }
        }
        if (!perlu.isEmpty()) {
            requestPermissions(perlu.toArray(new String[0]), REQ_IZIN);
        }
    }

    private void tambahIzin(List<String> daftar, String izin) {
        if (checkSelfPermission(izin) != PackageManager.PERMISSION_GRANTED) daftar.add(izin);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    private class Chrome extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
            if (fileCallback != null) fileCallback.onReceiveValue(null);
            fileCallback = callback;
            try {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "application/pdf"});
                startActivityForResult(Intent.createChooser(intent, "Pilih foto KK atau PDF"), REQ_FILE);
                return true;
            } catch (Exception e) {
                fileCallback = null;
                toast("Tidak bisa membuka pemilih berkas");
                return false;
            }
        }

        @Override
        public void onPermissionRequest(final PermissionRequest request) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    boolean boleh = true;
                    for (String r : request.getResources()) {
                        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)
                                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            boleh = false;
                        }
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)
                                && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                            boleh = false;
                        }
                    }
                    if (boleh) request.grant(request.getResources());
                    else request.deny();
                }
            });
        }
    }

    private class Client extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
            Uri u = req.getUrl();
            if (u == null) return false;
            if (ASAL.equals(u.getHost())) return false;
            String skema = u.getScheme() == null ? "" : u.getScheme();
            if ("http".equals(skema) || "https".equals(skema) || "whatsapp".equals(skema)
                    || "tel".equals(skema) || "sms".equals(skema) || "mailto".equals(skema)) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception e) {
                    toast("Tidak ada aplikasi untuk membuka tautan ini");
                }
                return true;
            }
            return false;
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
            Uri u = req.getUrl();
            if (u == null || !ASAL.equals(u.getHost())) return null;
            String path = u.getPath();
            if (path == null) return null;
            while (path.startsWith("/")) path = path.substring(1);
            try {
                InputStream in = getAssets().open(path);
                String mime = mimeOf(path);
                String enc = (mime.startsWith("text/") || mime.contains("javascript") || mime.contains("json"))
                        ? "UTF-8" : null;
                return new WebResourceResponse(mime, enc, in);
            } catch (IOException e) {
                return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                        null, new ByteArrayInputStream("404".getBytes()));
            }
        }
    }

    private String mimeOf(String path) {
        String p = path.toLowerCase();
        if (p.endsWith(".html") || p.endsWith(".htm")) return "text/html";
        if (p.endsWith(".js")) return "application/javascript";
        if (p.endsWith(".json")) return "application/json";
        if (p.endsWith(".png")) return "image/png";
        if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
        if (p.endsWith(".css")) return "text/css";
        if (p.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    /* Jembatan JS: menyimpan berkas hasil unduhan aplikasi web ke folder
     * Download HP (Android 10+ lewat MediaStore, Android lama lewat berkas
     * langsung). Data dikirim bertahap dalam potongan base64. */
    private class Bridge {
        @JavascriptInterface
        public boolean mulaiSimpan(String nama, String mime) {
            try {
                String aman = (nama == null || nama.isEmpty()) ? "berkas" : nama;
                aman = aman.replaceAll("[^A-Za-z0-9._-]", "_");
                if (aman.isEmpty()) aman = "berkas";
                String jenis = (mime == null || mime.isEmpty()) ? "application/octet-stream" : mime;
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues v = new ContentValues();
                    v.put(MediaStore.Downloads.DISPLAY_NAME, aman);
                    v.put(MediaStore.Downloads.MIME_TYPE, jenis);
                    Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                    if (uri == null) return false;
                    Sink s = new Sink();
                    s.uri = uri;
                    s.out = getContentResolver().openOutputStream(uri);
                    sink = s;
                    return s.out != null;
                }
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (dir != null && !dir.exists()) dir.mkdirs();
                File f = new File(dir, aman);
                Sink s = new Sink();
                s.out = new FileOutputStream(f);
                sink = s;
                return true;
            } catch (Exception e) {
                sink = null;
                return false;
            }
        }

        @JavascriptInterface
        public void tulisSimpan(String b64) {
            Sink s = sink;
            if (s == null || s.out == null || b64 == null) return;
            try {
                s.out.write(Base64.decode(b64, Base64.DEFAULT));
            } catch (Exception e) {
                // abaikan potongan yang gagal; selesaiSimpan tetap menutup berkas
            }
        }

        @JavascriptInterface
        public String selesaiSimpan() {
            Sink s = sink;
            sink = null;
            if (s == null) return "";
            try {
                if (s.out != null) {
                    s.out.flush();
                    s.out.close();
                }
            } catch (Exception e) {
                // tidak perlu apa-apa
            }
            return "";
        }

        /* Notifikasi pengumuman dari halaman web (Notification API tidak ada di
         * WebView) — ditampilkan sebagai notifikasi Android biasa. */
        @JavascriptInterface
        public void notifikasi(final String judul, final String isi) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                        if (nm == null) return;
                        String kanal = "pengumuman";
                        if (Build.VERSION.SDK_INT >= 26) {
                            NotificationChannel ch = new NotificationChannel(
                                    kanal, "Pengumuman RT", NotificationManager.IMPORTANCE_HIGH);
                            ch.setDescription("Pengumuman dan agenda dari pengurus RT");
                            nm.createNotificationChannel(ch);
                        }
                        Intent buka = new Intent(MainActivity.this, MainActivity.class);
                        buka.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        int flag = PendingIntent.FLAG_UPDATE_CURRENT;
                        if (Build.VERSION.SDK_INT >= 23) flag |= PendingIntent.FLAG_IMMUTABLE;
                        PendingIntent pi = PendingIntent.getActivity(MainActivity.this, 1, buka, flag);
                        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                                ? new Notification.Builder(MainActivity.this, kanal)
                                : new Notification.Builder(MainActivity.this);
                        String teks = isi == null ? "" : isi;
                        b.setSmallIcon(android.R.drawable.ic_dialog_info)
                                .setContentTitle(judul == null ? "Pengumuman" : judul)
                                .setContentText(teks)
                                .setStyle(new Notification.BigTextStyle().bigText(teks))
                                .setAutoCancel(true)
                                .setContentIntent(pi);
                        nm.notify((int) (System.currentTimeMillis() % 100000), b.build());
                    } catch (Exception e) {
                        Log.w("AplikasiRT", "notifikasi gagal", e);
                    }
                }
            });
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            if (fileCallback == null) return;
            Uri[] hasil = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                hasil = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(hasil);
            fileCallback = null;
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    private void toast(final String pesan) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(MainActivity.this, pesan, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
