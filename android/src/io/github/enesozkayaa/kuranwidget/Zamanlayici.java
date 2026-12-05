package io.github.enesozkayaa.kuranwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

/**
 * Ayetin değişme sıklığı. Saat/dakika seçeneklerinde son değişimden itibaren sayar,
 * "gun" seçeneğinde her gece 00:00'da değişir. Telefon uyurken uyandırmaz (pil dostu):
 * ekran açıldığında vakti geçmişse hemen değişir.
 */
final class Zamanlayici {
    static String siklik(Context c) { return Icerik.ayar(c).getString("siklik", "60"); }

    /** dakika cinsinden; 0 = zamanlı değil (elle / ekran açılışı / her gün) */
    static long dakika(String s) {
        try { return Long.parseLong(s); } catch (Exception e) { return 0; }
    }

    static long hedef(Context c) {
        String s = siklik(c);
        long son = Icerik.ayar(c).getLong("degisti", System.currentTimeMillis());
        if ("gun".equals(s)) {
            Calendar k = Calendar.getInstance();
            k.setTimeInMillis(son);
            k.add(Calendar.DAY_OF_YEAR, 1);
            k.set(Calendar.HOUR_OF_DAY, 0); k.set(Calendar.MINUTE, 0); k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0);
            return k.getTimeInMillis();
        }
        long dk = dakika(s);
        return dk > 0 ? son + dk * 60000L : -1;
    }

    static void kur(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(c, Degistir.class).setAction(Degistir.DEGISTIR);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
        long h = hedef(c);
        if (h < 0) return;
        if (h <= System.currentTimeMillis() + 3000) {   // vakti geçmiş: hemen değiştir
            Icerik.yeni(c);
            Widget.hepsiniGuncelle(c);
            h = hedef(c);
        }
        am.set(AlarmManager.RTC, h, pi);
    }
}
