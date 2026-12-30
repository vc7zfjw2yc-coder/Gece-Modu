# Gece Modu (Nebula Cosmos 4K SE)

Tüm uygulamaların (Netflix, YouTube…) üstüne şeffaf bir karartma + sıcak ton katmanı koyar.

## Kurulum
1. Repoya yükle → **Actions** → "APK Derle" → `GeceModu-APK` indir → projektöre kur.
2. Uygulamayı aç → **İzin ekranını aç** → "Diğer uygulamaların üzerinde göster" izni ver.
   Ekran açılmazsa bilgisayardan bir kez:
   `adb shell appops set com.alikiyak.gecemodu SYSTEM_ALERT_WINDOW allow`

## Tek tuş
- **Ana ekran simgesi:** "Gece Modu Aç/Kapat" (her açılışta Kapalı → Gece → Sinema Karanlığı → Kapalı)
- **Kumanda tuşu (isteğe bağlı):** Uygulamada *Tuş öğret* → az kullandığın bir tuşa bas →
  Ayarlar > Sistem > Erişilebilirlik > "Gece Modu Kumanda Kısayolu"nu aç.
  Ayar yoksa: `adb shell settings put secure enabled_accessibility_services com.alikiyak.gecemodu/.KeyService`
  (Bu komut başka açık erişilebilirlik servislerini kapatır.)

## Notlar
- Katman pikselleri karartır; lambanın ışık gücünü düşürmez. Siyah seviyesi için cihazın kendi parlaklık/eko ayarı ayrıca kullanılabilir.
- APK sabit anahtarla imzalanır, yeni sürümler eskisinin üstüne kurulur.

Yönetici: Ali Kıyak
