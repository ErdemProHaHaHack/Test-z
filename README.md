# Bilgi Arenası — GitHub Üzerinden APK Oluşturma

Bu depo, **GitHub Actions** ile otomatik olarak Android `.apk` dosyası üretmek için hazırlanmıştır.

## Hızlı Kurulum (Debug APK)

1. AI Studio'daki **GitHub** bağlantısını kullanarak projeyi kendi GitHub deponuza gönderin.
2. GitHub deponuzda **Actions** sekmesini açın.
3. Sol menüden **Build Android APK** iş akışını seçin.
4. **Run workflow** butonuna tıklayın (`debug` seçili kalsın) ve çalıştırmayı başlatın.
5. İşlem tamamlandığında sayfanın altındaki **Artifacts** bölümünden `bilgi-arenasi-debug-apk` dosyasını indirip ZIP içindeki `.apk` dosyasını telefonunuza kurun.

> **Canlı Firebase / Google Giriş için (İsteğe Bağlı):** GitHub aktarımında `app/google-services.json` dosyası dışarıda bırakılırsa iş akışı derlemenin tamamlanması için geçici bir şablon kullanır. Gerçek Firebase/Gemini/Google Giriş bağlantısını APK'ya dahil etmek için **Settings > Secrets and variables > Actions** altında şu secret'ları ekleyebilirsiniz:
> - `GOOGLE_SERVICES_JSON_BASE64`: `app/google-services.json` dosyasının Base64 metni
> - `FIREBASE_APPLET_CONFIG_XML_BASE64`: `app/src/main/res/values/firebase_applet_config.xml` dosyasının Base64 metni

## İmzalı Release APK (İsteğe Bağlı)

İmzalı sürüm APK üretmek için GitHub deponuzda **Settings > Secrets and variables > Actions** altında şu secret değerlerini ekleyin:

- `RELEASE_KEYSTORE_BASE64`: İmza anahtarınızın (`.jks`, alias: `upload`) Base64 metni
- `STORE_PASSWORD`: Keystore şifresi
- `KEY_PASSWORD`: Anahtar şifresi

Ardından **Actions > Build Android APK > Run workflow** kısmında `release` seçeneğini seçin; çıktı `bilgi-arenasi-release-apk` olarak indirilebilir.
