# Fizik Tedavi Egzersiz Analizi - Python Bileşeni

Bu klasör, fizik tedavi egzersizlerinin kamera ile analiz edilmesini sağlayan Python bileşenlerini içerir.

## Özellikler

- MediaPipe kullanarak gerçek zamanlı poz tespiti
- Farklı egzersiz türleri için açı analizi ve geri bildirim
- Flask API ile Java uygulamasına entegrasyon
- Egzersiz verilerinin kaydedilmesi ve analizi

## Kurulum

Gerekli Python paketlerini yüklemek için:

```bash
pip install -r requirements.txt
```

## Kullanım

Flask sunucusunu başlatmak için:

```bash
python pose_server.py
```

Sunucu varsayılan olarak 5001 portunda çalışır (macOS'ta AirPlay ile çakışmayı önlemek için).

## API Endpoints

- `POST /api/start`: Kamerayı başlatır
- `POST /api/stop`: Kamerayı durdurur
- `POST /api/detect`: Poz tespiti yapar ve egzersiz analizi sonuçlarını döndürür
- `POST /api/save_exercise`: Egzersiz verilerini kaydeder
- `GET /api/get_exercises`: Kullanıcının egzersiz verilerini alır
- `POST /api/reset`: Egzersiz sayaçlarını sıfırlar
- `GET /api/status`: Sunucu durumunu kontrol eder

## Dosyalar

- `pose_server.py`: Flask API sunucusu
- `improved_pose_detection.py`: MediaPipe ile poz tespiti yapan sınıf
- `exercise_analyzer.py`: Poz verilerini analiz eden ve egzersiz değerlendirmesi yapan sınıf

## Desteklenen Egzersizler

- Squat (Çömelme)
- Arm Raise (Kol Kaldırma)
- Leg Raise (Bacak Kaldırma)

## Sorun Giderme

- Kamera başlatma sorunları için birden fazla kamera indeksi (0, 1, 2) denenir
- Detaylı hata ayıklama için loglama sistemi mevcuttur
- Kamera çalışmazsa terminalde hata mesajlarını kontrol edin 