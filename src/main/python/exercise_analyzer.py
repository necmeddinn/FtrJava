import numpy as np
import logging
import json
import os
from datetime import datetime

# Configure logging
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')
logger = logging.getLogger("exercise_analyzer")

class ExerciseAnalyzer:
    """
    MediaPipe poz noktalarını kullanarak egzersiz analizini gerçekleştiren sınıf.
    """
    def __init__(self, exercise_data_dir="exercise_data"):
        """
        Egzersiz analizörü başlatıcı.
        
        Args:
            exercise_data_dir: Egzersiz verilerinin kaydedileceği dizin
        """
        self.exercise_data_dir = exercise_data_dir
        
        # Egzersiz verilerinin kaydedileceği dizini oluştur
        os.makedirs(self.exercise_data_dir, exist_ok=True)
        
        # Egzersiz sayaçları
        self.total_attempts = 0
        self.correct_attempts = 0
        self.current_exercise = None
        self.last_exercise_state = None
        self.last_elbow_angle = None
        self.movement_direction = None
        self.movement_progress = 0.0
        
        # Egzersiz tanımları ve eşik değerleri
        self.exercise_definitions = {
            "squat": {
                "description": "Squat egzersizi analizi",
                "key_angles": [
                    # Diz açısı (kalça, diz, ayak bileği)
                    {"name": "knee_angle", "points": [23, 25, 27], "min_angle": 70, "max_angle": 170, "target_angle": 90},
                    # Kalça açısı (omuz, kalça, diz)
                    {"name": "hip_angle", "points": [11, 23, 25], "min_angle": 50, "max_angle": 170, "target_angle": 90}
                ],
                "rep_threshold": 30,  # Tekrar sayılması için açı değişimi eşiği
                "success_threshold": 0.8  # Başarılı sayılması için gereken doğruluk oranı
            },
            "shoulder_press": {
                "description": "Shoulder Press egzersizi analizi",
                "key_angles": [
                    # Sol dirsek açısı (omuz, dirsek, bilek)
                    {"name": "left_elbow_angle", "points": [11, 13, 15], "min_angle": 90, "max_angle": 170, "target_angle": 160},
                    # Sağ dirsek açısı (omuz, dirsek, bilek)
                    {"name": "right_elbow_angle", "points": [12, 14, 16], "min_angle": 90, "max_angle": 170, "target_angle": 160},
                    # Sol omuz açısı (kalça, omuz, dirsek)
                    {"name": "left_shoulder_angle", "points": [23, 11, 13], "min_angle": 80, "max_angle": 180, "target_angle": 170},
                    # Sağ omuz açısı (kalça, omuz, dirsek)
                    {"name": "right_shoulder_angle", "points": [24, 12, 14], "min_angle": 80, "max_angle": 180, "target_angle": 170}
                ],
                "rep_threshold": 40,
                "success_threshold": 0.8
            },
            "arm_raise": {
                "description": "Kol kaldırma egzersizi analizi",
                "key_angles": [
                    # Dirsek açısı (omuz, dirsek, bilek)
                    {"name": "elbow_angle", "points": [11, 13, 15], "min_angle": 150, "max_angle": 180, "target_angle": 170},
                    # Omuz açısı (kalça, omuz, dirsek)
                    {"name": "shoulder_angle", "points": [23, 11, 13], "min_angle": 0, "max_angle": 180, "target_angle": 90}
                ],
                "rep_threshold": 40,
                "success_threshold": 0.8
            },
            "leg_raise": {
                "description": "Bacak kaldırma egzersizi analizi",
                "key_angles": [
                    # Kalça açısı (omurga, kalça, diz)
                    {"name": "hip_angle", "points": [11, 23, 25], "min_angle": 90, "max_angle": 180, "target_angle": 135},
                ],
                "rep_threshold": 30,
                "success_threshold": 0.8
            }
        }
        
        logger.info(f"ExerciseAnalyzer başlatıldı. Desteklenen egzersizler: {list(self.exercise_definitions.keys())}")
    
    def set_exercise_type(self, exercise_type):
        """
        Analiz edilecek egzersiz tipini ayarlar.
        
        Args:
            exercise_type: Egzersiz tipi (squat, arm_raise, leg_raise, shoulder_press)
            
        Returns:
            bool: Egzersiz tipi geçerli ise True, değilse False
        """
        if exercise_type in self.exercise_definitions:
            self.current_exercise = exercise_type
            self.total_attempts = 0
            self.correct_attempts = 0
            self.last_exercise_state = None
            self.last_elbow_angle = None
            self.movement_direction = None
            self.movement_progress = 0.0
            logger.info(f"Egzersiz tipi '{exercise_type}' olarak ayarlandı")
            return True
        else:
            logger.error(f"Geçersiz egzersiz tipi: {exercise_type}. Desteklenen tipler: {list(self.exercise_definitions.keys())}")
            return False
    
    def analyze_pose(self, landmarks):
        """
        Poz noktalarını analiz eder ve mevcut egzersiz için değerlendirme yapar.
        
        Args:
            landmarks: MediaPipe'dan gelen poz noktaları
            
        Returns:
            dict: Analiz sonuçları
        """
        if not landmarks or self.current_exercise is None:
            logger.warning("Analiz için geçerli poz noktaları veya egzersiz tipi yok")
            return {
                "is_correct": False,
                "message": "Poz tespit edilemedi veya egzersiz tipi seçilmedi",
                "angles": {},
                "is_rep_complete": False
            }
        
        exercise_def = self.exercise_definitions[self.current_exercise]
        angles = {}
        angle_scores = []
        form_errors = 0
        
        # Her bir açı için ölçüm yap ve değerlendir
        for angle_def in exercise_def["key_angles"]:
            p1, p2, p3 = angle_def["points"]
            
            try:
                # Açıyı hesapla
                angle = self.calculate_angle(landmarks[p1], landmarks[p2], landmarks[p3])
                angles[angle_def["name"]] = angle
                
                # Açının hedef aralıkta olup olmadığını kontrol et
                min_angle = angle_def["min_angle"]
                max_angle = angle_def["max_angle"]
                target = angle_def["target_angle"]
                
                # Açı puanını hesapla (1.0 = mükemmel, 0.0 = çok kötü)
                if min_angle <= angle <= max_angle:
                    # Hedef açıya yakınlık puanı
                    deviation = abs(angle - target) / (max_angle - min_angle)
                    score = max(0.0, 1.0 - deviation)
                    angle_scores.append(score)
                else:
                    angle_scores.append(0.0)
                    form_errors += 1  # Açı aralık dışında, form hatası artır
            except Exception as e:
                logger.error(f"Açı hesaplamada hata: {e}")
                angles[angle_def["name"]] = 0
                angle_scores.append(0.0)
                form_errors += 1  # Hesaplama hatası, form hatası artır
        
        # Genel doğruluk puanı
        avg_score = sum(angle_scores) / len(angle_scores) if angle_scores else 0
        is_correct = avg_score >= exercise_def["success_threshold"]
        
        # Form kalitesi puanı (hatalar nedeniyle azalan)
        form_quality = max(0.0, 1.0 - (form_errors * 0.2))
        
        # Tekrar tamamlandı mı kontrol et
        is_rep_complete = False
        message = ""
        
        # Egzersiz tipine göre açı kontrolü
        if self.current_exercise == "shoulder_press":
            try:
                left_elbow_angle = angles.get("left_elbow_angle", 0)
                right_elbow_angle = angles.get("right_elbow_angle", 0)
                avg_elbow_angle = (left_elbow_angle + right_elbow_angle) / 2 if left_elbow_angle and right_elbow_angle else 0
                
                # İlk frame'de hareketi başlat
                if self.last_exercise_state is None:
                    if avg_elbow_angle < 120:
                        self.last_exercise_state = "down"
                        message = "Başlangıç pozisyonu: Kollarınız omuz hizasında. Yukarı kaldırın."
                        self.movement_direction = "up"
                    else:
                        self.last_exercise_state = "up"
                        message = "Başlangıç pozisyonu: Kollarınız yukarıda. Aşağı indirin."
                        self.movement_direction = "down"
                    
                    self.last_elbow_angle = avg_elbow_angle
                    return {
                        "is_correct": is_correct,
                        "message": message,
                        "angles": angles,
                        "is_rep_complete": False,
                        "total_attempts": self.total_attempts,
                        "correct_attempts": self.correct_attempts,
                        "incorrect_attempts": self.total_attempts - self.correct_attempts,
                        "accuracy": self.correct_attempts / self.total_attempts if self.total_attempts > 0 else 0,
                        "movement_state": self.last_exercise_state,
                        "form_quality": form_quality
                    }
                
                # Açı değişimini hesapla
                angle_change = avg_elbow_angle - self.last_elbow_angle if self.last_elbow_angle is not None else 0
                
                # Omuz hizasını kontrol et
                shoulder_alignment_score = self.check_shoulder_alignment(landmarks)
                if shoulder_alignment_score < 0.8:
                    form_errors += 1
                
                # Kol hizasını kontrol et
                arm_alignment_score = self.check_arm_alignment(landmarks)
                if arm_alignment_score < 0.8:
                    form_errors += 1
                
                # Form kalitesini güncelle
                form_quality = max(0.0, 1.0 - (form_errors * 0.2)) * (shoulder_alignment_score + arm_alignment_score) / 2
                
                # Hareketi tespit et ve izle
                if self.last_exercise_state == "down":
                    if avg_elbow_angle > 150:  # Kollar yukarıda
                        self.last_exercise_state = "up"
                        
                        if is_correct:
                            message = "Kollar yukarıda! Mükemmel pozisyon."
                        else:
                            message = "Kollar yukarıda ama omuz hizanıza dikkat edin."
                        
                        self.movement_direction = "down"
                        self.movement_progress = 1.0  # Tam yukarı
                    elif angle_change > 0:  # Kaldırıyor
                        self.movement_direction = "up"
                        self.movement_progress = (avg_elbow_angle - 90) / (160 - 90)  # 90-160 arası
                        progress_percent = int(self.movement_progress * 100)
                        message = f"Kaldırıyorsunuz... %{progress_percent} tamamlandı."
                    elif angle_change < -3:  # Yanlış yöne hareket
                        message = "HATA: Kollarınızı yukarı kaldırırken aşağı indirmeyin."
                        is_correct = False
                        form_errors += 1
                    else:  # Hareketsiz
                        message = "Kollarınızı yukarıya doğru kaldırın."
                
                elif self.last_exercise_state == "up":
                    if avg_elbow_angle < 100:  # Kollar aşağıda, tekrar tamamlandı
                        self.last_exercise_state = "down"
                        self.total_attempts += 1
                        if is_correct and form_quality >= 0.7:  # %70 form kalitesi eşiği
                            self.correct_attempts += 1
                        is_rep_complete = True
                        
                        # Doğruluk yüzdesi
                        accuracy = self.correct_attempts / self.total_attempts if self.total_attempts > 0 else 0
                        accuracy_percent = int(accuracy * 100)
                        
                        self.movement_direction = "up"
                        self.movement_progress = 0.0  # Tam aşağı
                        
                        if is_correct and form_quality >= 0.7:
                            message = f"Doğru tekrar! Toplam {self.total_attempts} tekrar, {accuracy_percent}% doğruluk."
                        else:
                            message = f"Tekrar tamamlandı, ancak form hatanız var. {accuracy_percent}% doğruluk."
                    elif angle_change < 0:  # İndiriyor
                        self.movement_direction = "down"
                        self.movement_progress = 1.0 - (avg_elbow_angle - 90) / (160 - 90)
                        progress_percent = int(self.movement_progress * 100)
                        message = f"İndiriyorsunuz... %{progress_percent} tamamlandı."
                    elif angle_change > 3:  # Yanlış yöne hareket
                        message = "HATA: Kollarınızı aşağı indirirken yukarı kaldırmayın."
                        is_correct = False
                        form_errors += 1
                    else:  # Hareketsiz
                        message = "Kollarınızı aşağıya doğru indirin."
                
                # Açıyı güncelle
                self.last_elbow_angle = avg_elbow_angle
                
            except Exception as e:
                logger.error(f"Shoulder Press analiz hatası: {e}")
                message = "Analiz hatası oluştu. Lütfen pozisyonunuzu düzeltin."
                is_correct = False
                form_quality = 0.0
                
        else:
            # Diğer egzersizler için mevcut mantığı kullan
            main_angle_name = exercise_def["key_angles"][0]["name"]
            main_angle = angles.get(main_angle_name, 0)
            
            # Egzersiz durumunu güncelle ve tekrarları say
            if self.last_exercise_state is None:
                self.last_exercise_state = "up" if main_angle > 120 else "down"
            else:
                if self.last_exercise_state == "down" and main_angle > 120:
                    # Down'dan up'a geçiş - bir tekrar tamamlandı
                    self.last_exercise_state = "up"
                    self.total_attempts += 1
                    if is_correct and form_quality >= 0.7:
                        self.correct_attempts += 1
                    is_rep_complete = True
                    logger.info(f"Tekrar tamamlandı! Toplam: {self.total_attempts}, Doğru: {self.correct_attempts}")
                elif self.last_exercise_state == "up" and main_angle < 100:
                    # Up'dan down'a geçiş
                    self.last_exercise_state = "down"
            
            # Geri bildirim mesajı oluştur
            if not is_correct:
                message = self.generate_feedback(angles, exercise_def)
            else:
                message = "Doğru hareket! Devam edin."
                
            # Tekrar tamamlandıysa ekstra bilgi ekle
            if is_rep_complete:
                accuracy = self.correct_attempts / self.total_attempts if self.total_attempts > 0 else 0
                message += f" Tekrar {self.total_attempts} tamamlandı. ({int(accuracy * 100)}% doğruluk)"
        
        # Sonuçları döndür
        return {
            "is_correct": is_correct,
            "message": message,
            "angles": angles,
            "is_rep_complete": is_rep_complete,
            "total_attempts": self.total_attempts,
            "correct_attempts": self.correct_attempts,
            "incorrect_attempts": self.total_attempts - self.correct_attempts,
            "accuracy": self.correct_attempts / self.total_attempts if self.total_attempts > 0 else 0,
            "movement_state": self.last_exercise_state,
            "movement_progress": self.movement_progress,
            "movement_direction": self.movement_direction,
            "form_quality": form_quality
        }
    
    def check_shoulder_alignment(self, landmarks):
        """
        Omuzların doğru hizalanıp hizalanmadığını kontrol eder.
        
        Args:
            landmarks: MediaPipe'dan gelen poz noktaları
        
        Returns:
            float: Omuz hizalama puanı (0-1 arası)
        """
        try:
            # Omuz noktaları
            left_shoulder = landmarks[11]
            right_shoulder = landmarks[12]
            
            # Y ekseninde fark (dikey hiza)
            y_diff = abs(left_shoulder.y - right_shoulder.y)
            
            # Omuzlar yaklaşık aynı yükseklikte olmalı
            alignment_score = max(0.0, 1.0 - y_diff * 10)  # y_diff 0.1'den büyükse puan düşer
            
            return alignment_score
        except Exception as e:
            logger.error(f"Omuz hizalama kontrolünde hata: {e}")
            return 0.0
    
    def check_arm_alignment(self, landmarks):
        """
        Kolların doğru hizalanıp hizalanmadığını kontrol eder.
        
        Args:
            landmarks: MediaPipe'dan gelen poz noktaları
        
        Returns:
            float: Kol hizalama puanı (0-1 arası)
        """
        try:
            # Omuz ve bilek noktaları
            left_shoulder = landmarks[11]
            right_shoulder = landmarks[12]
            left_wrist = landmarks[15]
            right_wrist = landmarks[16]
            
            # X ekseninde fark (yatay hiza)
            left_x_diff = abs(left_wrist.x - left_shoulder.x)
            right_x_diff = abs(right_wrist.x - right_shoulder.x)
            
            # Bilekler omuzların üzerinde olmalı
            left_score = max(0.0, 1.0 - left_x_diff * 10)
            right_score = max(0.0, 1.0 - right_x_diff * 10)
            
            return (left_score + right_score) / 2.0
        except Exception as e:
            logger.error(f"Kol hizalama kontrolünde hata: {e}")
            return 0.0
    
    def calculate_angle(self, landmark1, landmark2, landmark3):
        """
        Üç nokta arasındaki açıyı hesaplar.
        
        Args:
            landmark1: Birinci nokta
            landmark2: İkinci nokta (açının tepe noktası)
            landmark3: Üçüncü nokta
            
        Returns:
            angle: Derece cinsinden açı
        """
        try:
            # Koordinatları al
            x1, y1 = landmark1.x, landmark1.y
            x2, y2 = landmark2.x, landmark2.y
            x3, y3 = landmark3.x, landmark3.y
            
            # Vektörleri hesapla
            v1 = [x1 - x2, y1 - y2]
            v2 = [x3 - x2, y3 - y2]
            
            # Açıyı hesapla
            dot_product = v1[0] * v2[0] + v1[1] * v2[1]
            magnitude1 = np.sqrt(v1[0]**2 + v1[1]**2)
            magnitude2 = np.sqrt(v2[0]**2 + v2[1]**2)
            
            if magnitude1 < 0.001 or magnitude2 < 0.001:
                return 0
            
            cos_angle = dot_product / (magnitude1 * magnitude2)
            cos_angle = min(1.0, max(-1.0, cos_angle))  # Sayısal hatalardan kaçınmak için sınırla
            
            angle_rad = np.arccos(cos_angle)
            angle_deg = np.degrees(angle_rad)
            
            return angle_deg
        except Exception as e:
            logger.error(f"Açı hesaplamada hata: {e}")
            return 0
    
    def generate_feedback(self, angles, exercise_def):
        """
        Ölçülen açılara göre geri bildirim mesajı oluşturur.
        
        Args:
            angles: Ölçülen açılar sözlüğü
            exercise_def: Egzersiz tanım bilgileri
            
        Returns:
            str: Geri bildirim mesajı
        """
        feedback = "Form iyileştirme önerileri: "
        issues_found = False
        
        for angle_def in exercise_def["key_angles"]:
            name = angle_def["name"]
            min_angle = angle_def["min_angle"]
            max_angle = angle_def["max_angle"]
            target = angle_def["target_angle"]
            
            if name in angles:
                angle = angles[name]
                
                if angle < min_angle:
                    feedback += f"{name.replace('_', ' ')} çok dar ({angle:.1f}°), {min_angle}° olmalı. "
                    issues_found = True
                elif angle > max_angle:
                    feedback += f"{name.replace('_', ' ')} çok geniş ({angle:.1f}°), {max_angle}° olmalı. "
                    issues_found = True
                elif abs(angle - target) > (max_angle - min_angle) * 0.2:
                    feedback += f"{name.replace('_', ' ')} ideal değil ({angle:.1f}°), {target}° olmalı. "
                    issues_found = True
        
        if not issues_found:
            feedback = "Küçük form düzeltmeleri yapın. Egzersize devam edin."
            
        return feedback
    
    def save_exercise_data(self, user_id, exercise_type, repetitions, correct_repetitions):
        """
        Egzersiz sonuçlarını kaydeder.
        
        Args:
            user_id: Kullanıcı ID'si
            exercise_type: Egzersiz tipi
            repetitions: Toplam tekrar sayısı
            correct_repetitions: Doğru tekrar sayısı
            
        Returns:
            bool: Kayıt başarılı ise True, değilse False
        """
        try:
            # Kullanıcı dizinini oluştur
            user_dir = os.path.join(self.exercise_data_dir, str(user_id))
            os.makedirs(user_dir, exist_ok=True)
            
            # Egzersiz verilerini yükle
            data_file = os.path.join(user_dir, "exercise_data.json")
            exercises = []
            
            if os.path.exists(data_file):
                with open(data_file, "r") as f:
                    try:
                        exercises = json.load(f)
                    except json.JSONDecodeError:
                        exercises = []
            
            # Yeni egzersiz verisi ekle
            accuracy = correct_repetitions / repetitions if repetitions > 0 else 0
            new_exercise = {
                "date": datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
                "exercise_type": exercise_type,
                "repetitions": repetitions,
                "correct_repetitions": correct_repetitions,
                "accuracy": accuracy
            }
            
            exercises.append(new_exercise)
            
            # Verileri kaydet
            with open(data_file, "w") as f:
                json.dump(exercises, f, indent=2)
                
            logger.info(f"Egzersiz verileri kaydedildi: {user_id}, {exercise_type}, {repetitions} tekrar, {correct_repetitions} doğru")
            return True
            
        except Exception as e:
            logger.error(f"Egzersiz verilerini kaydetme hatası: {e}")
            return False
    
    def get_exercise_data(self, user_id):
        """
        Kaydedilmiş egzersiz verilerini getirir.
        
        Args:
            user_id: Kullanıcı ID'si
            
        Returns:
            list: Egzersiz verileri listesi
        """
        try:
            # Kullanıcı dizinini kontrol et
            user_dir = os.path.join(self.exercise_data_dir, str(user_id))
            data_file = os.path.join(user_dir, "exercise_data.json")
            
            if not os.path.exists(data_file):
                logger.warning(f"Kullanıcı için egzersiz verisi bulunamadı: {user_id}")
                return []
            
            # Egzersiz verilerini yükle
            with open(data_file, "r") as f:
                try:
                    exercises = json.load(f)
                    return exercises
                except json.JSONDecodeError:
                    logger.error(f"Geçersiz JSON verisi: {data_file}")
                    return []
                
        except Exception as e:
            logger.error(f"Egzersiz verilerini getirme hatası: {e}")
            return []
    
    def reset_counters(self):
        """
        Egzersiz sayaçlarını sıfırlar.
        
        Returns:
            bool: İşlem başarılı ise True
        """
        self.total_attempts = 0
        self.correct_attempts = 0
        self.last_exercise_state = None
        self.last_elbow_angle = None
        self.movement_direction = None
        self.movement_progress = 0.0
        
        logger.info("Egzersiz sayaçları sıfırlandı")
        return True 