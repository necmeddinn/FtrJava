package com.phyvision.model;

import org.apache.commons.math3.geometry.euclidean.threed.Vector3D;
import org.apache.commons.math3.util.FastMath;

import java.util.HashMap;
import java.util.Map;

/**
 * Eklemlerle insan vücut pozunu temsil eder.
 */
public class Pose {
    // Eklem indeksleri (MediaPipe/BlazePose landmark indekslerine dayalı)
    public static final int NOSE = 0;
    public static final int LEFT_EYE_INNER = 1;
    public static final int LEFT_EYE = 2;
    public static final int LEFT_EYE_OUTER = 3;
    public static final int RIGHT_EYE_INNER = 4;
    public static final int RIGHT_EYE = 5;
    public static final int RIGHT_EYE_OUTER = 6;
    public static final int LEFT_EAR = 7;
    public static final int RIGHT_EAR = 8;
    public static final int MOUTH_LEFT = 9;
    public static final int MOUTH_RIGHT = 10;
    public static final int LEFT_SHOULDER = 11;
    public static final int RIGHT_SHOULDER = 12;
    public static final int LEFT_ELBOW = 13;
    public static final int RIGHT_ELBOW = 14;
    public static final int LEFT_WRIST = 15;
    public static final int RIGHT_WRIST = 16;
    public static final int LEFT_PINKY = 17;
    public static final int RIGHT_PINKY = 18;
    public static final int LEFT_INDEX = 19;
    public static final int RIGHT_INDEX = 20;
    public static final int LEFT_THUMB = 21;
    public static final int RIGHT_THUMB = 22;
    public static final int LEFT_HIP = 23;
    public static final int RIGHT_HIP = 24;
    public static final int LEFT_KNEE = 25;
    public static final int RIGHT_KNEE = 26;
    public static final int LEFT_ANKLE = 27;
    public static final int RIGHT_ANKLE = 28;
    public static final int LEFT_HEEL = 29;
    public static final int RIGHT_HEEL = 30;
    public static final int LEFT_FOOT_INDEX = 31;
    public static final int RIGHT_FOOT_INDEX = 32;
    
    public static final int JOINT_COUNT = 33;
    
    private final Map<Integer, Joint> joints;
    
    /**
     * Yeni bir boş poz oluşturur.
     */
    public Pose() {
        this.joints = new HashMap<>();
    }
    
    /**
     * Belirtilen eklemlerle yeni bir poz oluşturur.
     *
     * @param joints Eklemler
     */
    public Pose(Map<Integer, Joint> joints) {
        this.joints = new HashMap<>(joints);
    }
    
    /**
     * Poza bir eklem ekler.
     *
     * @param jointId Eklem ID'si
     * @param joint Eklem
     */
    public void addJoint(int jointId, Joint joint) {
        joints.put(jointId, joint);
    }
    
    /**
     * Pozdan bir eklem alır.
     *
     * @param jointId Eklem ID'si
     * @return Eklem, bulunamazsa null
     */
    public Joint getJoint(int jointId) {
        return joints.get(jointId);
    }
    
    /**
     * Pozdaki tüm eklemleri alır.
     *
     * @return Eklemler
     */
    public Map<Integer, Joint> getJoints() {
        return new HashMap<>(joints);
    }
    
    /**
     * Belirtilen tüm eklemlerin görünür olup olmadığını kontrol eder.
     *
     * @param jointIds Kontrol edilecek eklem ID'leri
     * @param minVisibility Minimum görünürlük eşiği
     * @return Tüm eklemler görünürse true, aksi takdirde false
     */
    public boolean areJointsVisible(int[] jointIds, float minVisibility) {
        for (int id : jointIds) {
            Joint joint = getJoint(id);
            if (joint == null || joint.getVisibility() < minVisibility) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * Bir eklemin var olup olmadığını ve görünür olup olmadığını kontrol eder.
     *
     * @param jointId Eklem ID'si
     * @param minVisibility Minimum görünürlük eşiği
     * @return Eklem varsa ve görünürse true, aksi takdirde false
     */
    public boolean isJointVisible(int jointId, float minVisibility) {
        Joint joint = joints.get(jointId);
        return joint != null && joint.getVisibility() >= minVisibility;
    }
    
    /**
     * Üç eklem arasındaki açıyı hesaplar.
     *
     * @param joint1Id İlk eklem ID'si
     * @param joint2Id Orta eklem ID'si (köşe)
     * @param joint3Id Üçüncü eklem ID'si
     * @return Açı (derece cinsinden), herhangi bir eklem bulunamazsa Double.NaN
     */
    public double calculateAngle(int joint1Id, int joint2Id, int joint3Id) {
        Joint joint1 = getJoint(joint1Id);
        Joint joint2 = getJoint(joint2Id);
        Joint joint3 = getJoint(joint3Id);
        
        if (joint1 == null || joint2 == null || joint3 == null) {
            return Double.NaN;
        }
        
        Position2D p1 = joint1.getPosition();
        Position2D p2 = joint2.getPosition();
        Position2D p3 = joint3.getPosition();
        
        // Vektörleri hesapla
        double vectorABx = p1.getX() - p2.getX();
        double vectorABy = p1.getY() - p2.getY();
        double vectorCBx = p3.getX() - p2.getX();
        double vectorCBy = p3.getY() - p2.getY();
        
        // Skaler çarpımı hesapla
        double dotProduct = vectorABx * vectorCBx + vectorABy * vectorCBy;
        
        // Büyüklükleri hesapla
        double magnitudeAB = Math.sqrt(vectorABx * vectorABx + vectorABy * vectorABy);
        double magnitudeCB = Math.sqrt(vectorCBx * vectorCBx + vectorCBy * vectorCBy);
        
        if (magnitudeAB == 0 || magnitudeCB == 0) {
            return Double.NaN;
        }
        
        // Skaler çarpım formülünü kullanarak açıyı hesapla
        double cosAngle = dotProduct / (magnitudeAB * magnitudeCB);
        
        // Sayısal hataları önlemek için cosAngle'ı [-1, 1] aralığına sınırla
        cosAngle = Math.max(-1.0, Math.min(1.0, cosAngle));
        
        // Dereceye dönüştür
        return Math.toDegrees(Math.acos(cosAngle));
    }
    
    @Override
    public String toString() {
        return "Pose{joints=" + joints.size() + '}';
    }
} 