import cv2
import mediapipe as mp
import numpy as np
import math
import logging
import time
import os
import ssl

# macOS SSL sertifika sorununu geçici olarak çözmek için
# UYARI: Bu, güvenlik için en iyi uygulama değildir, geliştirme ortamında kullanılabilir
try:
    ssl._create_default_https_context = ssl._create_unverified_context
    logging.info("SSL sertifika doğrulaması devre dışı bırakıldı (geliştirme amaçlı)")
except Exception as e:
    logging.warning(f"SSL bağlamı değiştirilemedi: {e}")

# Configure logging
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')
logger = logging.getLogger("pose_detection")

class ImprovedPoseDetection:
    """
    MediaPipe kullanarak gelişmiş poz tespiti yapan sınıf.
    """
    def __init__(self, min_detection_confidence=0.5, min_tracking_confidence=0.5):
        """
        MediaPipe Pose ile gelişmiş poz tespiti için başlatıcı.
        
        Args:
            min_detection_confidence: Poz tespiti için minimum güven eşiği
            min_tracking_confidence: Poz takibi için minimum güven eşiği
        """
        try:
            # MediaPipe Pose modülünü başlat
            self.mp_pose = mp.solutions.pose
            self.pose = self.mp_pose.Pose(
                static_image_mode=False,
                model_complexity=2,  # En doğru model
                smooth_landmarks=True,
                enable_segmentation=False,
                min_detection_confidence=min_detection_confidence,
                min_tracking_confidence=min_tracking_confidence
            )
            self.mp_drawing = mp.solutions.drawing_utils
            self.mp_drawing_styles = mp.solutions.drawing_styles
            
            # Model değişkenleri
            self.detection_failures = 0
            self.max_failures = 10
            self.last_landmarks = None
            self.static_mode_fallback = False
            
            logger.info(f"ImprovedPoseDetection başlatıldı. Güven eşikleri: {min_detection_confidence}, {min_tracking_confidence}")
        except Exception as e:
            logger.error(f"MediaPipe başlatılırken hata: {e}")
            raise
    
    def detect_pose(self, image):
        """
        Görüntüde poz tespiti yapar.
        
        Args:
            image: Giriş görüntüsü (BGR formatında)
            
        Returns:
            landmarks: Tespit edilen poz noktaları, tespit edilemezse None
            processed_image: Poz noktaları çizilmiş görüntü
        """
        try:
            start_time = time.time()
            
            # Görüntünün geçerli olup olmadığını kontrol et
            if image is None or image.size == 0:
                logger.error("Hata: detect_pose'a geçersiz görüntü verildi")
                return None, image if image is not None else None
            
            # Görüntüyü küçült (performans için)
            h, w = image.shape[:2]
            if max(h, w) > 640:
                scale = 640 / max(h, w)
                image_resized = cv2.resize(image, (int(w * scale), int(h * scale)))
            else:
                image_resized = image
                scale = 1.0
            
            # BGR görüntüyü RGB'ye dönüştür
            image_rgb = cv2.cvtColor(image_resized, cv2.COLOR_BGR2RGB)
            
            # Ardışık tespit hatalarına göre static mode'u ayarla
            if self.detection_failures > self.max_failures:
                if not self.static_mode_fallback:
                    logger.warning(f"Çok fazla tespit hatası, static mode'a geçiliyor")
                    # Yeni bir Pose nesnesi oluştur (static mode açık)
                    self.pose.close()
                    self.pose = self.mp_pose.Pose(
                        static_image_mode=True,
                        model_complexity=2,
                        min_detection_confidence=0.2,  # Daha düşük eşik değeri
                        min_tracking_confidence=0.2
                    )
                    self.static_mode_fallback = True
            elif self.detection_failures == 0 and self.static_mode_fallback:
                # Tekrar normal moda dön
                logger.info("Tespit başarılı, normal moda dönülüyor")
                self.pose.close()
                self.pose = self.mp_pose.Pose(
                    static_image_mode=False,
                    model_complexity=2,
                    smooth_landmarks=True,
                    min_detection_confidence=0.5,
                    min_tracking_confidence=0.5
                )
                self.static_mode_fallback = False
            
            # Görüntüyü işle ve poz noktalarını al
            results = self.pose.process(image_rgb)
            
            # Görselleştirme için görüntünün bir kopyasını oluştur
            processed_image = image.copy()
            
            if results.pose_landmarks:
                # Ardışık hata sayacını sıfırla
                self.detection_failures = 0
                
                # Landmark'ları sakla
                self.last_landmarks = results.pose_landmarks
                
                # Poz noktalarını görüntü üzerine çiz
                self.mp_drawing.draw_landmarks(
                    processed_image,
                    results.pose_landmarks,
                    self.mp_pose.POSE_CONNECTIONS,
                    landmark_drawing_spec=self.mp_drawing_styles.get_default_pose_landmarks_style()
                )
                
                # Güven skorunu görüntü üzerine ekle
                confidence = self.get_pose_confidence(results.pose_landmarks)
                confidence_text = f"Güven: {confidence:.2f}"
                cv2.putText(processed_image, confidence_text, (10, 30), cv2.FONT_HERSHEY_SIMPLEX, 
                            0.7, (0, 255, 0), 2)
                
                # FPS değerini ekle
                elapsed_time = time.time() - start_time
                fps = 1.0 / elapsed_time if elapsed_time > 0 else 0
                cv2.putText(processed_image, f"FPS: {fps:.1f}", (10, 60), cv2.FONT_HERSHEY_SIMPLEX,
                            0.7, (0, 255, 0), 2)
                
                logger.info(f"Poz {len(results.pose_landmarks.landmark)} nokta ile tespit edildi (FPS: {fps:.1f})")
                return results.pose_landmarks.landmark, processed_image
            else:
                # Ardışık hata sayacını artır
                self.detection_failures += 1
                logger.warning(f"Poz tespit edilemedi (Hata: {self.detection_failures}/{self.max_failures})")
                
                # Son başarılı tespitteki landmark'ları kullan
                if self.last_landmarks is not None and self.detection_failures <= 3:
                    logger.info("Son başarılı tespit kullanılıyor")
                    
                    # Poz noktalarını görüntü üzerine çiz (son başarılı tespiti kullan)
                    self.mp_drawing.draw_landmarks(
                        processed_image,
                        self.last_landmarks,
                        self.mp_pose.POSE_CONNECTIONS,
                        landmark_drawing_spec=self.mp_drawing_styles.get_default_pose_landmarks_style()
                    )
                    
                    # Uyarı mesajı ekle
                    cv2.putText(processed_image, "Poz tespit edilemedi (son tespit kullanılıyor)", 
                                (10, 30), cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 165, 255), 2)
                    
                    return self.last_landmarks.landmark, processed_image
                else:
                    # Poz tespit edilemedi
                    cv2.putText(processed_image, "Poz tespit edilemedi", (10, 30), cv2.FONT_HERSHEY_SIMPLEX, 
                                0.7, (0, 0, 255), 2)
                    cv2.putText(processed_image, "Kameraya daha iyi görünmeye çalışın", (10, 60), 
                                cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 0, 255), 2)
                    
                    return None, processed_image
                
        except Exception as e:
            logger.error(f"detect_pose'da hata: {e}")
            import traceback
            logger.error(traceback.format_exc())
            return None, image if image is not None else None
    
    def get_pose_confidence(self, pose_landmarks):
        """
        Poz noktaları için ortalama güven skoru hesaplar.
        
        Args:
            pose_landmarks: MediaPipe'dan gelen poz noktaları
            
        Returns:
            float: Ortalama güven skoru
        """
        if not pose_landmarks or not hasattr(pose_landmarks, 'landmark'):
            return 0.0
            
        total_visibility = 0.0
        count = 0
        
        # Anahtar noktalara daha fazla ağırlık ver
        key_points = [0, 11, 12, 23, 24]  # Burun, omuzlar, kalçalar
        weights = {}
        
        for i in range(33):  # MediaPipe Pose 33 nokta tespit eder
            weights[i] = 2.0 if i in key_points else 1.0
        
        weighted_sum = 0.0
        total_weight = 0.0
        
        for i, landmark in enumerate(pose_landmarks.landmark):
            if hasattr(landmark, 'visibility'):
                weight = weights.get(i, 1.0)
                weighted_sum += landmark.visibility * weight
                total_weight += weight
                count += 1
                
        return weighted_sum / total_weight if total_weight > 0 else 0.0
    
    def calculate_angle(self, landmark1, landmark2, landmark3):
        """
        Üç nokta arasındaki açıyı hesaplar.
        
        Args:
            landmark1: Birinci nokta (eklem1)
            landmark2: İkinci nokta (eklem2, açının tepe noktası)
            landmark3: Üçüncü nokta (eklem3)
            
        Returns:
            angle: Derece cinsinden açı
        """
        # Koordinatları al
        x1, y1 = landmark1.x, landmark1.y
        x2, y2 = landmark2.x, landmark2.y
        x3, y3 = landmark3.x, landmark3.y
        
        # Dot product formülü kullanarak açıyı hesapla
        # Önce orta noktadan diğer iki noktaya vektörler oluştur
        vector1 = np.array([x1 - x2, y1 - y2])
        vector2 = np.array([x3 - x2, y3 - y2])
        
        # Vektörleri normalize et
        vector1_norm = np.linalg.norm(vector1)
        vector2_norm = np.linalg.norm(vector2)
        
        # Sıfıra bölünmeyi önle
        if vector1_norm == 0 or vector2_norm == 0:
            return 0.0
        
        # Dot product ve açıyı hesapla
        dot_product = np.dot(vector1, vector2) / (vector1_norm * vector2_norm)
        
        # Sayısal hataları önlemek için kırp
        dot_product = np.clip(dot_product, -1.0, 1.0)
        
        # Açıyı derece cinsinden al
        angle = np.degrees(np.arccos(dot_product))
        
        return angle
    
    def calculate_3d_angle(self, landmark1, landmark2, landmark3):
        """
        3D uzayda üç nokta arasındaki açıyı hesaplar.
        
        Args:
            landmark1: Birinci nokta (eklem1)
            landmark2: İkinci nokta (eklem2, açının tepe noktası)
            landmark3: Üçüncü nokta (eklem3)
            
        Returns:
            angle: Derece cinsinden açı
        """
        # 3D koordinatları al
        x1, y1, z1 = landmark1.x, landmark1.y, landmark1.z
        x2, y2, z2 = landmark2.x, landmark2.y, landmark2.z
        x3, y3, z3 = landmark3.x, landmark3.y, landmark3.z
        
        # Vektörleri hesapla
        vector1 = np.array([x1 - x2, y1 - y2, z1 - z2])
        vector2 = np.array([x3 - x2, y3 - y2, z3 - z2])
        
        # Vektörleri normalize et
        vector1_norm = np.linalg.norm(vector1)
        vector2_norm = np.linalg.norm(vector2)
        
        # Sıfıra bölünmeyi önle
        if vector1_norm == 0 or vector2_norm == 0:
            return 0.0
        
        # Dot product ve açıyı hesapla
        dot_product = np.dot(vector1, vector2) / (vector1_norm * vector2_norm)
        
        # Sayısal hataları önlemek için kırp
        dot_product = np.clip(dot_product, -1.0, 1.0)
        
        # Açıyı derece cinsinden al
        angle = np.degrees(np.arccos(dot_product))
        
        return angle
    
    def draw_angle(self, image, landmarks, landmark1_idx, landmark2_idx, landmark3_idx, 
                  color=(0, 255, 0), thickness=2, text_scale=0.5, text_color=(255, 255, 255)):
        """
        Görüntü üzerinde üç nokta arasındaki açıyı çizer.
        
        Args:
            image: Üzerine çizim yapılacak görüntü
            landmarks: Nokta listesi
            landmark1_idx, landmark2_idx, landmark3_idx: Noktaların indeksleri
            color: Açı yayının rengi
            thickness: Açı yayının kalınlığı
            text_scale: Metin ölçeği
            text_color: Metin rengi
            
        Returns:
            image: Açı çizilmiş görüntü
        """
        # Noktaları al
        landmark1 = landmarks[landmark1_idx]
        landmark2 = landmarks[landmark2_idx]
        landmark3 = landmarks[landmark3_idx]
        
        # Açıyı hesapla
        angle = self.calculate_angle(landmark1, landmark2, landmark3)
        
        # Normalize edilmiş koordinatları piksel koordinatlarına dönüştür
        h, w, _ = image.shape
        x1, y1 = int(landmark1.x * w), int(landmark1.y * h)
        x2, y2 = int(landmark2.x * w), int(landmark2.y * h)
        x3, y3 = int(landmark3.x * w), int(landmark3.y * h)
        
        # Çizgileri çiz
        cv2.line(image, (x1, y1), (x2, y2), color, thickness)
        cv2.line(image, (x3, y3), (x2, y2), color, thickness)
        
        # Açı metnini çiz
        text_pos = (x2, y2 - 10)
        cv2.putText(image, f"{angle:.1f}", text_pos, cv2.FONT_HERSHEY_SIMPLEX, 
                    text_scale, text_color, thickness)
        
        return image, angle
    
    def release(self):
        """
        Kaynakları serbest bırak.
        """
        try:
            if self.pose:
                self.pose.close()
                logger.info("MediaPipe Pose kaynakları serbest bırakıldı")
        except Exception as e:
            logger.error(f"MediaPipe Pose kapatılırken hata: {e}") 