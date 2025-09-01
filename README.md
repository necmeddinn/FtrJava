# PhyVision - Fizik Tedavi Egzersiz Analizi

PhyVision, fizyoterapi egzersizlerinin doğruluğunu kontrol eden bir Java masaüstü uygulamasıdır. Bu uygulama, Swing kullanılarak geliştirilmiştir ve Python entegrasyonu ile gelişmiş pose tespiti yeteneklerine sahiptir.

## Özellikler

- Kullanıcı girişi ve kayıt sistemi
- Fizyoterapi egzersizlerinin analizi
- Egzersiz doğruluğunun kontrolü
- MediaPipe ve OpenCV kullanarak gelişmiş pose tespiti (Python entegrasyonu)
- Çeşitli egzersiz türleri için özel analiz

## Python Entegrasyonu

Bu proje, gelişmiş pose tespiti için Python kodlarını entegre eder:

- MediaPipe ve OpenCV kullanarak gerçek zamanlı pose tespiti
- Flask REST API ile Java-Python iletişimi
- Otomatik Python ortamı kurulumu ve yönetimi
- Çeşitli egzersiz türleri için özelleştirilmiş analiz

Python entegrasyonu hakkında daha fazla bilgi için [Python README](src/main/python/README.md) dosyasına bakın.

## Geliştirme

Bu proje Maven ile yönetilmektedir. Projeyi geliştirmek için:

1. Projeyi klonlayın
2. Maven bağımlılıklarını yükleyin
3. IDE'nizde projeyi açın ve çalıştırın

```bash
# Projeyi derlemek için
mvn clean compile

# Projeyi paketlemek için
mvn package

# Projeyi çalıştırmak için
java -jar target/phyvision-1.0-SNAPSHOT-jar-with-dependencies.jar

# Python entegrasyonu demo uygulamasını çalıştırmak için
java -cp target/phyvision-1.0-SNAPSHOT-jar-with-dependencies.jar com.phyvision.PythonIntegrationDemo
```

## Gereksinimler

- Java 11 veya üzeri
- Maven 3.6 veya üzeri
- Python 3.8 veya üzeri (Python entegrasyonu için) 