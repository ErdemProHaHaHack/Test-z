# Bilgi Arenası — GitHub Üzerinden APK Oluşturma

Bu depo, **GitHub Actions** ile otomatik olarak Android `.apk` dosyası üretmek için hazırlanmıştır.

## Hızlı Kurulum (Debug APK)

1. AI Studio'daki **GitHub** bağlantısını kullanarak projeyi kendi GitHub deponuza gönderin.
2. GitHub deponuzda **Actions** sekmesini açın.
3. Sol menüden **Build Android APK** iş akışını seçin.
4. **Run workflow** butonuna tıklayın (`debug` seçili kalsın) ve çalıştırmayı başlatın.
5. İşlem tamamlandığında sayfanın altındaki **Artifacts** bölümünden `bilgi-arenasi-debug-apk` dosyasını indirip ZIP içindeki `.apk` dosyasını telefonunuza kurun.

> **Not:** `main` veya `master` dalına yapılan her gönderimde (push) Debug APK otomatik olarak derlenir. `debug.keystore.base64` dosyası mevcut olduğu için derleme sırasında otomatik çözülür ve Google Giriş parmak izi korunur.

## İmzalı Release APK (İsteğe Bağlı)

İmzalı sürüm APK üretmek için GitHub deponuzda **Settings > Secrets and variables > Actions** altında şu secret değerlerini ekleyin:

- `RELEASE_KEYSTORE_BASE64`: İmza anahtarınızın (`.jks`, alias: `upload`) Base64 metni
- `STORE_PASSWORD`: Keystore şifresi
- `KEY_PASSWORD`: Anahtar şifresi

Ardından **Actions > Build Android APK > Run workflow** kısmında `release` seçeneğini seçin; çıktı `bilgi-arenasi-release-apk` olarak indirilebilir.
