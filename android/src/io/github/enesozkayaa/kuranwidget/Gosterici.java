package io.github.enesozkayaa.kuranwidget;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.IBinder;

import org.json.JSONObject;

/**
 * Kilit ekranında görünen ayet bildirimi.
 *  - "kilit" açıksa: sessiz, kalıcı bir bildirim (NO).
 *  - Sıklık "ekranı her açışımda" ise: bu servis çalışır, ekran her açıldığında ayet değişir (bildirimi NO_SERVIS).
 */
public class Gosterici extends Service {
    static final String KANAL = "ayet";
    static final int NO = 1, NO_SERVIS = 2;

    private final BroadcastReceiver ekran = new BroadcastReceiver() {
        @Override public void onReceive(final Context c, Intent i) {
            new Thread(() -> { Icerik.yeni(c); Widget.hepsiniGuncelle(c); }).start();
        }
    };
    private boolean dinliyor = false;

    static boolean acilisModu(Context c) { return "acilis".equals(Zamanlayici.siklik(c)); }
    static boolean kilitAcik(Context c) { return "1".equals(Icerik.ayar(c).getString("kilit", "0")); }

    /** Ayarlara göre servisi başlat/durdur, kilit bildirimini göster/kaldır */
    static void durumuUygula(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        if (acilisModu(c)) {
            nm.cancel(NO);
            Intent i = new Intent(c, Gosterici.class);
            try {
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
            } catch (Exception e) { /* arka plan kısıtı: uygulama açılınca başlar */ }
        } else {
            c.stopService(new Intent(c, Gosterici.class));
            nm.cancel(NO_SERVIS);
            if (kilitAcik(c)) { try { nm.notify(NO, bildirim(c)); } catch (Exception e) { /* izin yok */ } }
            else nm.cancel(NO);
        }
    }

    /** İçerik değişince bildirimi tazele */
    static void guncelle(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        try {
            if (acilisModu(c)) nm.notify(NO_SERVIS, bildirim(c));
            else if (kilitAcik(c)) nm.notify(NO, bildirim(c));
        } catch (Exception e) { /* izin yok */ }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent niyet, int bayrak, int no) {
        Notification b = bildirim(this);
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(NO_SERVIS, b, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(NO_SERVIS, b);
        } catch (Exception e) { stopSelf(); return START_NOT_STICKY; }
        if (!acilisModu(this)) {
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE); else stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!dinliyor) {
            IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(ekran, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(ekran, f);
            dinliyor = true;
        }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (dinliyor) { try { unregisterReceiver(ekran); } catch (Exception e) { /* yok */ } dinliyor = false; }
        super.onDestroy();
    }

    static void kanalKur(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(KANAL) != null) return;
        NotificationChannel k = new NotificationChannel(KANAL, "Kilit ekranında ayet", NotificationManager.IMPORTANCE_DEFAULT);
        k.setDescription("Kilit ekranında ve bildirimlerde günün ayeti / hadisi");
        k.setShowBadge(false);
        k.enableVibration(false);
        k.setSound(null, null);
        k.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(k);
    }

    static Notification bildirim(Context c) {
        kanalKur(c);
        JSONObject o = Icerik.simdiki(c);
        Intent ac = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, ac, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, KANAL) : new Notification.Builder(c);
        nb.setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setContentIntent(pi)
          .setColor(Color.parseColor("#0F3D2E")).setVisibility(Notification.VISIBILITY_PUBLIC)
          .setSmallIcon(Icon.createWithBitmap(simge(c)));
        if (Build.VERSION.SDK_INT < 26) nb.setPriority(Notification.PRIORITY_DEFAULT).setSound(null).setVibrate(null);
        if (o == null) return nb.setContentTitle("Kur'an Widget").setContentText("Ayet yükleniyor…").build();
        boolean hadis = "hadis".equals(o.optString("tip"));
        String tr = o.optString("tr");
        nb.setContentTitle(hadis ? "Hadis-i Şerif" : o.optString("kisa"))
          .setContentText(tr)
          .setStyle(new Notification.BigTextStyle().bigText(tr + "\n— " + o.optString("ref")));
        Notification.Action yeni = new Notification.Action.Builder(
            Icon.createWithBitmap(simge(c)), "⟳ Yenisi", Widget.sonrakiNiyet(c)).build();
        nb.addAction(yeni);
        return nb.build();
    }

    /** Durum çubuğu simgesi: açık Kur'an (rahle üzerinde) — Android beyaz gölge olarak çizer */
    static Bitmap simge(Context ctx) {
        float yo = ctx.getResources().getDisplayMetrics().density;
        int n = Math.max(48, Math.round(24 * yo));
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        float o = n / 24f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE);
        Path y = new Path();
        // sol sayfa
        y.moveTo(11.3f * o, 6.5f * o); y.quadTo(7 * o, 4 * o, 1.5f * o, 5 * o); y.lineTo(1.5f * o, 16.5f * o);
        y.quadTo(7 * o, 15.5f * o, 11.3f * o, 18 * o); y.close();
        // sağ sayfa
        y.moveTo(12.7f * o, 6.5f * o); y.quadTo(17 * o, 4 * o, 22.5f * o, 5 * o); y.lineTo(22.5f * o, 16.5f * o);
        y.quadTo(17 * o, 15.5f * o, 12.7f * o, 18 * o); y.close();
        // rahle ayakları (X)
        y.moveTo(5 * o, 23 * o); y.lineTo(6.8f * o, 23 * o); y.lineTo(12 * o, 18.8f * o); y.lineTo(17.2f * o, 23 * o);
        y.lineTo(19 * o, 23 * o); y.lineTo(13.4f * o, 18.2f * o); y.lineTo(10.6f * o, 18.2f * o); y.close();
        c.drawPath(y, p);
        return b;
    }
}
