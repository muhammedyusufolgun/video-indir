# Video İndir v1.3.2
Android 10+ ARM64 için yerel yt-dlp + FFmpeg video indirme arayüzü. Termux ve harici indirme sunucusu gerekmez. Yalnızca indirme hakkınız bulunan içeriklerde ve platform kurallarına uygun kullanın. MP4 çıktı, 1080/720/480p kalite hedefleri ve ilerleme. YouTube, Shorts ve diğer yt-dlp tarafından desteklenen HTTPS video adresleri. Hedef kalite kaynakta yoksa uygun mevcut çözünürlük seçilir; DRM veya hizmet kısıtları olan içerikler indirilemeyebilir. Android MediaStore ile Download/Video-İndir klasörüne kaydeder.

## Derleme
JDK 17, Android SDK 35 ve Gradle 8.9 ile `gradle :app:assembleDebug`. GitHub Actions APK'yı doğrular ve test sürümü olarak Releases bölümüne yükler. Debug imzası üretim imzası değildir; farklı CI çalıştırmalarında imza değişebilir, bu durumda önceki sürümü kaldırmanız gerekebilir. İndirme başarısı, Android 17 cihaz uyumu ve arka plan işlemleri gerçek cihazda doğrulanmalıdır. İşlem boyunca uygulamayı açık tutun.

## Bağımlılıklar
[youtubedl-android](https://github.com/yausername/youtubedl-android) 0.18.1 (GPL-3.0), FFmpeg, yt-dlp. Kaynak kod bu depoda; bağımlılık kaynakları ve lisansları bağlantılı projelerdedir.

## Motor güncellemesi
APK, resmi yt-dlp 2026.12.12 platform bağımsız Python arşivini içerir (SHA-256 64dc23fcd1838b1c085d20b4e60c63add7d8847f93348f58f28dc91ddf9a07cf). Derleme ve cihazda motor bütünlüğü denetlenir; ilk indirmede eski önbellek kopyası değiştirilir. Ağ üzerinden çalıştırılabilir kod güncellemesi yapılmaz. yt-dlp #15017'nin kapalı dosya regresyonu CI'da yerel gzip/deflate HTTP yanıtlarıyla test edilir. Gerçek haber bağlantıları cihazda ayrıca doğrulanmalıdır.

## Güvenlik
Sade arayüz yalnızca bağlantı, kalite ve indirme durumunu gösterir. Önceki CC0 örnekleri uygulama ekranından kaldırılmıştır; test bağlantıları CI kaynak listesinde tutulur. Bağlantıların başlangıcında HTTPS, port 443, alan adı ve DNS sonucu kontrolü uygulanır. Yerel/özel IP adresleri reddedilir; eklentiler/uzak bileşenler devre dışı bırakılır, MP4 kapsayıcı başlığı kontrol edilir. Bu önlemler yönlendirmelerin veya medya içeriğinin mutlak güvenliğini garanti etmez ve antivirüs taraması değildir. İndirilen dosyalar Video-İndir klasörüne kaydedilir.

Başlığa veya Sil düğmesine dokunmak bağlantıyı, ilerlemeyi (%0) ve durum bilgisini (Hazır) sıfırlar; varsa devam eden işlemin iptalini talep eder. Daha önce kaydedilen videolar silinmez.
