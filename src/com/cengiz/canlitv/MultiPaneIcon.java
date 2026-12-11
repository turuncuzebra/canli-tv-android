package com.cengiz.canlitv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * v10.45: çoklu ekran ikonu.
 *
 * <p>Eski "▦" ızgara simgesi 4 eşit kare çiziyordu; yanındaki ikonlarla (radyo, bayrak,
 * kayıt, ayarlar) uyumsuz ve "3 ekran" anlamı belirsizdi. Bu görünüm telefon gövdesini
 * çizer ve içini <b>3 ayrı alana</b> böler: üstte 1 geniş, altta 2 yarım pencere.
 * Uygulamanın telefonda 3 kanalı aynı anda göstermesini anlatır.
 */
final class MultiPaneIcon extends View {

    private final Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pane = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    MultiPaneIcon(Context c) {
        super(c);
        frame.setStyle(Paint.Style.STROKE);
        frame.setStrokeWidth(dp(1.6f));
        frame.setColor(Color.WHITE);
        pane.setStyle(Paint.Style.FILL);
        pane.setColor(Color.WHITE);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override protected void onMeasure(int w, int h) {
        int size = (int) dp(26);
        setMeasuredDimension(size, size);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float pad = dp(1.2f);
        float radius = dp(4f);
        float gap = dp(1.6f);

        // Telefon gövdesi
        r.set(pad, pad, w - pad, h - pad);
        c.drawRoundRect(r, radius, radius, frame);

        // İç alan: üstte 1, altta 2 pencere
        float inL = pad + dp(2.2f);
        float inR = w - pad - dp(2.2f);
        float inT = pad + dp(2.2f);
        float inB = h - pad - dp(2.2f);
        float midY = inT + (inB - inT) * 0.46f;
        float midX = (inL + inR) / 2f;

        float pr = dp(1.4f);
        r.set(inL, inT, inR, midY - gap / 2f);
        c.drawRoundRect(r, pr, pr, pane);
        r.set(inL, midY + gap / 2f, midX - gap / 2f, inB);
        c.drawRoundRect(r, pr, pr, pane);
        r.set(midX + gap / 2f, midY + gap / 2f, inR, inB);
        c.drawRoundRect(r, pr, pr, pane);
    }
}
