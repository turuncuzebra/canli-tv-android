package com.cengiz.canlitv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * v10.70 — TEK veri göstergesi.
 *
 * <p>Neden: aynı bilgi 5 ayrı yerde 5 ayrı biçimde yazılıyordu (ana ekran, radyo listesi,
 * TV oynatıcı, radyo oynatıcı, çoklu TV). Bazı ekranlarda grafik vardı, bazılarında yoktu;
 * grafik yalnız günlük limit açıkken çiziliyordu. Bu yüzden gösterge "bazen geliyor,
 * bazen gidiyor" gibi görünüyordu.
 *
 * <p>Bu sınıf tek biçim çizer:
 * <pre>
 *   📺 784,6 MB   📻 12,3 MB   =  797,0 MB / 400 MB %199
 *   ████████████░░░░░░░░░░░░  (turuncu = TV, mavi = radyo, koyu = kalan kota)
 * </pre>
 *
 * <p>Grafik HER ZAMAN çizilir: limit yoksa çubuk bugünkü tüketimin TV/radyo payını gösterir.
 */
public class UsageBar extends LinearLayout {

    private static final int TV_COLOR = Color.parseColor("#FF7A18");   // turuncu (TV)
    private static final int RD_COLOR = Color.parseColor("#3FA9F5");   // mavi (radyo)
    private static final int EMPTY = Color.parseColor("#223047");
    private static final int MUTED = Color.parseColor("#8FA0B5");
    private static final int TEXT = Color.parseColor("#E6EDF7");

    private final TextView line;
    private final BarView bar;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running;

    public UsageBar(Context c) {
        super(c);
        setOrientation(VERTICAL);
        setPadding(dp(12), dp(3), dp(12), dp(3));

        line = new TextView(c);
        line.setTextSize(10.5f);
        line.setTextColor(MUTED);
        line.setSingleLine(true);
        line.setEllipsize(android.text.TextUtils.TruncateAt.END);
        addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        bar = new BarView(c);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(4));
        blp.topMargin = dp(3);
        addView(bar, blp);

        refresh();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    /** Metni ve çubuğu bugünkü sayılarla yeniler. */
    public void refresh() {
        try {
            long used = Prefs.todayBytes(getContext());
            long tv = Prefs.todayTvBytes(getContext());
            long radio = Prefs.todayRadioBytes(getContext());
            int lim = Prefs.limitMb(getContext());
            boolean radioOn = AudioService.nowPlayingName() != null;

            // Eski sürümlerde ayrım yoktu: TV/radyo 0 ise yalnız toplam yazılır.
            boolean split = (tv + radio) > 0;
            String tvS = Net.mb(tv).replace(" MB", "");
            String rdS = Net.mb(radio).replace(" MB", "");
            String total = Net.mb(used);

            String s;
            if (split) {
                s = "\uD83D\uDCFA " + tvS + "   \uD83D\uDCFB " + rdS + "   =   " + total;
            } else {
                s = "\uD83D\uDCF6 " + total;
            }
            int col = MUTED;
            if (lim > 0) {
                long cap = lim * 1048576L;
                int pct = cap <= 0 ? 100 : (int) Math.min(999, Math.round(used * 100.0 / cap));
                s += " / " + lim + " MB  %" + pct + (pct >= 100 ? "  " + Lang.t(getContext(), "limit_over") : "");
                col = pct < 60 ? Color.parseColor("#4ADE80")
                        : pct < 85 ? Color.parseColor("#FACC15")
                        : pct < 100 ? Color.parseColor("#FB923C")
                        : Color.parseColor("#FF5252");
                line.setTextColor(col);
            } else {
                line.setTextColor(TEXT);
            }
            line.setText(s);

            bar.setData(tv + (radioOn ? 0 : 0), radio, used, lim * 1048576L);
            setVisibility(Prefs.showUsage(getContext()) ? View.VISIBLE : View.GONE);
        } catch (Throwable ignored) { }
    }

    /** Ekran açıkken 5 saniyede bir tazeler; ekran kapanınca durur. */
    public void start() {
        if (running) return;
        running = true;
        refresh();
        handler.postDelayed(tick, 5000);
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            refresh();
            handler.postDelayed(this, 5000);
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start();
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    /** Turuncu (TV) + mavi (radyo) + koyu (kalan kota) çubuk. */
    private static class BarView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private long tv, radio, used, cap;

        BarView(Context c) { super(c); }

        void setData(long tv, long radio, long used, long cap) {
            this.tv = tv; this.radio = radio; this.used = used; this.cap = cap;
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0) return;
            r.set(0, 0, w, h);
            p.setColor(EMPTY);
            c.drawRoundRect(r, h / 2f, h / 2f, p);
            // Ölçek: limit varsa limite göre, yoksa bugünkü toplama göre (çubuk dolu).
            float base = cap > 0 ? cap : Math.max(used, 1);
            float fTv = (float) Math.max(0, Math.min(1, tv / base));
            float fRd = (float) Math.max(0, Math.min(1, radio / base));
            float fOther = cap > 0 ? Math.max(0, 1f - fTv - fRd) : 0f;
            float x = 0;
            if (fTv > 0) {
                p.setColor(TV_COLOR);
                r.set(x, 0, x + w * fTv, h);
                c.drawRoundRect(r, h / 2f, h / 2f, p);
                x += w * fTv;
            }
            if (fRd > 0) {
                p.setColor(RD_COLOR);
                r.set(x, 0, x + w * fRd, h);
                c.drawRoundRect(r, h / 2f, h / 2f, p);
            }
            if (fOther <= 0 && cap == 0 && used == 0) {
                p.setColor(EMPTY);
                r.set(0, 0, w, h);
                c.drawRoundRect(r, h / 2f, h / 2f, p);
            }
        }
    }
}
