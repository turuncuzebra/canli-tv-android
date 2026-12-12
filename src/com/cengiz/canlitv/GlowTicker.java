package com.cengiz.canlitv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.widget.TextView;

/**
 * v10.65: Marka kartındaki kayan yazı.
 *
 * <p>Neden ayrı sınıf: TextView'ün kendi kayan yazısı tüm notaları aynı anda
 * boyar, sırayla parlatamaz. Bu sınıf yazıyı kendisi çizer:
 * <ul>
 *   <li>yazı soldan sağa akar (TextView'ün zıplaması yok),</li>
 *   <li>nota işaretleri (♪ ♫ ♬) sırayla parlar: bir nota yanarken söner, sonraki yanar.</li>
 * </ul>
 *
 * <p>MainActivity bu görünümü TextView gibi kullanır: setText, setSelected,
 * setTypeface, setTextColor. Radyo çalmıyorken setSelected(false) → yazı durur.
 */
public class GlowTicker extends TextView {

    private static final int NOTE_DIM = Color.parseColor("#E86A00");   // sönük turuncu
    private static final int NOTE_HOT = Color.parseColor("#FFE9A8");   // parlak sarımsı
    private static final long STEP_MS = 420L;      // bir notanın yanma süresi
    private static final float SPEED_DIP = 40f;    // kayma hızı: saniyede 40 dp
    private static final float GAP_RATIO = 0.35f;  // yazı bitince ekranın %35'i kadar boşluk

    // v10.65b: TextView yapıcısı setTypeface/setTextSize çağırır; bu sırada
    // alanlar henüz kurulmamış olabilir → kalemler tembel kurulur (null koruması).
    private TextPaint normal;
    private TextPaint note;
    private final float density;

    private String text = "";
    private boolean scroll;
    private long startNs = System.nanoTime();

    public GlowTicker(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        pens();
        setSingleLine(true);
        setFocusable(false);
    }

    private float dp(float v) { return v * density; }

    /** Kalemleri kurar (yapıcı içinde ve gerekirse sonra çağrılır). */
    private void pens() {
        if (normal != null) return;
        normal = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        note = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        normal.setTypeface(Typeface.DEFAULT_BOLD);
        note.setTypeface(Typeface.DEFAULT_BOLD);
        normal.setShadowLayer(dp(5), 0, 0, Color.parseColor("#99FF8A00"));
    }

    private static boolean isNote(char ch) {
        return ch == '\u266A' || ch == '\u266B' || ch == '\u266C'; // ♪ ♫ ♬
    }

    @Override public void setText(CharSequence t, BufferType type) {
        text = t == null ? "" : t.toString();
        super.setText(t, type);
        invalidate();
    }

    @Override public void setTypeface(Typeface tf) {
        super.setTypeface(tf);
        if (normal == null) return;      // yapıcı sırasında çağrılırsa
        normal.setTypeface(tf);
        note.setTypeface(tf);
    }

    @Override public void setTextSize(int unit, float size) {
        super.setTextSize(unit, size);
        if (normal == null) return;      // yapıcı sırasında çağrılırsa
        normal.setTextSize(getTextSize());
        note.setTextSize(getTextSize());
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

    @Override protected void onDraw(Canvas c) {
        if (normal == null) pens();
        if (text.length() == 0) {
            super.onDraw(c);
            return;
        }
        float size = getTextSize();
        normal.setTextSize(size);
        note.setTextSize(size);
        normal.setColor(getCurrentTextColor());

        int h = getHeight();
        int padL = getPaddingLeft();
        float viewW = getWidth() - padL - getPaddingRight();
        if (viewW <= 0) return;

        float textW = normal.measureText(text);
        float baseY = h / 2f - (normal.descent() + normal.ascent()) / 2f;
        float x = 0f;
        if (scroll) {
            long now = System.nanoTime();
            float speed = dp(SPEED_DIP);
            float travel = (float) ((now - startNs) / 1e9) * speed;
            float cycle = textW + viewW * GAP_RATIO;
            if (cycle > 0) travel = travel % cycle;
            x = viewW - travel;   // sağdan girer, sola akar
        } else {
            startNs = System.nanoTime();
        }

        int noteCount = 0;
        for (int i = 0; i < text.length(); i++) if (isNote(text.charAt(i))) noteCount++;
        long tick = System.nanoTime() / 1000000L / STEP_MS;

        c.save();
        c.clipRect(padL, 0, getWidth() - getPaddingRight(), h);
        float cx = padL + x;
        int noteIdx = 0;
        int i = 0;
        while (i < text.length()) {
            char ch = text.charAt(i);
            if (isNote(ch)) {
                // Notalar sırayla parlar: her nota kendi adımında tepe yapar.
                double phase = noteCount == 0 ? 0
                        : ((tick - noteIdx) % noteCount + noteCount) % noteCount / (double) noteCount;
                float f = (float) (0.5 + 0.5 * Math.cos(2 * Math.PI * phase)); // 1 → yanar, 0 → söner
                note.setColor(lerp(NOTE_DIM, NOTE_HOT, f));
                note.setShadowLayer(dp(3 + 12 * f), 0, 0, NOTE_DIM);
                String one = String.valueOf(ch);
                c.drawText(one, cx, baseY, note);
                cx += normal.measureText(one);
                noteIdx++;
                i++;
            } else {
                // Normal harfler tek seferde çizilir (harf aralıkları bozulmasın).
                int j = i;
                while (j < text.length() && !isNote(text.charAt(j))) j++;
                String run = text.substring(i, j);
                c.drawText(run, cx, baseY, normal);
                cx += normal.measureText(run);
                i = j;
            }
        }
        c.restore();

        // Notalar sırayla parlar: yazı dursa da yeniden çizim gerekir.
        if (scroll || noteCount > 0) postInvalidateOnAnimation();
    }

    private static int lerp(int from, int to, float f) {
        int a = (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * f);
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * f);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * f);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * f);
        return Color.argb(a, r, g, b);
    }
}
