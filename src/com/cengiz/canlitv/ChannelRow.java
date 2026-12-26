package com.cengiz.canlitv;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * v10.08: kanal listesi satırı MainActivity'den çıkarıldı.
 * v10.79: modern kart görünümü + vektör ikonlar (oynat, onay, yukarı/aşağı).
 */
final class ChannelRow {

    /** Satırdan çıkan eylemler (açma/menü tıklaması MainActivity'nin adapter'ında). */
    interface Host {
        void moveChannel(int pos, int delta);
    }

    private ChannelRow() { }

    static LinearLayout build(Activity a, MainUi ui, final Channel c, final int pos,
                              boolean editMode, boolean selected, final Host host) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(ui.dp(60));
        row.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));

        final int bg = selected ? MainUi.FOCUS : MainUi.CARD;
        row.setBackground(selected ? ui.ring(MainUi.FOCUS, 16) : ui.card(bg, 16));
        // v10.08: kumanda ile satır seçilebilsin (odaklanınca turuncu çerçeve).
        TvFocus.attach(ui, row, bg, 16);

        if (editMode) {
            FrameLayout box = new FrameLayout(a);
            box.setBackground(selected ? ui.accent(8) : ui.rounded(MainUi.SOFT, 8));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ui.dp(28), ui.dp(28));
            clp.setMargins(0, 0, ui.dp(8), 0);
            box.setLayoutParams(clp);
            if (selected) {
                ImageView chk = UmayIcons.view(a, R.drawable.ic_check, 18, Color.WHITE);
                box.addView(chk, new FrameLayout.LayoutParams(ui.dp(18), ui.dp(18), Gravity.CENTER));
            }
            row.addView(box);
        }

        // Kanal numarasi: koyu kutu, turuncu kalin sayi.
        TextView no = new TextView(a);
        no.setText(String.valueOf(c.no));
        no.setTextColor(MainUi.ACCENT);
        no.setTextSize(12);
        no.setTypeface(no.getTypeface(), android.graphics.Typeface.BOLD);
        no.setGravity(Gravity.CENTER);
        no.setBackground(ui.rounded(MainUi.SOFT, 10));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ui.dp(38), ui.dp(32));
        nlp.setMargins(0, 0, ui.dp(10), 0);
        no.setLayoutParams(nlp);
        no.setFocusable(false);
        row.addView(no);

        LinearLayout texts = new LinearLayout(a);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView name = new TextView(a);
        name.setText(c.name);
        name.setTextColor(MainUi.TEXT);
        name.setTextSize(14.5f);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setTypeface(name.getTypeface(), android.graphics.Typeface.BOLD);
        texts.addView(name);

        TextView meta = new TextView(a);
        meta.setTextColor(MainUi.MUTED);
        meta.setTextSize(11);
        meta.setSingleLine(true);
        meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
        int fails = Prefs.fails(a, c.url);
        long ub = Prefs.usage(a, c.url);
        int us = Prefs.secs(a, c.url);
        StringBuilder mb = new StringBuilder(Lang.group(a, c.group));
        if (fails > 0) mb.append("  ·  !");
        if (ub > 0) {
            mb.append("  ·  ").append(Net.mb(ub));
            if (us > 0) mb.append(" (").append(us / 60).append(" dk)");
        }
        meta.setText(mb.toString());
        texts.addView(meta);
        row.addView(texts);

        boolean fav = Prefs.favs(a).contains(c.url);
        if (fav) {
            ImageView star = UmayIcons.view(a, R.drawable.ic_fav, 18,
                    Color.parseColor("#FACC15"));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ui.dp(22), ui.dp(22));
            slp.setMargins(ui.dp(4), 0, ui.dp(6), 0);
            star.setLayoutParams(slp);
            row.addView(star);
        }

        if (editMode) {
            ImageView up = ui.iconTile(R.drawable.ic_up, 32, 16, MainUi.SOFT, 10, MainUi.TEXT);
            LinearLayout.LayoutParams ulp = (LinearLayout.LayoutParams) up.getLayoutParams();
            ulp.setMargins(ui.dp(4), 0, 0, 0);
            up.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { host.moveChannel(pos, -1); }
            });
            row.addView(up);

            ImageView down = ui.iconTile(R.drawable.ic_down, 32, 16, MainUi.SOFT, 10, MainUi.TEXT);
            LinearLayout.LayoutParams dlp = (LinearLayout.LayoutParams) down.getLayoutParams();
            dlp.setMargins(ui.dp(4), 0, 0, 0);
            down.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { host.moveChannel(pos, 1); }
            });
            row.addView(down);
        } else {
            FrameLayout play = new FrameLayout(a);
            play.setBackground(ui.accent(19));
            play.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(38), ui.dp(38)));
            ImageView pi = UmayIcons.view(a, R.drawable.ic_play, 20, Color.WHITE);
            play.addView(pi, new FrameLayout.LayoutParams(ui.dp(20), ui.dp(20), Gravity.CENTER));
            // Süs: satırın kendisi açılır, kumanda bu rozete takılmasın.
            play.setFocusable(false);
            play.setClickable(false);
            row.addView(play);
        }

        return row;
    }
}
