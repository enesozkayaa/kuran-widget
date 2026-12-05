package io.github.enesozkayaa.kuranwidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Zamanı gelince yeni ayet; telefon açılınca / güncellenince zamanlayıcı ve bildirim yeniden kurulur. */
public class Degistir extends BroadcastReceiver {
    static final String DEGISTIR = "io.github.enesozkayaa.kuranwidget.DEGISTIR";

    @Override public void onReceive(final Context c, final Intent i) {
        final PendingResult pr = goAsync();
        new Thread(() -> {
            try {
                if (DEGISTIR.equals(i.getAction())) {
                    Icerik.yeni(c);
                    Widget.hepsiniGuncelle(c);
                } else {
                    Widget.hepsiniGuncelle(c);
                    Gosterici.durumuUygula(c);
                }
                Zamanlayici.kur(c);
            } catch (Exception e) { /* yok */ } finally { pr.finish(); }
        }).start();
    }
}
