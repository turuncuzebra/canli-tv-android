package com.cengiz.canlitv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * v10.60: yüzen penceredeki (PiP) düğmeler.
 *
 * <p>Önceki kanal, sonraki kanal ve kapat. Widget'tan açılan TV yayını
 * bu düğmelerle uygulamaya dönmeden gezilir.
 */
public class PipReceiver extends BroadcastReceiver {

    static final String A_PREV = "com.cengiz.canlitv.PIP_PREV";
    static final String A_NEXT = "com.cengiz.canlitv.PIP_NEXT";
    static final String A_CLOSE = "com.cengiz.canlitv.PIP_CLOSE";

    @Override public void onReceive(Context c, Intent in) {
        PlayerActivity p = PlayerActivity.CURRENT;
        if (p == null || in == null) return;
        String a = in.getAction();
        try {
            if (A_PREV.equals(a)) {
                p.pipStep(-1);
            } else if (A_NEXT.equals(a)) {
                p.pipStep(1);
            } else if (A_CLOSE.equals(a)) {
                // v10.80: PiP kapat = sesi de durdur (hayalet ses kalmasin)
                AudioService.stop(c);
                p.finish();
            }
        } catch (Throwable ignored) { }
    }
}
