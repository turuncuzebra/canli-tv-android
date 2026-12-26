package com.cengiz.canlitv;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

/**
 * v10.79 — tek ikon dili.
 *
 * <p>Material Symbols Rounded (fill1, Apache-2.0) vektörleri res/drawable/ic_*.xml
 * içinde durur. Bu sınıf ikonu istenen renge boyar ve ImageView / satır içi
 * (ImageSpan) biçiminde verir. Böylece emoji yerine her telefonda aynı çizim görünür.</p>
 */
public final class UmayIcons {

    private UmayIcons() { }

    private static int px(Context c, float dp) {
        return (int) (dp * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    /** İkonu verilen renge boyanmış Drawable olarak döndürür. */
    public static Drawable drawable(Context c, int resId, int color) {
        Drawable d = c.getResources().getDrawable(resId, c.getTheme()).mutate();
        d.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        return d;
    }

    /** Boyanmış ikon: ImageView. */
    public static ImageView view(Context c, int resId, float sizeDp, int color) {
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(drawable(c, resId, color));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int s = px(c, sizeDp);
        iv.setLayoutParams(new ViewGroup.LayoutParams(s, s));
        iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return iv;
    }

    /** Apply tint to an ImageView created by this class. */
    public static void tint(ImageView iv, int color) {
        if (iv != null) iv.setColorFilter(color, PorterDuff.Mode.SRC_IN);
    }

    /** Tek başına ikon (yazısız) — ImageSpan olarak TextView'e konur. */
    public static CharSequence only(Context c, int resId, float sizeDp, int color) {
        Drawable d = drawable(c, resId, color);
        int s = px(c, sizeDp);
        d.setBounds(0, 0, s, s);
        SpannableStringBuilder sb = new SpannableStringBuilder(" ");
        sb.setSpan(new ImageSpan(d, ImageSpan.ALIGN_BOTTOM), 0, 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    /** Sol ikon + sağ yazı (tek satır). */
    public static CharSequence inline(Context c, int resId, CharSequence text, int color, float sizeDp) {
        Drawable d = drawable(c, resId, color);
        int s = px(c, sizeDp);
        d.setBounds(0, 0, s, s);
        SpannableStringBuilder sb = new SpannableStringBuilder(" ");
        sb.setSpan(new ImageSpan(d, ImageSpan.ALIGN_BOTTOM), 0, 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(" ").append(text == null ? "" : text);
        return sb;
    }

    /** Üstte ikon, altında yazı (oynatıcı düğmeleri). */
    public static CharSequence stacked(Context c, int resId, CharSequence label, int color, float sizeDp) {
        Drawable d = drawable(c, resId, color);
        int s = px(c, sizeDp);
        d.setBounds(0, 0, s, s);
        SpannableStringBuilder sb = new SpannableStringBuilder(" ");
        sb.setSpan(new ImageSpan(d, ImageSpan.ALIGN_BOTTOM), 0, 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (label != null && label.length() > 0) sb.append("\n").append(label);
        return sb;
    }

    /**
     * Metnin başındaki emoji/simgeyi uygun vektör ikonla değiştirip satır içi
     * (ikon + yazı) olarak döndürür. Başında simge yoksa metni olduğu gibi verir.
     */
    public static CharSequence autoInline(Context c, CharSequence text, int color, float sizeDp) {
        String s = text == null ? "" : text.toString();
        if (s.length() == 0) return s;
        char ch = s.charAt(0);
        int resId;
        if (ch == '‹' || ch == '◀') resId = R.drawable.ic_back;
        else if (ch == '⊞' || ch == '□' || Character.isLetterOrDigit(ch)) return s;
        else if (ch == '★' || ch == '✓' || (ch >= 0x2000 && ch <= 0x2BFF) || Character.isHighSurrogate(ch)) {
            resId = forEmoji(s);
        } else return s;
        // İlk karakterin kaç char tuttuğunu bul (supplementary emoji = 2 char).
        int cp = Character.charCount(s.codePointAt(0));
        String rest = s.substring(cp);
        // Baştaki boşluk ve görünmez seçici (U+FE0F / U+FE0E) karakterlerini at.
        while (rest.length() > 0) {
            char r = rest.charAt(0);
            if (r == ' ' || r == '\uFE0F' || r == '\uFE0E') rest = rest.substring(1);
            else break;
        }
        if (rest.length() == 0) return only(c, resId, sizeDp, color);
        return inline(c, resId, rest, color, sizeDp);
    }

    /**
     * Eski emoji simgelerini Material Symbols ikonuna eşler.
     * Menü/satır başlıklarında emoji kullanılmaya devam ederse görünüm yine ikon olur.
     */
    public static int forEmoji(String s) {
        if (s == null || s.length() == 0) return R.drawable.ic_info;
        String k = s.trim();
        if (k.startsWith("📶")) return R.drawable.ic_data;
        if (k.startsWith("🎚")) return R.drawable.ic_quality;
        if (k.startsWith("✏")) return R.drawable.ic_edit;
        if (k.startsWith("⇅")) return R.drawable.ic_sort;
        if (k.startsWith("🗑")) return R.drawable.ic_delete;
        if (k.startsWith("🗂")) return R.drawable.ic_tab_all;
        if (k.startsWith("▦")) return R.drawable.ic_multi;
        if (k.startsWith("⧉")) return R.drawable.ic_pip;
        if (k.startsWith("🎬")) return R.drawable.ic_recordings;
        if (k.startsWith("📁")) return R.drawable.ic_folder;
        if (k.startsWith("🔗")) return R.drawable.ic_link;
        if (k.startsWith("🎙")) return R.drawable.ic_radio;
        if (k.startsWith("➖")) return R.drawable.ic_remove;
        if (k.startsWith("⏳")) return R.drawable.ic_timer;
        if (k.startsWith("📻")) return R.drawable.ic_radio;
        if (k.startsWith("🔄")) return R.drawable.ic_refresh;
        if (k.startsWith("🌍")) return R.drawable.ic_country;
        if (k.startsWith("🗣")) return R.drawable.ic_country;
        if (k.startsWith("🔒")) return R.drawable.ic_lock;
        if (k.startsWith("💾")) return R.drawable.ic_bookmark;
        if (k.startsWith("🪙")) return R.drawable.ic_ads;
        if (k.startsWith("🎧")) return R.drawable.ic_headphones;
        if (k.startsWith("📊")) return R.drawable.ic_data;
        if (k.startsWith("🩺")) return R.drawable.ic_bug;
        if (k.startsWith("🧰")) return R.drawable.ic_settings;
        if (k.startsWith("🧪")) return R.drawable.ic_bug;
        if (k.startsWith("💰")) return R.drawable.ic_ads;
        if (k.startsWith("🚫")) return R.drawable.ic_lock;
        if (k.startsWith("📄")) return R.drawable.ic_list;
        if (k.startsWith("📖")) return R.drawable.ic_info;
        if (k.startsWith("ℹ")) return R.drawable.ic_info;
        if (k.startsWith("©")) return R.drawable.ic_info;
        if (k.startsWith("📱")) return R.drawable.ic_phone;
        if (k.startsWith("📢")) return R.drawable.ic_ads;
        if (k.startsWith("🔧")) return R.drawable.ic_settings;
        if (k.startsWith("🐞")) return R.drawable.ic_bug;
        if (k.startsWith("⭐") || k.startsWith("★")) return R.drawable.ic_fav;
        if (k.startsWith("💬")) return R.drawable.ic_help;
        if (k.startsWith("📤")) return R.drawable.ic_share;
        if (k.startsWith("➕")) return R.drawable.ic_add;
        if (k.startsWith("🎁")) return R.drawable.ic_gift;
        if (k.startsWith("🏠")) return R.drawable.ic_home;
        if (k.startsWith("⏺")) return R.drawable.ic_record;
        if (k.startsWith("📺")) return R.drawable.ic_tv;
        if (k.startsWith("⏹")) return R.drawable.ic_stop;
        if (k.startsWith("⏯") || k.startsWith("⏸")) return R.drawable.ic_pause;
        if (k.startsWith("▶")) return R.drawable.ic_play;
        if (k.startsWith("⏮")) return R.drawable.ic_prev;
        if (k.startsWith("⏭")) return R.drawable.ic_next;
        if (k.startsWith("🔇")) return R.drawable.ic_volume_off;
        if (k.startsWith("🔊")) return R.drawable.ic_volume;
        if (k.startsWith("⏰")) return R.drawable.ic_timer;
        if (k.startsWith("✕") || k.startsWith("✖")) return R.drawable.ic_close;
        if (k.startsWith("✓") || k.startsWith("✅")) return R.drawable.ic_check;
        if (k.startsWith("⚙")) return R.drawable.ic_settings;
        if (k.startsWith("🕘")) return R.drawable.ic_tab_recent;
        if (k.startsWith("🎵")) return R.drawable.ic_music;
        if (k.startsWith("🆕")) return R.drawable.ic_add;
        if (k.startsWith("❗") || k.startsWith("⚠")) return R.drawable.ic_warning;
        return R.drawable.ic_info;
    }
}
