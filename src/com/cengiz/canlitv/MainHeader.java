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
 * v10.08: ana ekranın üst çubuğu (marka kutusu + 6 ikon kutusu).
 * v10.79: emoji yerine Material Symbols vektör ikonları, yeni palet.
 */
final class MainHeader {

    /** Üst çubuktaki düğmelerin eylemleri. */
    interface Host {
        void headerMulti();
        void headerMultiLong();
        void headerRadio();
        void headerCountry();
        void headerRecordings();
        void headerSettings();
        void headerGift();
    }

    private MainHeader() { }

    static LinearLayout build(Activity a, final MainUi ui, String countryFlag,
                              int sidePad, final Host host) {
        // --- baslik: 2 satir, ayni 12dp kenardan baslar/biter ---
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(ui.dp(12) + sidePad, ui.dp(8), ui.dp(12) + sidePad, 0);

        // 1. satir: marka karti (logo + kayan yazi + radyo dugmeleri).
        LinearLayout brandCard = new LinearLayout(a);
        brandCard.setOrientation(LinearLayout.HORIZONTAL);
        brandCard.setGravity(Gravity.CENTER_VERTICAL);
        brandCard.setPadding(ui.dp(8), ui.dp(6), ui.dp(8), ui.dp(6));
        brandCard.setBackground(ui.card(MainUi.CARD, 18));
        brandCard.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(58)));
        head.addView(brandCard);

        FrameLayout brandBox = new FrameLayout(a);
        LinearLayout.LayoutParams bbp = new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48));
        bbp.setMargins(0, 0, ui.dp(10), 0);
        brandBox.setLayoutParams(bbp);

        final View halo = new View(a);
        android.graphics.drawable.GradientDrawable ringBg =
                new android.graphics.drawable.GradientDrawable();
        ringBg.setCornerRadius(ui.dp(16));
        ringBg.setColor(Color.TRANSPARENT);
        ringBg.setStroke(ui.dp(2), Color.parseColor("#FF9A3C"));
        halo.setBackground(ringBg);
        halo.setAlpha(0.95f);
        brandBox.addView(halo, new FrameLayout.LayoutParams(ui.dp(46), ui.dp(46), Gravity.CENTER));

        ImageView brand = new ImageView(a);
        brand.setLayoutParams(new FrameLayout.LayoutParams(ui.dp(38), ui.dp(38), Gravity.CENTER));
        brand.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try {
            brand.setImageDrawable(a.getPackageManager().getApplicationIcon(a.getPackageName()));
        } catch (Exception ignored) { }
        brandBox.addView(brand);
        brandCard.addView(brandBox);

        // Isik nabiz atiyor (logo hep tam parlak).
        try {
            android.animation.ObjectAnimator glow = android.animation.ObjectAnimator
                    .ofFloat(halo, "alpha", 0.95f, 0.3f);
            glow.setDuration(1300);
            glow.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            glow.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            glow.start();
        } catch (Throwable ignored) { }

        // Kayan yazi: radyo calarken istasyon adi + marka adi.
        TextView title = new GlowTicker(a);
        title.setText(I18n.t(a, "UMAY CANLI MULTI TV VE RADYO"));
        title.setTextColor(MainUi.TEXT);
        title.setTextSize(18);
        title.setSingleLine(true);
        title.setSelected(true);
        title.setFocusable(false);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setTag("brandTitle");
        brandCard.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        // Radyo calarken iki ikon dugmesi: duraklat/devam ve kapat.
        ImageView brandToggle = new ImageView(a);
        brandToggle.setImageDrawable(UmayIcons.drawable(a, R.drawable.ic_pause, MainUi.TEXT));
        brandToggle.setScaleType(ImageView.ScaleType.FIT_CENTER);
        brandToggle.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
        brandToggle.setBackground(ui.rounded(MainUi.SOFT, 12));
        brandToggle.setContentDescription(I18n.t(a, "Radyoyu duraklat"));
        LinearLayout.LayoutParams btlp = new LinearLayout.LayoutParams(ui.dp(36), ui.dp(36));
        btlp.setMargins(ui.dp(6), 0, 0, 0);
        brandToggle.setLayoutParams(btlp);
        brandToggle.setTag("brandToggle");
        brandToggle.setVisibility(View.GONE);
        brandCard.addView(brandToggle);

        ImageView brandStop = new ImageView(a);
        brandStop.setImageDrawable(UmayIcons.drawable(a, R.drawable.ic_stop, MainUi.TEXT));
        brandStop.setScaleType(ImageView.ScaleType.FIT_CENTER);
        brandStop.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
        brandStop.setBackground(ui.rounded(MainUi.SOFT, 12));
        brandStop.setContentDescription(I18n.t(a, "Radyoyu durdur"));
        LinearLayout.LayoutParams bslp = new LinearLayout.LayoutParams(ui.dp(36), ui.dp(36));
        bslp.setMargins(ui.dp(6), 0, 0, 0);
        brandStop.setLayoutParams(bslp);
        brandStop.setTag("brandStop");
        brandStop.setVisibility(View.GONE);
        brandCard.addView(brandStop);

        // 2. satir: 6 ikon kutusu, 44dp.
        LinearLayout actionRow = new LinearLayout(a);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams arlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(44));
        arlp.topMargin = ui.dp(6);
        actionRow.setLayoutParams(arlp);
        head.addView(actionRow);

        ImageView multi = ui.iconTile(R.drawable.ic_multi, 44, 22, MainUi.SOFT, 14, MainUi.TEXT);
        multi.setContentDescription(I18n.t(a, "3'lü izle"));
        multi.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.headerMulti(); }
        });
        multi.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                host.headerMultiLong();
                return true;
            }
        });
        TvFocus.attach(ui, multi, MainUi.SOFT, 14);
        actionRow.addView(multi, ui.slot(0));

        ImageView radio = ui.iconTile(R.drawable.ic_radio, 44, 22, MainUi.SOFT, 14, MainUi.TEXT);
        radio.setContentDescription(I18n.t(a, "Radyo"));
        radio.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.headerRadio(); }
        });
        TvFocus.attach(ui, radio, MainUi.SOFT, 14);
        actionRow.addView(radio, ui.slot(1));

        // ulke secimi
        ImageView countryBtn = ui.iconTile(R.drawable.ic_country, 44, 22, MainUi.SOFT, 14, MainUi.TEXT);
        countryBtn.setContentDescription(I18n.t(a, "Ülke seç"));
        countryBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.headerCountry(); }
        });
        TvFocus.attach(ui, countryBtn, MainUi.SOFT, 14);
        actionRow.addView(countryBtn, ui.slot(2));

        ImageView recordings = ui.iconTile(R.drawable.ic_record, 44, 20, MainUi.SOFT, 14,
                Color.parseColor("#FF5252"));
        recordings.setContentDescription(I18n.t(a, "Kayıtlarım"));
        recordings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.headerRecordings(); }
        });
        TvFocus.attach(ui, recordings, MainUi.SOFT, 14);
        actionRow.addView(recordings, ui.slot(3));

        ImageView settings = ui.iconTile(R.drawable.ic_settings, 44, 22, MainUi.SOFT, 14, MainUi.TEXT);
        settings.setContentDescription(I18n.t(a, "Ayarlar"));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.headerSettings(); }
        });
        TvFocus.attach(ui, settings, MainUi.SOFT, 14);
        actionRow.addView(settings, ui.slot(4));

        // Odullu reklam: 15 dk reklamsiz (turuncu ikon ilgi ceker).
        ImageView gift = ui.iconTile(R.drawable.ic_gift, 44, 22, MainUi.SOFT, 14, MainUi.ACCENT);
        gift.setContentDescription(I18n.t(a, "Ödüllü reklam: 15 dakika reklamsız"));
        gift.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.headerGift(); }
        });
        TvFocus.attach(ui, gift, MainUi.SOFT, 14);
        actionRow.addView(gift, ui.slot(5));

        return head;
    }
}
