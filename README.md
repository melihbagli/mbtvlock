# MB Tv Lock

Android TV cihazları (ör. **Hiremco Matrix Pro**) için kumanda (D-Pad, rakam tuşları ve Air Mouse) uyumlu, hafif ve hızlı uygulama kilitleme uygulaması.

## Özellikler

- **4 Haneli PIN Koruması:** Ekrandaki tuş takımı veya TV kumandasının `0–9` rakam tuşlarıyla hızlı giriş. PIN kodu tuzlanmış SHA-256 özeti olarak saklanır.
- **Anında Kilitleme ve Tekrar Kilitleme:** Kilitli bir uygulama açıldığında tam ekran PIN ekranı gelir. Uygulamadan çıkıldığında kilit anında yeniden devreye girer.
- **Açılışta Otomatik Başlama:** Cihaz yeniden başlatıldığında (Standart Boot ve `QUICKBOOT_POWERON` dahil) kilit koruması otomatik olarak aktif kalır.
- **Android TV Arayüzü:** Açık renkli, yüksek kontrastlı 10-foot TV tasarımı. Hem Android TV (Leanback) hem de standart Android uygulamalarını listeler.

## Derleme

JDK 17 veya 21 ile:

```powershell
.\gradlew.bat assembleDebug
```

Oluşturulan APK: `app/build/outputs/apk/debug/app-debug.apk`

## Hiremco Matrix Pro / Android TV Kurulumu

### 1. APK Yükleme (ADB ile)
```powershell
adb connect <CIHAZ_IP>:5555
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
*(Alternatif olarak APK dosyasını USB bellek ile cihaza kopyalayıp dosya yöneticisinden yükleyebilirsiniz.)*

### 2. Erişilebilirlik İznini Etkinleştirme
Uygulama içinden **Erişilebilirlik İzni → Ayarları Aç** yolunu izleyerek **MB Tv Lock Koruma Servisi** seçeneğini açın.

Cihaz ayarlarında Erişilebilirlik menüsü gizliyse ADB üzerinden etkinleştirebilirsiniz:
```powershell
adb shell settings put secure enabled_accessibility_services com.tvapplock/com.tvapplock.service.AppLockAccessibilityService
adb shell settings put secure accessibility_enabled 1
```
