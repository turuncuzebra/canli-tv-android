package com.cengiz.canlitv;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * v10.47: ana ekran widget'ı.
 *
 * <p>Widget'ta gerçek video oynatılamaz (Android widget'ı video desteklemez).
 * Bu yüzden widget üç iş yapar:
 * <ul>
 *   <li>Radyo: listeden istasyon seçilir, uygulama açılmadan arka planda çalar.</li>
 *   <li>TV: uygulama açılır, kanal seçilir (video orada oynar).</li>
 *   <li>⏯ / ⏹: çalan yayını duraklatır, durdurur.</li>
 * </ul>
 */
public class UmayWidget extends AppWidgetProvider {

    static final String A_PLAY = "com.cengiz.canlitv.W_PLAY";
    static final String A_TOGGLE = "com.cengiz.canlitv.W_TOGGLE";
    static final String A_STOP = "com.cengiz.canlitv.W_STOP";

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id);
    }

    @Override public void onReceive(Context c, Intent in) {
        super.onReceive(c, in);
        try {
            String a = in == null ? null : in.getAction();
            if (A_PLAY.equals(a)) {
                String url = in.getStringExtra("url");
                String name = in.getStringExtra("name");
                if (url != null) {
                    AudioService.start(c, url, name == null ? "Radyo" : name);
                    // Kural: her işlemden sonra kısa bilgi mesajı.
                    android.widget.Toast.makeText(c, "▶ " + (name == null ? "Radyo" : name) + " çalıyor",
                            android.widget.Toast.LENGTH_SHORT).show();
                }
            } else if (A_TOGGLE.equals(a)) {
                AudioService.toggleStatic();
            } else if (A_STOP.equals(a)) {
                AudioService.stop(c);
                android.widget.Toast.makeText(c, "⏹ Radyo durduruldu",
                        android.widget.Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable ignored) { }
        refreshAll(c);
    }

    /** Radyo durumu değişince widget yazısı güncellensin. */
    public static void refreshAll(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, UmayWidget.class));
            if (ids == null) return;
            for (int id : ids) update(c, m, id);
        } catch (Throwable ignored) { }
    }

    private static void update(Context c, AppWidgetManager m, int id) {
        try {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_umay);
            v.setImageViewResource(R.id.w_logo, c.getApplicationInfo().icon);

            // Radyo listesi: ilk üç istasyon (uygulamadaki sırayla).
            RadioRepo.ensure(c);
            int[] ids = new int[]{R.id.w_r1, R.id.w_r2, R.id.w_r3};
            for (int i = 0; i < ids.length; i++) {
                if (i < RadioRepo.NAMES.size()) {
                    String nm = RadioRepo.NAMES.get(i);
                    String url = RadioRepo.URLS.get(i);
                    v.setTextViewText(ids[i], nm);
                    v.setOnClickPendingIntent(ids[i], playIntent(c, url, nm, 100 + i));
                } else {
                    v.setTextViewText(ids[i], "—");
                }
            }

            String now = AudioService.nowPlayingName();
            v.setTextViewText(R.id.w_now, now == null
                    ? "Radyo seç · uygulamayı açmadan çalar"
                    : "🎧 " + now + " çalıyor");

            v.setOnClickPendingIntent(R.id.w_toggle, simple(c, A_TOGGLE, 1));
            v.setOnClickPendingIntent(R.id.w_stop, simple(c, A_STOP, 2));

            Intent tv = new Intent(c, MainActivity.class);
            tv.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            v.setOnClickPendingIntent(R.id.w_tv, PendingIntent.getActivity(c, 3, tv,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

            m.updateAppWidget(id, v);
        } catch (Throwable ignored) { }
    }

    private static PendingIntent playIntent(Context c, String url, String name, int code) {
        Intent i = new Intent(c, UmayWidget.class);
        i.setAction(A_PLAY);
        i.putExtra("url", url);
        i.putExtra("name", name);
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent simple(Context c, String action, int code) {
        Intent i = new Intent(c, UmayWidget.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
