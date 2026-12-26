package com.cengiz.canlitv;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Kaydedilen yayinlar: Movies/TV-Kayitlari klasorunu listeler, dokununca oynatir. */
public class RecordingsActivity extends Activity {

    private static final int BG = MainUi.BG;
    private static final int CARD = MainUi.CARD;
    private static final int TEXT = MainUi.TEXT;
    private static final int MUTED = MainUi.MUTED;

    private final List<String> names = new ArrayList<String>();
    private final List<String> metas = new ArrayList<String>();
    private final List<Uri> uris = new ArrayList<Uri>();
    private final List<String> mimes = new ArrayList<String>();
    private ListView list;
    private TextView empty;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(14), dp(14), dp(14), dp(8));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText(I18n.t(this, "Kayıtlarım"));
        t.setTextColor(TEXT);
        t.setTextSize(20);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        head.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = new TextView(this);
        close.setText(I18n.t(this, "Kapat"));
        close.setTextColor(Color.WHITE);
        close.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable cd = new GradientDrawable();
        cd.setColor(Color.parseColor("#FF7A18"));
        cd.setCornerRadius(dp(16));
        close.setBackground(cd);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        head.addView(close);
        root.addView(head);

        empty = new TextView(this);
        empty.setText(I18n.t(this, "Henüz kayıt yok.\nOynatıcıda kayıt düğmesine bas; kayıt\nMovies / TV-Kayitlari klasörüne gider."));
        empty.setTextColor(MUTED);
        empty.setTextSize(13);
        empty.setPadding(0, dp(24), 0, 0);
        root.addView(empty);

        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(dp(6));
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        AdManager.wrap(this, root);
        askPermission();
        load();
    }

    /**
     * Kayitlar uygulamanin kendi olusturdugu medya ogeleri (MediaStore, IS_PENDING ile eklenir).
     * Android 10+ sürümlerde uygulama kendi dosyalarini izinsiz okuyabilir; bu yüzden izin yok.
     * Sadece Android 9 ve altinda READ_EXTERNAL_STORAGE gerekir.
     */
    private void askPermission() {
        if (Build.VERSION.SDK_INT >= 29) return;
        String p = "android.permission.READ_EXTERNAL_STORAGE";
        if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{p}, 21);
        }
    }

    private void load() {
        names.clear(); metas.clear(); uris.clear();
        try {
            Uri q = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
            String[] cols = {MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME,
                    MediaStore.Video.Media.SIZE, MediaStore.Video.Media.DURATION};
            // HATA (tur 1): RELATIVE_PATH sütunu API 29+; Android 8/9'da sorgu hata veriyor
            // ve kayıtlar hiç görünmüyordu. Eski sürümlerde DATA yoluna bak.
            String where;
            if (Build.VERSION.SDK_INT >= 29) {
                where = MediaStore.Video.Media.RELATIVE_PATH + " LIKE ?";
            } else {
                where = MediaStore.Video.Media.DATA + " LIKE ?";
            }
            Cursor c = getContentResolver().query(q, cols, where,
                    new String[]{"%TV-Kayitlari%"}, MediaStore.Video.Media.DATE_ADDED + " DESC");
            if (c != null) {
                while (c.moveToNext()) {
                    long id = c.getLong(0);
                    String name = c.getString(1);
                    long size = c.getLong(2);
                    long dur = c.getLong(3);
                    long measured = Prefs.recordingSeconds(RecordingsActivity.this, name);
                    if (measured > 0) dur = measured * 1000L;   // kendi ölçümümüz daha doğru
                    names.add(name);
                    // HATA (tur 4): .ts kayıtlarda MediaStore DURATION=0 geliyor,
                    // listede her kayıt "0 dk" görünüyordu.
                    String len = dur <= 0 ? ""
                            : (dur < 60000 ? I18n.t(RecordingsActivity.this, "<1 dk · ")
                                    : (dur / 1000 / 60) + I18n.t(RecordingsActivity.this, " dk · "));
                    metas.add(len + Net.mb(size));
                    uris.add(Uri.withAppendedPath(q, String.valueOf(id)));
                    mimes.add("video/*");
                }
                c.close();
            }
        } catch (Exception ignored) { }

        // v10.29: radyo kayıtları (Music/UMay-Radyo) — ses dosyası olarak listelenir.
        try {
            Uri q = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            String[] cols = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.SIZE, MediaStore.Audio.Media.DURATION};
            String where = null;
            String[] args = null;
            if (Build.VERSION.SDK_INT >= 29) {
                where = MediaStore.Audio.Media.RELATIVE_PATH + " LIKE ?";
                args = new String[]{"Music/UMay-Radyo%"};
            }
            Cursor c = getContentResolver().query(q, cols, where, args,
                    MediaStore.Audio.Media.DATE_ADDED + " DESC");
            if (c != null) {
                while (c.moveToNext()) {
                    long id = c.getLong(0);
                    String name = c.getString(1);
                    long size = c.getLong(2);
                    long dur = c.getLong(3);
                    if (name == null) continue;
                    long measured = Prefs.recordingSeconds(RecordingsActivity.this, name);
                    if (measured > 0) dur = measured * 1000L;
                    String len = dur <= 0 ? ""
                            : (dur < 60000 ? I18n.t(RecordingsActivity.this, "<1 dk · ")
                                    : (dur / 1000 / 60) + I18n.t(RecordingsActivity.this, " dk · "));
                    names.add("\uD83C\uDFA7 " + name);
                    metas.add(len + Net.mb(size));
                    uris.add(Uri.withAppendedPath(q, String.valueOf(id)));
                    mimes.add("audio/*");
                }
                c.close();
            }
        } catch (Exception ignored) { }

        if (names.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            list.setVisibility(View.GONE);
            return;
        }
        empty.setVisibility(View.GONE);
        list.setVisibility(View.VISIBLE);
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return names.size(); }
            @Override public Object getItem(int i) { return names.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup p) {
                LinearLayout row = new LinearLayout(RecordingsActivity.this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                GradientDrawable d = new GradientDrawable();
                d.setColor(CARD);
                d.setCornerRadius(dp(14));
                row.setBackground(d);
                TextView n = new TextView(RecordingsActivity.this);
                n.setText(names.get(i));
                n.setTextColor(TEXT);
                n.setTextSize(14);
                TextView m = new TextView(RecordingsActivity.this);
                m.setText(metas.get(i));
                m.setTextColor(MUTED);
                m.setTextSize(11);
                row.addView(n);
                row.addView(m);
                return row;
            }
        });
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    i.setDataAndType(uris.get(pos),
                            pos < mimes.size() ? mimes.get(pos) : "video/*");
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(RecordingsActivity.this, I18n.t(RecordingsActivity.this, "Oynatıcı bulunamadı"), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        load();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
