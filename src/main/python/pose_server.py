import os
import cv2
import base64
import json
import logging
import threading
import time
import numpy as np
from flask import Flask, request, jsonify
from flask_cors import CORS
from improved_pose_detection import ImprovedPoseDetection
from exercise_analyzer import ExerciseAnalyzer

# Configure logging
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')
logger = logging.getLogger("pose_server")

app = Flask(__name__)
CORS(app)  # Enable CORS for all routes

# Global variables
camera = None
camera_lock = threading.Lock()
frame_thread = None
latest_frame = None
stop_thread = False
pose_detector = None
exercise_analyzer = ExerciseAnalyzer()

# NumPy değerlerini standart Python değerlerine dönüştürmek için yardımcı fonksiyon
def numpy_to_python(obj):
    """
    NumPy değerlerini JSON serileştirilebilir Python nesnelerine dönüştürür.
    
    Args:
        obj: Herhangi bir nesne
        
    Returns:
        JSON serileştirilebilir bir Python nesnesi
    """
    if isinstance(obj, np.integer):
        return int(obj)
    elif isinstance(obj, np.floating):
        return float(obj)
    elif isinstance(obj, np.ndarray):
        return obj.tolist()
    elif isinstance(obj, np.bool_):
        return bool(obj)
    elif isinstance(obj, dict):
        return {k: numpy_to_python(v) for k, v in obj.items()}
    elif isinstance(obj, list):
        return [numpy_to_python(i) for i in obj]
    else:
        return obj

def initialize_camera():
    """
    Kamera başlatma işlemi. Birden fazla kamera indeksini dener.
    
    Returns:
        tuple: (success, message, camera_object)
    """
    global camera
    
    # Sistem bilgilerini logla
    import platform
    logger.info(f"İşletim sistemi: {platform.system()} {platform.release()}")
    logger.info(f"OpenCV sürümü: {cv2.__version__}")
    
    # Denenecek kamera indeksleri
    camera_indices = [0, 1, 2]  # Birden fazla kamera indeksini dene
    
    # Mevcut kameraları listele (macOS'ta çalışmayabilir)
    try:
        available_cameras = []
        for i in range(10):  # En fazla 10 kamera indeksi kontrol et
            temp_cap = cv2.VideoCapture(i)
            if temp_cap.isOpened():
                available_cameras.append(i)
                temp_cap.release()
        
        if available_cameras:
            logger.info(f"Kullanılabilir kameralar: {available_cameras}")
            # Kullanılabilir kameraları önceliklendir
            camera_indices = available_cameras + [i for i in camera_indices if i not in available_cameras]
    except Exception as e:
        logger.warning(f"Kamera listesi alınamadı: {e}")
    
    # Her bir kamera indeksini dene
    for idx in camera_indices:
        try:
            logger.info(f"Kamera {idx} başlatılıyor...")
            
            # Farklı backend'leri dene
            backends = [cv2.CAP_ANY]
            if platform.system() == "Darwin":  # macOS
                backends.extend([cv2.CAP_AVFOUNDATION])
            elif platform.system() == "Windows":
                backends.extend([cv2.CAP_DSHOW, cv2.CAP_MSMF])
            elif platform.system() == "Linux":
                backends.extend([cv2.CAP_V4L, cv2.CAP_V4L2])
            
            # Her bir backend'i dene
            for backend in backends:
                try:
                    cam = cv2.VideoCapture(idx, backend)
                    logger.info(f"Kamera {idx} backend {backend} ile deneniyor...")
                    
                    # Kameranın açılıp açılmadığını kontrol et
                    if cam.isOpened():
                        # Kamera ayarlarını optimize et
                        cam.set(cv2.CAP_PROP_FRAME_WIDTH, 640)
                        cam.set(cv2.CAP_PROP_FRAME_HEIGHT, 480)
                        cam.set(cv2.CAP_PROP_FPS, 30)
                        
                        # Test frame al
                        for _ in range(5):  # Birkaç frame alarak kameranın ısınmasını sağla
                            ret, frame = cam.read()
                            if ret and frame is not None and frame.size > 0:
                                logger.info(f"Kamera {idx} backend {backend} ile başarıyla başlatıldı")
                                logger.info(f"Çözünürlük: {frame.shape[1]}x{frame.shape[0]}")
                                return True, f"Kamera {idx} başarıyla başlatıldı", cam
                            time.sleep(0.1)
                        
                        # Frame okunamadı
                        logger.warning(f"Kamera {idx} açıldı fakat frame okunamadı")
                        cam.release()
                    else:
                        logger.warning(f"Kamera {idx} backend {backend} ile açılamadı")
                        if cam:
                            cam.release()
                except Exception as e:
                    logger.warning(f"Kamera {idx} backend {backend} ile başlatılırken hata: {e}")
                    continue
        except Exception as e:
            logger.error(f"Kamera {idx} başlatılırken hata: {e}")
    
    # Hiçbir kamera çalışmadıysa, özel bir hata mesajı oluştur
    error_msg = "Hiçbir kamera başlatılamadı. Lütfen şunları kontrol edin:\n"
    error_msg += "1. Kameranın bağlı olduğunu\n"
    error_msg += "2. Kamera izinlerinin verildiğini\n"
    error_msg += "3. Başka bir uygulama kamerayı kullanmıyor olduğunu\n"
    error_msg += "4. Kamera sürücülerinin güncel olduğunu"
    
    logger.error(error_msg)
    return False, error_msg, None

def capture_frames():
    """
    Ayrı bir thread'de sürekli olarak kameradan frame yakalar.
    """
    global camera, latest_frame, stop_thread
    
    logger.info("Frame yakalama thread'i başlatıldı")
    
    frame_count = 0
    last_log_time = time.time()
    error_count = 0
    max_errors = 10  # Maksimum hata sayısı
    
    while not stop_thread:
        try:
            with camera_lock:
                if camera is not None and camera.isOpened():
                    ret, frame = camera.read()
                    if ret and frame is not None and frame.size > 0:
                        latest_frame = frame.copy()
                        error_count = 0  # Hata sayacını sıfırla
                        
                        # Her 100 frame'de bir performans bilgisi logla
                        frame_count += 1
                        if frame_count % 100 == 0:
                            current_time = time.time()
                            elapsed = current_time - last_log_time
                            fps = 100 / elapsed if elapsed > 0 else 0
                            logger.debug(f"Kamera performansı: {fps:.1f} FPS")
                            last_log_time = current_time
                    else:
                        error_count += 1
                        logger.warning(f"Geçerli frame okunamadı (Hata: {error_count}/{max_errors})")
                        
                        # Çok fazla hata olursa kamerayı yeniden başlatmayı dene
                        if error_count >= max_errors:
                            logger.error("Çok fazla frame okuma hatası, kamera yeniden başlatılacak")
                            try:
                                if camera:
                                    camera.release()
                                
                                # Kamerayı yeniden başlat
                                camera = cv2.VideoCapture(0)
                                if camera.isOpened():
                                    camera.set(cv2.CAP_PROP_FRAME_WIDTH, 640)
                                    camera.set(cv2.CAP_PROP_FRAME_HEIGHT, 480)
                                    camera.set(cv2.CAP_PROP_FPS, 30)
                                    logger.info("Kamera yeniden başlatıldı")
                                    error_count = 0
                            except Exception as e:
                                logger.error(f"Kamera yeniden başlatılamadı: {e}")
        except Exception as e:
            logger.error(f"Frame yakalama hatası: {e}")
            error_count += 1
        
        # CPU kullanımını azaltmak için kısa bir bekleme
        time.sleep(0.03)  # ~30 FPS

@app.route('/api/start', methods=['POST'])
def start_camera():
    """
    Kamerayı başlatır ve frame yakalama thread'ini başlatır.
    """
    global camera, frame_thread, stop_thread, pose_detector
    
    with camera_lock:
        # Zaten çalışıyorsa, önce durdur
        if camera is not None:
            try:
                camera.release()
            except Exception as e:
                logger.error(f"Kamera kapatılırken hata: {e}")
            camera = None
        
        # Thread'i durdur
        stop_thread = True
        if frame_thread is not None and frame_thread.is_alive():
            try:
                frame_thread.join(timeout=2.0)
            except Exception as e:
                logger.error(f"Thread durdurulurken hata: {e}")
        
        # Kamerayı başlat
        success, message, cam = initialize_camera()
        if success:
            camera = cam
            stop_thread = False
            
            # Pose detector'ı başlat
            try:
                if pose_detector is None:
                    pose_detector = ImprovedPoseDetection()
                logger.info("Pose detector başlatıldı")
            except Exception as e:
                logger.error(f"Pose detector başlatılırken hata: {e}")
                return jsonify({"status": "error", "message": f"Pose detector başlatılamadı: {e}"}), 500
            
            # Frame yakalama thread'ini başlat
            try:
                frame_thread = threading.Thread(target=capture_frames)
                frame_thread.daemon = True
                frame_thread.start()
                logger.info("Frame yakalama thread'i başlatıldı")
            except Exception as e:
                logger.error(f"Frame thread başlatılırken hata: {e}")
                return jsonify({"status": "error", "message": f"Frame thread başlatılamadı: {e}"}), 500
            
            return jsonify({"status": "success", "message": message})
        else:
            return jsonify({"status": "error", "message": message}), 500

@app.route('/api/stop', methods=['POST'])
def stop_camera():
    """
    Kamerayı ve frame yakalama thread'ini durdurur.
    """
    global camera, frame_thread, stop_thread, latest_frame
    
    with camera_lock:
        stop_thread = True
        
        if frame_thread is not None and frame_thread.is_alive():
            try:
                frame_thread.join(timeout=2.0)
                frame_thread = None
                logger.info("Frame yakalama thread'i durduruldu")
            except Exception as e:
                logger.error(f"Thread durdurulurken hata: {e}")
        
        if camera is not None:
            try:
                camera.release()
                logger.info("Kamera kapatıldı")
            except Exception as e:
                logger.error(f"Kamera kapatılırken hata: {e}")
            camera = None
        
        latest_frame = None
        
        return jsonify({"status": "success", "message": "Kamera durduruldu"})

@app.route('/api/detect', methods=['POST'])
def detect_pose():
    """
    Mevcut kamera görüntüsünden poz tespiti yapar.
    """
    try:
        data = request.json
        exercise_type = data.get('exercise_type', 'generic')
        
        # Egzersiz tipini ayarla
        exercise_analyzer.set_exercise_type(exercise_type)
        
        with camera_lock:
            if latest_frame is None:
                logger.error("Kamera frame'i yok")
                return jsonify({
                    "status": "error",
                    "message": "Kamera başlatılmadı veya frame yok"
                }), 400
            
            # Mevcut frame'i kopyala
            frame = latest_frame.copy()
        
        # Poz tespiti yap
        landmarks, processed_image = pose_detector.detect_pose(frame)
        
        if landmarks is None:
            # Poz tespit edilemedi
            _, buffer = cv2.imencode('.jpg', frame)
            frame_base64 = base64.b64encode(buffer).decode('utf-8')
            
            result = {
                "status": "warning",
                "message": "Poz tespit edilemedi",
                "frame": frame_base64,
                "result": {
                    "is_correct": False,
                    "message": "Poz tespit edilemedi. Kameraya daha iyi görünmeye çalışın.",
                },
                "stats": {
                    "total_attempts": exercise_analyzer.total_attempts,
                    "correct_attempts": exercise_analyzer.correct_attempts,
                    "accuracy": exercise_analyzer.correct_attempts / exercise_analyzer.total_attempts if exercise_analyzer.total_attempts > 0 else 0
                }
            }
            
            # NumPy değerlerini Python değerlerine dönüştür
            result = numpy_to_python(result)
            return jsonify(result)
        
        # Egzersiz analizi yap
        analysis_result = exercise_analyzer.analyze_pose(landmarks)
        
        # İşlenmiş görüntüyü base64'e dönüştür
        _, buffer = cv2.imencode('.jpg', processed_image)
        frame_base64 = base64.b64encode(buffer).decode('utf-8')
        
        # Sonuçları hazırla
        result = {
            "status": "success",
            "message": "Poz tespit edildi",
            "frame": frame_base64,
            "result": {
                "is_correct": analysis_result["is_correct"],
                "message": analysis_result["message"],
                "angles": analysis_result["angles"]
            },
            "stats": {
                "total_attempts": analysis_result["total_attempts"],
                "correct_attempts": analysis_result["correct_attempts"],
                "accuracy": analysis_result["accuracy"]
            }
        }
        
        # NumPy değerlerini Python değerlerine dönüştür
        result = numpy_to_python(result)
        
        # Sonuçları döndür
        return jsonify(result)
        
    except Exception as e:
        logger.error(f"Poz tespitinde hata: {e}")
        import traceback
        logger.error(traceback.format_exc())
        return jsonify({"status": "error", "message": str(e)}), 500

@app.route('/api/save_exercise', methods=['POST'])
def save_exercise():
    """
    Egzersiz verilerini kaydeder.
    """
    try:
        data = request.json
        user_id = data.get('user_id')
        exercise_type = data.get('exercise_type')
        repetitions = data.get('repetitions')
        correct_repetitions = data.get('correct_repetitions')
        
        if not all([user_id, exercise_type, repetitions is not None, correct_repetitions is not None]):
            return jsonify({"status": "error", "message": "Eksik parametreler"}), 400
        
        success = exercise_analyzer.save_exercise_data(
            user_id, exercise_type, repetitions, correct_repetitions)
        
        if success:
            return jsonify({"status": "success", "message": "Egzersiz verisi kaydedildi"})
        else:
            return jsonify({"status": "error", "message": "Egzersiz verisi kaydedilemedi"}), 500
            
    except Exception as e:
        logger.error(f"Egzersiz verisi kaydedilirken hata: {e}")
        return jsonify({"status": "error", "message": str(e)}), 500

@app.route('/api/get_exercises', methods=['GET'])
def get_exercises():
    """
    Kullanıcının egzersiz verilerini alır.
    """
    try:
        user_id = request.args.get('user_id')
        
        if not user_id:
            return jsonify({"status": "error", "message": "Kullanıcı ID'si gerekli"}), 400
        
        exercises = exercise_analyzer.get_exercise_data(user_id)
        
        return jsonify({
            "status": "success",
            "exercises": exercises
        })
        
    except Exception as e:
        logger.error(f"Egzersiz verileri alınırken hata: {e}")
        return jsonify({"status": "error", "message": str(e)}), 500

@app.route('/api/reset', methods=['POST'])
def reset_counters():
    """
    Egzersiz sayaçlarını sıfırlar.
    """
    try:
        exercise_analyzer.reset_counters()
        return jsonify({"status": "success", "message": "Sayaçlar sıfırlandı"})
    except Exception as e:
        logger.error(f"Sayaçlar sıfırlanırken hata: {e}")
        return jsonify({"status": "error", "message": str(e)}), 500

@app.route('/api/status', methods=['GET'])
def get_status():
    """
    Sunucu durumunu kontrol eder.
    """
    global camera
    
    with camera_lock:
        camera_status = camera is not None and camera.isOpened() if camera else False
    
    # Sistem bilgilerini ekle
    import platform
    system_info = {
        "os": platform.system(),
        "version": platform.version(),
        "opencv": cv2.__version__,
        "python": platform.python_version()
    }
    
    return jsonify({
        "status": "success",
        "camera_active": camera_status,
        "server_version": "1.0.1",
        "system_info": system_info
    })

def cleanup():
    """
    Uygulama kapatılırken kaynakları temizler.
    """
    global camera, stop_thread, frame_thread, pose_detector
    
    logger.info("Kaynaklar temizleniyor...")
    
    # Thread'i durdur
    stop_thread = True
    if frame_thread is not None and frame_thread.is_alive():
        try:
            frame_thread.join(timeout=2.0)
            logger.info("Frame thread durduruldu")
        except Exception as e:
            logger.error(f"Thread durdurulurken hata: {e}")
    
    # Kamerayı serbest bırak
    with camera_lock:
        if camera is not None:
            try:
                camera.release()
                logger.info("Kamera kapatıldı")
            except Exception as e:
                logger.error(f"Kamera kapatılırken hata: {e}")
            camera = None
    
    # Pose detector'ı serbest bırak
    if pose_detector is not None:
        try:
            pose_detector.release()
            logger.info("Pose detector kapatıldı")
        except Exception as e:
            logger.error(f"Pose detector kapatılırken hata: {e}")

if __name__ == '__main__':
    try:
        # Port 5001'i kullan (macOS'ta AirPlay ile çakışma olmaması için)
        port = 5001
        logger.info(f"Pose Server başlatılıyor (port: {port})...")
        app.run(host='0.0.0.0', port=port, debug=False, threaded=True)
    except Exception as e:
        logger.error(f"Sunucu başlatılırken hata: {e}")
    finally:
        cleanup() 