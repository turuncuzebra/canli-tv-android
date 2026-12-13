package com.cengiz.canlitv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.widget.TextView;

/**
 * v10.66: Marka kartındaki kayan yazı — neon görünüm.
 *
 * <p>Şablon:
 * <pre>
 *   ♪ TRT FM Radyo ♫  [uygulama logosu] Umay Canlı Multi TV ve Radyo
 * </pre>
 *
 * <p>Renk düğmelerdeki turuncudur (#FF7A18). Yazının arkasında büyüyüp küçülen
 * turuncu neon hale vardır. Notalar (♪ ♫) sırayla parlar.
 *
 * <p>v10.67 — BAŞARIM: İlk sürüm her karede harf harf çizim yapıyordu ve bu cihazda
 * ana iş parçacığını 6 saniye kilitledi (ANR). Artık yazı BİR KEZ bitmap'e çizilir,
 * her karede yalnız o bitmap kaydırılır. Notaların parlaması ayrı küçük bitmap ile
 * saydamlık oynatılarak yapılır.
 *
 * <p>'\u0001' karakteri uygulama logosunun yeridir.
 */
public class GlowTicker extends TextView {

    /** Uygulama logosunun yazı içindeki yeri. */
    public static final char LOGO = '\u0001';

    private static final int NOTE_DIM = Color.parseColor("#FF7A18");   // düğme turuncusu
    private static final int NOTE_HOT = Color.parseColor("#FFF3B0");   // neon sarısı
    private static final int GLOW = Color.parseColor("#FF7A18");
    private static final long STEP_MS = 420L;      // bir notanın yanma süresi
    private static final long BREATH_MS = 1700L;   // halenin büyüyüp küçülmesi
    private static final float SPEED_DIP = 40f;    // kayma hızı: saniyede 40 dp
    private static final float GAP_RATIO = 0.30f;  // yazı bitince ekranın %30'u kadar boşluk

    private TextPaint normal;
    private TextPaint glow;
    private TextPaint note;
    private final float density;
    private Bitmap logo;

    private String text = "";
    private boolean scroll;
    private long startNs = System.nanoTime();

    // Önbellek (yazı bir kez çizilir)
    private Bitmap body;
    /** v10.73: onDraw icinde her karede nesne uretmemek icin yeniden kullanilan boyalar. */
    private final Paint haloPaint = new Paint();
    private final Paint notePaint = new Paint();
    private Bitmap halo;            // (kullanılmıyor) eski büyütülmüş hale kopyası
    private float bodyPad;          // halenin taşma payı (px)
    private int[] noteX;            // notanın gövde içindeki x konumu
    private char[] noteCh;          // notanın karakteri
    private Bitmap[] noteBmp;       // parlak nota görüntüsü
    private String cacheText = "";

    public GlowTicker(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        pens();
        setSingleLine(true);
        setFocusable(false);
        setTextColor(Color.parseColor("#FF7A18"));
    }

    private float dp(float v) { return v * density; }

    private static boolean isNote(char ch) {
        return ch == '\u266A' || ch == '\u266B' || ch == '\u266C'; // ♪ ♫ ♬
    }

    /** Kalemleri kurar (yapıcı içinde ve gerekirse sonra çağrılır). */
    private void pens() {
        if (normal != null) return;
        normal = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        glow = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        note = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        normal.setTypeface(Typeface.DEFAULT_BOLD);
        glow.setTypeface(Typeface.DEFAULT_BOLD);
        note.setTypeface(Typeface.DEFAULT_BOLD);
        normal.setColor(Color.parseColor("#FF7A18"));
        try {
            // v10.67c: Uyarlanabilir (adaptive) simge PNG degil XML'dir;
            // BitmapFactory null dondurur. Bu yuzden Drawable'dan bitmap uretilir.
            logo = BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);
            if (logo == null) {
                android.graphics.drawable.Drawable d =
                        getResources().getDrawable(R.mipmap.ic_launcher, null);
                int s = Math.max(24, (int) dp(48));
                Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                Canvas bc = new Canvas(b);
                d.setBounds(0, 0, s, s);
                d.draw(bc);
                logo = b;
            }
        } catch (Throwable ignored) { }
    }

    @Override public void setText(CharSequence t, BufferType type) {
        text = t == null ? "" : t.toString();
        super.setText(t, type);
        body = null;
        invalidate();
    }

    @Override public void setTypeface(Typeface tf) {
        super.setTypeface(tf);
        if (normal == null) return;      // yapıcı sırasında çağrılırsa
        normal.setTypeface(tf);
        glow.setTypeface(tf);
        note.setTypeface(tf);
        body = null;
    }

    @Override public void setTextSize(int unit, float size) {
        super.setTextSize(unit, size);
        if (normal == null) return;      // yapıcı sırasında çağrılırsa
        float s = getTextSize();
        normal.setTextSize(s);
        glow.setTextSize(s);
        note.setTextSize(s);
        body = null;
    }

    /** true → yazı kayar. MainActivity radyo çalarken true verir. */
    @Override public void setSelected(boolean selected) {
        super.setSelected(selected);
        if (scroll != selected) {
            scroll = selected;
            startNs = System.nanoTime();
            invalidate();
        }
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
    }

    // ---------- önbellek ----------

    /** Yazıyı tek seferde bitmap'e çizer (neon hale dahil). */
    private void buildCache() {
        if (text.length() == 0) { body = null; return; }
        float size = getTextSize();
        normal.setTextSize(size);
        glow.setTextSize(size);
        note.setTextSize(size);

        bodyPad = dp(24);                      // halenin taşma payı
        float logoSize = size * 1.25f;
        float w = bodyPad * 2;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == LOGO) { w += logoSize + dp(8); continue; }
            else w += normal.measureText(String.valueOf(ch));
        }
        float lineH = normal.descent() - normal.ascent();
        int bw = (int) Math.ceil(w);
        int bh = (int) Math.ceil(lineH + bodyPad * 2);
        if (bw < 2 || bh < 2) { body = null; return; }

        Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float baseY = bodyPad - normal.ascent();

        // v10.67b: BULANIK GÖLGE (shadowLayer) yazılım çiziminde çok yavaştı —
        // bu yüzden hale, yazının BÜYÜTÜLMÜŞ kopyasıyla yapılır (tek kez hesaplanır).
        glow.setColor(GLOW);
        glow.setAlpha(255);
        glow.setShadowLayer(0, 0, 0, 0);

        int nc = 0;
        for (int i = 0; i < text.length(); i++) if (isNote(text.charAt(i))) nc++;
        noteX = new int[nc];
        noteCh = new char[nc];
        noteBmp = new Bitmap[nc];

        float x = bodyPad;
        int noteIdx = 0;
        int i = 0;
        while (i < text.length()) {
            char ch = text.charAt(i);
            if (ch == LOGO) {
                // v10.67c: logo yoksa da imlec ILERLER (yoksa sonsuz dongu = ANR).
                if (logo != null) {
                    x += dp(2);
                    RectF dst = new RectF(x, bodyPad + (lineH - logoSize) / 2f,
                            x + logoSize, bodyPad + (lineH + logoSize) / 2f);
                    c.drawBitmap(logo, new Rect(0, 0, logo.getWidth(), logo.getHeight()), dst, null);
                    x += logoSize + dp(6);
                }
                i++;
            } else if (isNote(ch)) {
                String one = String.valueOf(ch);
                // Sönük nota (parlama ayrı katmanda)
                note.setColor(NOTE_DIM);
                note.setShadowLayer(dp(3), 0, 0, Color.argb(170, 255, 122, 24));
                c.drawText(one, x, baseY, note);
                noteX[noteIdx] = (int) x;
                noteCh[noteIdx] = ch;
                noteBmp[noteIdx] = brightNote(ch, size);
                noteIdx++;
                x += normal.measureText(one);
                i++;
            } else {
                int j = i;
                while (j < text.length() && !isNote(text.charAt(j)) && text.charAt(j) != LOGO) j++;
                String run = text.substring(i, j);
                c.drawText(run, x, baseY, glow);    // geniş hale
                c.drawText(run, x, baseY, normal);  // net yazı
                x += normal.measureText(run);
                i = j;
            }
        }
        body = bmp;
        cacheText = text;
        // Neon hale: yazının küçültülüp geri büyütülmüş kopyası yumuşak ışık verir.
        try {
            int hw = Math.max(1, bw / 6), hh = Math.max(1, bh / 6);
            Bitmap small = Bitmap.createScaledBitmap(bmp, hw, hh, true);
            halo = Bitmap.createScaledBitmap(small, bw, bh, true);
        } catch (Throwable t) {
            halo = null;
        }
    }

    /** Parlayan nota görüntüsü (küçük bitmap, her karede alpha ile basılır). */
    private Bitmap brightNote(char ch, float size) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(size);
        p.setColor(NOTE_HOT);
        p.setShadowLayer(dp(6), 0, 0, Color.argb(230, 255, 160, 40));
        String one = String.valueOf(ch);
        float tw = p.measureText(one);
        int bw = (int) Math.ceil(tw + dp(40));
        int bh = (int) Math.ceil((p.descent() - p.ascent()) + dp(40));
        Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawText(one, dp(20), dp(20) - p.ascent(), p);
        return b;
    }

    // ---------- çizim ----------

    @Override protected void onDraw(Canvas c) {
        if (normal == null) pens();
        if (text.length() == 0) {
            super.onDraw(c);
            return;
        }
        if (body == null || !cacheText.equals(text)) buildCache();
        if (body == null) return;

        int h = getHeight();
        int padL = getPaddingLeft();
        float viewW = getWidth() - padL - getPaddingRight();
        if (viewW <= 0) return;

        long now = System.nanoTime();
        float bodyW = body.getWidth() - bodyPad * 2;
        float y = (h - body.getHeight()) / 2f;
        float x0;
        if (scroll) {
            float speed = dp(SPEED_DIP);
            float travel = (float) ((now - startNs) / 1e9) * speed;
            float cycle = bodyW + viewW * GAP_RATIO;
            if (cycle > 0) travel = travel % cycle;
            x0 = padL + viewW - bodyPad - travel;
        } else {
            startNs = now;
            // Ortada dursun; sığmıyorsa soldan başlasın.
            x0 = padL - bodyPad + Math.max(0, (viewW - bodyW) / 2f);
        }

        // Neon "nefes": yazının tamamı hafifçe parlayıp söner (alpha ile, ucuz).
        double breath = 0.5 + 0.5 * Math.sin(2 * Math.PI * (now / 1e6) / BREATH_MS);
        Paint alphaPaint = (scroll && noteBmp != null) ? notePaint : null;

        c.save();
        c.clipRect(padL, 0, getWidth() - getPaddingRight(), h);

        // 1) Neon hale: yumuşatılmış kopya, nefes alan saydamlıkla arkada durur.
        if (halo != null) {
            Paint hp = haloPaint;
            hp.setFilterBitmap(true);
            hp.setAlpha((int) (90 + 110 * breath));
            c.drawBitmap(halo, x0, y, hp);
            if (scroll) {
                float second = x0 + bodyW + viewW * GAP_RATIO;
                if (second < getWidth()) c.drawBitmap(halo, second, y, hp);
            }
        }

        // 2) Net yazı
        c.drawBitmap(body, x0, y, null);
        // Kayarken yazı bitince sağdan yeniden girsin (kesintisiz döngü).
        if (scroll) {
            float second = x0 + bodyW + viewW * GAP_RATIO;
            if (second < getWidth()) c.drawBitmap(body, second, y, null);
        }

        // Notalar sırayla parlar.
        if (noteBmp != null && noteBmp.length > 0) {
            long tick = now / 1000000L / STEP_MS;
            for (int i = 0; i < noteBmp.length; i++) {
                if (noteBmp[i] == null) continue;
                double phase = ((tick - i) % noteBmp.length + noteBmp.length) % noteBmp.length
                        / (double) noteBmp.length;
                float f = (float) (0.5 + 0.5 * Math.cos(2 * Math.PI * phase));
                float a = (float) (40 + 215 * f * (0.75 + 0.25 * breath));
                Paint p = alphaPaint == null ? notePaint : alphaPaint;
                p.setAlpha((int) Math.max(0, Math.min(255, a)));
                c.drawBitmap(noteBmp[i], x0 + noteX[i] - dp(20), y, p);
            }
        }
        c.restore();

        if (scroll || (noteBmp != null && noteBmp.length > 0)) postInvalidateOnAnimation();
    }
}
