package com.cengiz.canlitv;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;

/**
 * v10.55: ana ekran widget'ı.
 *
 * <ul>
 *   <li>Kaydırılabilir radyo listesi: satıra dokun, uygulama açılmadan çalar.</li>
 *   <li>⏯ / ⏹: çalan yayını duraklatır, durdurur.</li>
 *   <li>📺 TV aç: uygulamayı açar (video orada oynar).</li>
 *   <li>Alt satır: TV + radyo verisi ve kota yüzdesi.</li>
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

            // Kaydırılabilir radyo listesi
            Intent svc = new Intent(c, UmayWidgetService.class);
            svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            svc.setData(Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
            v.setRemoteAdapter(R.id.w_list, svc);
            v.setEmptyView(R.id.w_list, R.id.w_now);

            // Liste satırına dokununca çalacak yayın (şablon)
            Intent play = new Intent(c, UmayWidget.class);
            play.setAction(A_PLAY);
            v.setPendingIntentTemplate(R.id.w_list, PendingIntent.getBroadcast(c, 90, play,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE));

            String now = AudioService.nowPlayingName();
            v.setTextViewText(R.id.w_now, now == null
                    ? "Radyo seç · uygulamayı açmadan çalar"
                    : "🎧 " + now + " çalıyor");

            // Veri satırı: TV + radyo + kota yüzdesi
            long tv = Prefs.todayTvBytes(c), rd = Prefs.todayRadioBytes(c);
            long used = Prefs.todayBytes(c);
            int lim = Prefs.limitMb(c);
            String data = "📺" + Net.mb(tv).replace(" MB", "")
                    + "  📻" + Net.mb(rd).replace(" MB", "")
                    + "  = " + Net.mb(used);
            if (lim > 0) {
                int pct = (int) Math.min(999, Math.round(used * 100.0 / (lim * 1048576L)));
                data += "/" + lim + " MB · %" + pct;
            }
            v.setTextViewText(R.id.w_data, data);

            v.setOnClickPendingIntent(R.id.w_toggle, simple(c, A_TOGGLE, 1));
            v.setOnClickPendingIntent(R.id.w_stop, simple(c, A_STOP, 2));

            Intent tvIntent = new Intent(c, MainActivity.class);
            tvIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            v.setOnClickPendingIntent(R.id.w_tv, PendingIntent.getActivity(c, 3, tvIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

            m.updateAppWidget(id, v);
        } catch (Throwable ignored) { }
    }

    private static PendingIntent simple(Context c, String action, int code) {
        Intent i = new Intent(c, UmayWidget.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
