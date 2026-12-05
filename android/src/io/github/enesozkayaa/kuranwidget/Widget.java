package io.github.enesozkayaa.kuranwidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONObject;

/** Ana ekran widget'ı: ayet/hadis, ⟳ ile yenisi, dokununca uygulama açılır. */
public class Widget extends AppWidgetProvider {
    static final String SONRAKI = "io.github.enesozkayaa.kuranwidget.SONRAKI";

    @Override public void onUpdate(final Context c, final AppWidgetManager m, final int[] ids) {
        final PendingResult pr = goAsync();
        new Thread(() -> {
            try {
                JSONObject o = Icerik.simdiki(c);
                for (int id : ids) ciz(c, m, id, o);
                Zamanlayici.kur(c);
            } catch (Exception e) { /* yok */ } finally { pr.finish(); }
        }).start();
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle b) {
        ciz(c, m, id, Icerik.simdiki(c));
    }

    @Override public void onReceive(final Context c, Intent i) {
        if (SONRAKI.equals(i.getAction())) {
            final PendingResult pr = goAsync();
            new Thread(() -> {
                try { Icerik.yeni(c); hepsiniGuncelle(c); Zamanlayici.kur(c); }
                catch (Exception e) { /* yok */ } finally { pr.finish(); }
            }).start();
            return;
        }
        super.onReceive(c, i);
    }

    static int sayi(Context c) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, Widget.class)).length;
    }

    /** Bütün widget'ları ve kilit ekranı bildirimini şimdiki içerikle yeniden çiz */
    static void hepsiniGuncelle(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        JSONObject o = Icerik.simdiki(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, Widget.class))) ciz(c, m, id, o);
        Gosterici.guncelle(c);
    }

    static void ciz(Context c, AppWidgetManager m, int id, JSONObject o) {
        if (o == null) return;
        SharedPreferences a = Icerik.ayar(c);
        String tema = a.getString("tema", "koyu");
        boolean arapca = !"0".equals(a.getString("arapca", "1"));
        boolean hadis = "hadis".equals(o.optString("tip"));

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        int arka = "acik".equals(tema) ? R.drawable.arka_acik : "seffaf".equals(tema) ? R.drawable.arka_seffaf : R.drawable.arka_koyu;
        int yazi = "acik".equals(tema) ? Color.parseColor("#1F2A24") : Color.parseColor("#F6EFDC");
        int altin = "acik".equals(tema) ? Color.parseColor("#8A6A10") : Color.parseColor("#D9B43A");
        v.setInt(R.id.kok, "setBackgroundResource", arka);
        v.setTextColor(R.id.meal, yazi);
        v.setTextColor(R.id.arapca, yazi);
        v.setTextColor(R.id.ust, altin);
        v.setTextColor(R.id.yenile, altin);
        v.setTextColor(R.id.alt, altin);

        v.setTextViewText(R.id.ust, hadis ? "Hadis-i Şerif" : "Kur'an-ı Kerim");
        v.setTextViewText(R.id.meal, o.optString("tr"));
        v.setTextViewText(R.id.alt, o.optString("ref"));
        String ar = o.optString("ar");
        if (arapca && !ar.isEmpty()) {
            v.setViewVisibility(R.id.arapca, View.VISIBLE);
            v.setTextViewText(R.id.arapca, ar);
        } else v.setViewVisibility(R.id.arapca, View.GONE);

        Intent ac = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        v.setOnClickPendingIntent(R.id.kok, PendingIntent.getActivity(c, 0, ac, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        v.setOnClickPendingIntent(R.id.yenile, sonrakiNiyet(c));
        try { m.updateAppWidget(id, v); } catch (Exception e) { /* yok */ }
    }

    static PendingIntent sonrakiNiyet(Context c) {
        Intent y = new Intent(c, Widget.class).setAction(SONRAKI);
        return PendingIntent.getBroadcast(c, 1, y, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
