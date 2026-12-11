package com.cengiz.canlitv;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

/**
 * v10.55: widget içindeki kaydırılabilir radyo listesi.
 *
 * <p>Widget'ın kendi penceresi yok; liste bu servis üzerinden doldurulur.
 * Satıra dokununca {@link UmayWidget#A_PLAY} yayını gider ve radyo arka planda çalar.
 */
public class UmayWidgetService extends RemoteViewsService {

    @Override public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    private static final class Factory implements RemoteViewsFactory {

        private final Context c;
        private final List<String> names = new ArrayList<String>();
        private final List<String> urls = new ArrayList<String>();

        Factory(Context c) { this.c = c; }

        @Override public void onCreate() { load(); }

        @Override public void onDataSetChanged() { load(); }

        private void load() {
            names.clear();
            urls.clear();
            try {
                RadioRepo.ensure(c);
                int n = Math.min(RadioRepo.NAMES.size(), 60);
                for (int i = 0; i < n; i++) {
                    names.add(RadioRepo.NAMES.get(i));
                    urls.add(RadioRepo.URLS.get(i));
                }
            } catch (Throwable ignored) { }
        }

        @Override public int getCount() { return names.size(); }

        @Override public RemoteViews getViewAt(int pos) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_item);
            if (pos < 0 || pos >= names.size()) return v;
            v.setTextViewText(R.id.w_item, "📻 " + names.get(pos));
            Intent fill = new Intent();
            fill.putExtra("url", urls.get(pos));
            fill.putExtra("name", names.get(pos));
            v.setOnClickFillInIntent(R.id.w_item, fill);
            return v;
        }

        @Override public RemoteViews getLoadingView() { return null; }

        @Override public int getViewTypeCount() { return 1; }

        @Override public long getItemId(int pos) { return pos; }

        @Override public boolean hasStableIds() { return true; }

        @Override public void onDestroy() { names.clear(); urls.clear(); }
    }
}
