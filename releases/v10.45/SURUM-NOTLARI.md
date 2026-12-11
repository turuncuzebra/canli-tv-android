# UMAY Multi TV — 10.45 (154)

Tarih: 11 Aralık 2026

Ana ekranda ikon, kayan yazı ve veri şeridi yenilendi; radyo listesi tek satıra oturdu.

## 1. Çoklu ekran ikonu

- Eski "▦" ızgara simgesi kaldırıldı (4 kare çiziyordu, "3 ekran" anlaşılmıyordu).
- Yeni ikon: telefon gövdesi, içinde **3 ayrı pencere** (üstte 1 geniş, altta 2 yarım).
- Renk beyaz; yanındaki ikonlarla aynı 48dp kutu içinde duruyor.
- Yeni dosya: `MultiPaneIcon.java`.

## 2. Kayan yazı

- Radyo çalarken iki düğme: **⏯** (duraklat/devam) ve **⏹** (kapat).
- Yazıda Umay kuşu (🕊) ayırıcı olarak var.
- Marka yazısı hafif parlama efektiyle nefes alır (alfa 1,00 ↔ 0,62).
- Not: kuş şimdilik sabit; kanat hareketi sonraki adım.

## 3. Veri şeridi

- Yeni biçim: `📺 12,4 MB + 📻 3,1 MB = 15,5 MB`.
- Radyo çalarken radyo payı vurgulanır (turuncu + kalın).
- Kanal sayısı ("34 kanal") ve kalite etiketi ("Otomatik") kaldırıldı; kalite üstteki düğmede yazıyor.
- Günlük toplam artık TV ve radyo olarak ayrı sayılır (`Prefs.todayTvBytes`, `Prefs.todayRadioBytes`).
- Eski sürümden gelen günün baytları tek havuzda olduğu için pay 0 ise yalnız toplam gösterilir.

## 4. Radyo listesi

- Çipler tek satıra sığdı: 74dp → 48dp, aralık 4dp. "Gizli" dahil 7 çip tam görünür, sağda az boşluk kalır.
- Üst kartta ülke bayrağı düğmesi (10.44'te eklendi).

## 5. Reklam alanı

- Reklam iki kez dolmasa da 56dp'lik alan artık gizlenmiyor; "reklam alanı" yazısı duruyor.
- Amaç: tasarım her ekranda aynı görünsün. AdMob dolunca gerçek banner gelir.

## 6. Widget

- Depoda `AppWidgetProvider` yok; yalnız belgelerde "widget" fikri geçiyor.
- Kilit ekranı widget'ı bu sürümde **yok**. Ayrı iş olarak planlanmalı.

## Doğrulama (telefon 2506BPN68G, 520dpi, Android 15)

- 10.45 kuruldu; ana ekranda yeni ikon, kayan yazı ve veri şeridi göründü.
- TRT FM açıldı → Geri → ana ekran: kayan yazıda istasyon adı, ⏯ ve ⏹ düğmeleri göründü.
- Radyo listesinde 7 çip tek satırda, "Gizli" tam görünür.
- Reklam alanı yazısı ana ekranda ve radyo listesinde görünür.

## Bilinen eksikler

- Kayan yazıdaki kuş hareket etmiyor.
- Kilit ekranı widget'ı yok.
- AdMob hesabı askıda: gerçek reklam dolmuyor.
