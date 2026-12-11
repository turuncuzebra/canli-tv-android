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
 * v10.60: ana ekran widget'ı.
 *
 * <ul>
 *   <li>Sol liste: radyolar. Dokun → uygulama açılmadan çalar.</li>
 *   <li>Sağ liste: TV kanalları. Dokun → oynatıcı yüzen pencerede (PiP) açılır.</li>
 *   <li>⏯ / ⏹: radyoyu duraklatır, durdurur.</li>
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

    /** Radyo durumu değişince widget yazıları güncellensin. */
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

            // Sol liste: radyo
            Intent radio = new Intent(c, UmayWidgetService.class);
            radio.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            radio.putExtra(UmayWidgetService.EXTRA_KIND, "radio");
            radio.setData(Uri.parse(radio.toUri(Intent.URI_INTENT_SCHEME)));
            v.setRemoteAdapter(R.id.w_list, radio);

            // Sağ liste: TV kanalları
            Intent tv = new Intent(c, UmayWidgetService.class);
            tv.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            tv.putExtra(UmayWidgetService.EXTRA_KIND, UmayWidgetService.KIND_TV);
            tv.setData(Uri.parse(tv.toUri(Intent.URI_INTENT_SCHEME)));
            v.setRemoteAdapter(R.id.w_tvlist, tv);

            // Radyo satırı: yayın
            Intent play = new Intent(c, UmayWidget.class);
            play.setAction(A_PLAY);
            v.setPendingIntentTemplate(R.id.w_list, PendingIntent.getBroadcast(c, 90, play,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE));

            // TV satırı: oynatıcı yüzen pencerede (PiP) açılır
            Intent pip = new Intent(c, PlayerActivity.class);
            pip.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            pip.putExtra("pip", true);
            v.setPendingIntentTemplate(R.id.w_tvlist, PendingIntent.getActivity(c, 91, pip,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE));

            String now = AudioService.nowPlayingName();
            v.setTextViewText(R.id.w_now, now == null ? "" : "🎧 " + now);

            // Veri satırı: TV + radyo + kota yüzdesi
            long tvB = Prefs.todayTvBytes(c), rdB = Prefs.todayRadioBytes(c);
            long used = Prefs.todayBytes(c);
            int lim = Prefs.limitMb(c);
            String data = "📺" + Net.mb(tvB).replace(" MB", "")
                    + "  📻" + Net.mb(rdB).replace(" MB", "")
                    + "  = " + Net.mb(used);
            if (lim > 0) {
                int pct = (int) Math.min(999, Math.round(used * 100.0 / (lim * 1048576L)));
                data += "/" + lim + " MB · %" + pct;
            }
            v.setTextViewText(R.id.w_data, data);

            v.setOnClickPendingIntent(R.id.w_toggle, simple(c, A_TOGGLE, 1));
            v.setOnClickPendingIntent(R.id.w_stop, simple(c, A_STOP, 2));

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
