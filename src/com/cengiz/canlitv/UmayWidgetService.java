package com.cengiz.canlitv;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

/**
 * v10.60: widget içindeki iki liste.
 *
 * <p>Soldaki liste radyoları, sağdaki liste TV kanallarını doldurur.
 * Hangi liste olduğu {@link #EXTRA_KIND} ile seçilir.
 */
public class UmayWidgetService extends RemoteViewsService {

    static final String EXTRA_KIND = "kind";
    static final String KIND_TV = "tv";

    @Override public RemoteViewsFactory onGetViewFactory(Intent intent) {
        String kind = intent == null ? null : intent.getStringExtra(EXTRA_KIND);
        return new Factory(getApplicationContext(), KIND_TV.equals(kind));
    }

    private static final class Factory implements RemoteViewsFactory {

        private final Context c;
        private final boolean tv;
        private final List<String> names = new ArrayList<String>();
        private final List<String> urls = new ArrayList<String>();
        private final List<Integer> idx = new ArrayList<Integer>();

        Factory(Context c, boolean tv) { this.c = c; this.tv = tv; }

        @Override public void onCreate() { load(); }

        @Override public void onDataSetChanged() { load(); }

        private void load() {
            names.clear();
            urls.clear();
            idx.clear();
            try {
                if (tv) {
                    List<Channel> all = ChannelRepo.all(c);
                    int n = Math.min(all.size(), 80);
                    for (int i = 0; i < n; i++) {
                        Channel ch = all.get(i);
                        names.add(ch.name);
                        urls.add(ch.url);
                        idx.add(i);
                    }
                } else {
                    RadioRepo.ensure(c);
                    int n = Math.min(RadioRepo.NAMES.size(), 60);
                    for (int i = 0; i < n; i++) {
                        names.add(RadioRepo.NAMES.get(i));
                        urls.add(RadioRepo.URLS.get(i));
                        idx.add(i);
                    }
                }
            } catch (Throwable ignored) { }
        }

        @Override public int getCount() { return names.size(); }

        @Override public RemoteViews getViewAt(int pos) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_item);
            if (pos < 0 || pos >= names.size()) return v;
            v.setTextViewText(R.id.w_item, (tv ? "📺 " : "📻 ") + names.get(pos));
            Intent fill = new Intent();
            fill.putExtra("url", urls.get(pos));
            fill.putExtra("name", names.get(pos));
            fill.putExtra("index", idx.get(pos));
            v.setOnClickFillInIntent(R.id.w_item, fill);
            return v;
        }

        @Override public RemoteViews getLoadingView() { return null; }

        @Override public int getViewTypeCount() { return 1; }

        @Override public long getItemId(int pos) { return pos; }

        @Override public boolean hasStableIds() { return true; }

        @Override public void onDestroy() { names.clear(); urls.clear(); idx.clear(); }
    }
}
