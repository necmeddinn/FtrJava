package com.phyvision.exercise.leg;

import com.phyvision.exercise.Exercise;
import com.phyvision.model.Joint;
import com.phyvision.model.Pose;

import java.util.ArrayList;
import java.util.List;

/**
 * Gelişmiş Squat egzersizi.
 * 
 * Bu sınıf diz, kalça ve gövde açılarını kullanarak doğru / yanlış squat tekrarlarını sayar
 * ve başlangıç pozisyonu için kullanıcının 30 ardışık kare boyunca dik durmasını bekler.
 */
public class ImprovedSquatExercise extends Exercise {
    private static final String NAME = "Squat";
    private static final String DESCRIPTION = "Ayaklar omuz genişliğinde, sırt dik. Dizleri bükerek otur ve kalk.";
    private static final String BODY_PART = "Bacaklar";

    /* ———————————— Açı eşik değerleri ———————————— */
    private static final double KNEE_MIN = 70.0;   // geçerli squat için minimum diz açısı
    private static final double KNEE_MAX = 100.0;  // geçerli squat için maksimum diz açısı

    private static final double HIP_MIN = 40.0;    // kalça açısı (hip-hinge)
    private static final double HIP_MAX = 70.0;

    private static final double TORSO_MAX = 45.0;  // gövde öne eğilme sınırı

    /* Başlangıç pozisyonu için eşikler */
    private static final double READY_KNEE_MIN = 160.0;
    private static final double READY_HIP_MIN = 70.0;
    private static final double READY_TORSO_MAX = 20.0;
    private static final int READY_FRAME_COUNT_THRESHOLD = 30; // ardışık kare sayısı

    /* Gürültü filtresi (moving average) */
    private static final int FILTER_WINDOW = 5;

    // Bend start threshold to detect first movement from standing
    private static final double BEND_START_THRESHOLD = 140.0;

    // Durum yönetimi
    private enum SquatPhase {UP, DOWN}

    private boolean isReady;              // Hazırlık aşaması tamamlandı mı?
    private int readyFrameCounter;        // Hazırlık sayacı (30 frame)

    private SquatPhase squatPhase;        // Mevcut squat fazı
    private double minKneeAngleInDown;    // DOWN fazında ulaşılan minimum diz açısı

    private int correctRepetitions;
    private int incorrectRepetitions;

    // Moving average geçmiş listeleri
    private final List<Double> kneeAngleHistory = new ArrayList<>();
    private final List<Double> hipAngleHistory = new ArrayList<>();
    private final List<Double> torsoAngleHistory = new ArrayList<>();

    private String movementState = "hazır"; // UI'da gösterim için basit durum

    public ImprovedSquatExercise(int targetRepetitions) {
        super(NAME, DESCRIPTION, BODY_PART, targetRepetitions);
        resetInternal();
    }

    public ImprovedSquatExercise() {
        this(10);
    }

    private void resetInternal() {
        isReady = false;
        readyFrameCounter = 0;
        squatPhase = SquatPhase.UP;
        minKneeAngleInDown = Double.MAX_VALUE;
        correctRepetitions = 0;
        incorrectRepetitions = 0;
        kneeAngleHistory.clear();
        hipAngleHistory.clear();
        torsoAngleHistory.clear();
        movementState = "hazır";
        latestFeedback = "Başlangıç pozisyonu için dik durun";
        state = ExerciseState.NOT_STARTED;
    }

    @Override
    public boolean processPose(Pose pose) {
        if (!areRequiredJointsVisible(pose)) {
            addFeedback("Gerekli eklemler görünmüyor. Lütfen kameraya tam olarak sığdığınızdan emin olun.");
            return false;
        }

        // Diz açısını hesapla (ortalama iki diz)
        double kneeAngle = calculateAverageKneeAngle(pose);
        if (Double.isNaN(kneeAngle)) return false;

        kneeAngle = applyMovingAverage(kneeAngleHistory, kneeAngle);

        /* 1) HAZIRLIK AŞAMASI */
        if (!isReady) {
            if (kneeAngle > READY_KNEE_MIN) {
                readyFrameCounter++;
                if (readyFrameCounter >= READY_FRAME_COUNT_THRESHOLD) {
                    isReady = true;
                    state = ExerciseState.IN_PROGRESS;
                    addFeedback("Hazır. Squat'a başlayabilirsiniz.");
                    movementState = "up";
                }
            } else {
                readyFrameCounter = 0; // pozisyondan çıktı
            }
            return true; // hazır olana kadar sayım yapılmaz
        }

        /* 2) ANA DÖNGÜ */
        boolean updated = false;

        switch (squatPhase) {
            case UP:
                // Squat inişi tespit et
                if (kneeAngle < 100.0) {
                    squatPhase = SquatPhase.DOWN;
                    minKneeAngleInDown = kneeAngle;
                    movementState = "down";
                    updated = true;
                }
                break;

            case DOWN:
                // Minimum diz açısını güncelle
                if (kneeAngle < minKneeAngleInDown) {
                    minKneeAngleInDown = kneeAngle;
                }

                // Squat kalkışı
                if (kneeAngle > 160.0) {
                    // Alt vücut eklemleri görünür değilse sayaç artmasın
                    if (!areRequiredJointsVisible(pose)) {
                        addFeedback("Eklemler görünmüyor, tekrar sayılmadı.");
                        squatPhase = SquatPhase.UP;
                        movementState = "up";
                        updated = true;
                        break;
                    }
                    // Form doğruluğu sadece minimum diz açısına göre
                    if (minKneeAngleInDown >= KNEE_MIN && minKneeAngleInDown <= KNEE_MAX) {
                        correctRepetitions++;
                        addFeedback("Doğru tekrar!");
                    } else {
                        incorrectRepetitions++;
                        addFeedback("Yanlış tekrar!");
                    }

                    currentRepetitions = correctRepetitions + incorrectRepetitions;

                    if (currentRepetitions >= targetRepetitions) {
                        state = ExerciseState.COMPLETED;
                        addFeedback("Egzersiz tamamlandı!");
                    }

                    // Fazı resetle
                    squatPhase = SquatPhase.UP;
                    movementState = "up";
                    updated = true;
                }
                break;
        }

        return updated;
    }

    @Override
    protected boolean areRequiredJointsVisible(Pose pose) {
        int[] required = {
                Pose.LEFT_HIP, Pose.RIGHT_HIP,
                Pose.LEFT_KNEE, Pose.RIGHT_KNEE,
                Pose.LEFT_ANKLE, Pose.RIGHT_ANKLE,
                Pose.LEFT_SHOULDER, Pose.RIGHT_SHOULDER
        };
        return pose.areJointsVisible(required, minVisibilityThreshold);
    }

    /* ———————————— Açı Hesaplama Yardımcıları ———————————— */

    private double calculateAverageKneeAngle(Pose pose) {
        double left = calculateAngle(pose, Pose.LEFT_HIP, Pose.LEFT_KNEE, Pose.LEFT_ANKLE);
        double right = calculateAngle(pose, Pose.RIGHT_HIP, Pose.RIGHT_KNEE, Pose.RIGHT_ANKLE);
        return averageIgnoringNaN(left, right);
    }

    private double calculateAverageHipAngle(Pose pose) {
        double left = calculateAngle(pose, Pose.LEFT_SHOULDER, Pose.LEFT_HIP, Pose.LEFT_KNEE);
        double right = calculateAngle(pose, Pose.RIGHT_SHOULDER, Pose.RIGHT_HIP, Pose.RIGHT_KNEE);
        return averageIgnoringNaN(left, right);
    }

    private double calculateTorsoAngle(Pose pose) {
        // Omuz ve kalça merkezini kullanarak gövde açısı (dikey ile açı)
        Joint leftShoulder = pose.getJoint(Pose.LEFT_SHOULDER);
        Joint rightShoulder = pose.getJoint(Pose.RIGHT_SHOULDER);
        Joint leftHip = pose.getJoint(Pose.LEFT_HIP);
        Joint rightHip = pose.getJoint(Pose.RIGHT_HIP);

        if (leftShoulder == null || rightShoulder == null || leftHip == null || rightHip == null) {
            return Double.NaN;
        }

        double shoulderX = (leftShoulder.getPosition().getX() + rightShoulder.getPosition().getX()) / 2.0;
        double shoulderY = (leftShoulder.getPosition().getY() + rightShoulder.getPosition().getY()) / 2.0;
        double hipX = (leftHip.getPosition().getX() + rightHip.getPosition().getX()) / 2.0;
        double hipY = (leftHip.getPosition().getY() + rightHip.getPosition().getY()) / 2.0;

        double vecX = shoulderX - hipX;
        double vecY = shoulderY - hipY;
        double magnitude = Math.sqrt(vecX * vecX + vecY * vecY);
        if (magnitude == 0) {
            return Double.NaN;
        }
        // Dikey eksen vektörü (0, -1) kullan (yukarı yönlü)
        double cosTheta = (-vecY) / magnitude;
        cosTheta = Math.max(-1.0, Math.min(1.0, cosTheta));
        return Math.toDegrees(Math.acos(cosTheta));
    }

    private double calculateAngle(Pose pose, int a, int b, int c) {
        return pose.calculateAngle(a, b, c);
    }

    private double averageIgnoringNaN(double a, double b) {
        if (Double.isNaN(a)) return b;
        if (Double.isNaN(b)) return a;
        return (a + b) / 2.0;
    }

    private double applyMovingAverage(List<Double> history, double value) {
        history.add(value);
        if (history.size() > FILTER_WINDOW) {
            history.remove(0);
        }
        double sum = 0;
        for (double v : history) sum += v;
        return sum / history.size();
    }

    /* ———————————— Ek Getter Metotları ———————————— */
    public int getCorrectRepetitions() {
        return correctRepetitions;
    }

    public int getIncorrectRepetitions() {
        return incorrectRepetitions;
    }

    public String getMovementState() {
        return movementState;
    }

    public double getAccuracy() {
        int total = correctRepetitions + incorrectRepetitions;
        return total > 0 ? (double) correctRepetitions / total : 0.0;
    }

    public String getAccuracyPercentage() {
        return String.format("%.1f%%", getAccuracy() * 100);
    }

    @Override
    public void reset() {
        super.reset();
        resetInternal();
    }
} 