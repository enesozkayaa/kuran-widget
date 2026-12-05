package io.github.enesozkayaa.kuranwidget;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

/** Uygulama ekranı: şimdiki ayet + ayarlar + kaynaklar (assets/index.html). */
public class MainActivity extends Activity {
    static final int IZIN_BILDIRIM = 7;
    WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 21) getWindow().setStatusBarColor(Color.parseColor("#0B2E22"));
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0F3D2E"));
        WebSettings w = web.getSettings();
        w.setJavaScriptEnabled(true);
        w.setDomStorageEnabled(true);
        w.setAllowFileAccess(false);
        web.addJavascriptInterface(new Kopru(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { /* tarayıcı yok */ }
                return true;
            }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
        new Thread(() -> { Zamanlayici.kur(this); Gosterici.durumuUygula(this); Widget.hepsiniGuncelle(this); }).start();
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.evaluateJavascript("window.uyan && uyan()", null);
    }

    @Override public void onRequestPermissionsResult(int k, String[] izinler, int[] sonuc) {
        Gosterici.durumuUygula(this);
        if (web != null) web.evaluateJavascript("window.uyan && uyan()", null);
    }

    boolean bildirimIzni() {
        return Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    class Kopru {
        @JavascriptInterface public String simdiki() { JSONObject o = Icerik.simdiki(MainActivity.this); return o == null ? "null" : o.toString(); }

        @JavascriptInterface public String yeni() {
            JSONObject o = Icerik.yeni(MainActivity.this);
            Widget.hepsiniGuncelle(MainActivity.this);
            Zamanlayici.kur(MainActivity.this);
            return o == null ? "null" : o.toString();
        }

        @JavascriptInterface public String ayarlar() {
            try {
                JSONObject o = new JSONObject();
                for (String k : new String[] { "tur", "kaynak", "siklik", "arapca", "tema", "kilit" }) {
                    String v = Icerik.ayar(MainActivity.this).getString(k, null);
                    if (v != null) o.put(k, v);
                }
                return o.toString();
            } catch (Exception e) { return "{}"; }
        }

        /** Bir ayarı değiştir; gerekiyorsa yeni içerik seçer. Şimdiki içeriği döndürür. */
        @JavascriptInterface public String ayarla(String k, String v) {
            MainActivity a = MainActivity.this;
            Icerik.ayar(a).edit().putString(k, v).commit();
            if ("tur".equals(k) || "kaynak".equals(k)) Icerik.yeni(a);
            if ("siklik".equals(k)) Icerik.ayar(a).edit().putLong("degisti", System.currentTimeMillis()).commit();
            Widget.hepsiniGuncelle(a);
            Zamanlayici.kur(a);
            Gosterici.durumuUygula(a);
            return simdiki();
        }

        @JavascriptInterface public String kaynak() {
            try { return Icerik.oku(MainActivity.this, "veri/kaynak.json"); } catch (Exception e) { return "{}"; }
        }

        @JavascriptInterface public int widgetSayisi() { return Widget.sayi(MainActivity.this); }

        /** Android 8+: "Ana ekrana ekle" penceresi. Desteklenmiyorsa false (elle ekleme anlatılır). */
        @JavascriptInterface public boolean widgetEkle() {
            if (Build.VERSION.SDK_INT < 26) return false;
            AppWidgetManager m = getSystemService(AppWidgetManager.class);
            if (m == null || !m.isRequestPinAppWidgetSupported()) return false;
            return m.requestPinAppWidget(new ComponentName(MainActivity.this, Widget.class), null, null);
        }

        @JavascriptInterface public boolean bildirimIzniVar() { return bildirimIzni(); }

        @JavascriptInterface public void bildirimIzniIste() {
            runOnUiThread(() -> {
                if (bildirimIzni()) return;
                if (!shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                        && Icerik.ayar(MainActivity.this).getBoolean("soruldu", false)) {
                    // İki kez reddedildi: ayar ekranını aç
                    Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    try { startActivity(i); } catch (Exception e) { /* yok */ }
                } else {
                    Icerik.ayar(MainActivity.this).edit().putBoolean("soruldu", true).apply();
                    requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, IZIN_BILDIRIM);
                }
            });
        }

        @JavascriptInterface public void paylas(String yazi) {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, yazi);
                try { startActivity(Intent.createChooser(i, "Paylaş")); } catch (Exception e) { /* yok */ }
            });
        }

        @JavascriptInterface public String surum() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "?"; }
        }
    }
}
