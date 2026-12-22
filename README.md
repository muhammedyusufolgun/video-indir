# Video İndir v1.1
Android 10+ ARM64 için yerel yt-dlp + FFmpeg video indirme arayüzü. Termux ve harici indirme sunucusu gerekmez. Yalnızca indirme hakkınız bulunan içeriklerde ve platform kurallarına uygun kullanın. MP4 çıktı, 1080/720/480p kalite hedefleri ve ilerleme. YouTube, Shorts ve diğer yt-dlp tarafından desteklenen HTTP(S) video adresleri. Hedef kalite kaynakta yoksa uygun mevcut çözünürlük seçilir; DRM veya hizmet kısıtları olan içerikler indirilemeyebilir. Android MediaStore ile Download/OlgunVideo klasörüne kaydeder.

## Derleme
JDK 17, Android SDK 35 ve Gradle 8.9 ile `gradle :app:assembleDebug`. GitHub Actions APK'yı doğrular ve test sürümü olarak Releases bölümüne yükler. Debug imzası üretim imzası değildir; farklı CI çalıştırmalarında imza değişebilir, bu durumda önceki sürümü kaldırmanız gerekebilir. İndirme başarısı, Android 17 cihaz uyumu ve arka plan işlemleri gerçek cihazda doğrulanmalıdır. İşlem boyunca uygulamayı açık tutun.

## Bağımlılıklar
[youtubedl-android](https://github.com/yausername/youtubedl-android) 0.18.1 (GPL-3.0), FFmpeg, yt-dlp. Kaynak kod bu depoda; bağımlılık kaynakları ve lisansları bağlantılı projelerdedir.
