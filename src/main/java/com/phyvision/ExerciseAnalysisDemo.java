package com.phyvision;

import com.phyvision.exercise.Exercise;
import com.phyvision.exercise.arm.BicepCurlExercise;
import com.phyvision.exercise.leg.SquatExercise;
import com.phyvision.exercise.shoulder.ShoulderPressExercise;
import com.phyvision.model.Pose;
import com.phyvision.util.PoseDataSimulator;

/**
 * Egzersiz tespit sistemini test etmek için demo uygulaması.
 */
public class ExerciseAnalysisDemo {

    public static void main(String[] args) {
        System.out.println("PhyVision Exercise Analysis Demo");
        System.out.println("================================");
        
        // Biceps curl egzersizini test et
        testBicepCurl();
        
        System.out.println("\n");
        
        // Squat egzersizini test et
        testSquat();
        
        System.out.println("\n");
        
        // Omuz presi egzersizini test et
        testShoulderPress();
    }
    
    /**
     * Biceps curl egzersizi tespitini test eder.
     */
    private static void testBicepCurl() {
        System.out.println("Testing Bicep Curl Exercise");
        System.out.println("--------------------------");
        
        // Create an exercise to analyze
        System.out.println("Bicep Curl egzersizi analizi başlatılıyor...");
        BicepCurlExercise exercise = new BicepCurlExercise(3); // 3 tekrar
        
        // Biceps curl için poz verilerini simüle et
        Pose[] poses = PoseDataSimulator.simulateBicepCurl(true, 3);
        
        // Her pozu işle
        for (int i = 0; i < poses.length; i++) {
            Pose pose = poses[i];
            boolean updated = exercise.processPose(pose);
            
            // Durum güncellendiyse geri bildirimi yazdır
            if (updated && exercise.getLatestFeedback() != null) {
                System.out.printf("Frame %d: %s (Reps: %d/%d)\n", 
                        i, exercise.getLatestFeedback(), 
                        exercise.getCurrentRepetitions(), exercise.getTargetRepetitions());
            }
        }
        
        // Son durumu yazdır
        System.out.printf("Exercise completed: %s\n", exercise.isCompleted());
    }
    
    /**
     * Squat egzersizi tespitini test eder.
     */
    private static void testSquat() {
        System.out.println("Testing Squat Exercise");
        System.out.println("---------------------");
        
        // Egzersiz nesnesini oluştur
        SquatExercise exercise = new SquatExercise(3); // 3 tekrar
        
        // Squat için poz verilerini simüle et
        Pose[] poses = PoseDataSimulator.simulateSquat(3);
        
        // Her pozu işle
        for (int i = 0; i < poses.length; i++) {
            Pose pose = poses[i];
            boolean updated = exercise.processPose(pose);
            
            // Durum güncellendiyse geri bildirimi yazdır
            if (updated && exercise.getLatestFeedback() != null) {
                System.out.printf("Frame %d: %s (Reps: %d/%d)\n", 
                        i, exercise.getLatestFeedback(), 
                        exercise.getCurrentRepetitions(), exercise.getTargetRepetitions());
            }
        }
        
        // Son durumu yazdır
        System.out.printf("Exercise completed: %s\n", exercise.isCompleted());
    }
    
    /**
     * Omuz presi egzersizi tespitini test eder.
     */
    private static void testShoulderPress() {
        System.out.println("Testing Shoulder Press Exercise");
        System.out.println("-----------------------------");
        
        // Egzersiz nesnesini oluştur
        ShoulderPressExercise exercise = new ShoulderPressExercise(3); // 3 tekrar
        
        // Omuz presi için poz verilerini simüle et
        Pose[] poses = PoseDataSimulator.simulateShoulderPress(3);
        
        // Her pozu işle
        for (int i = 0; i < poses.length; i++) {
            Pose pose = poses[i];
            boolean updated = exercise.processPose(pose);
            
            // Durum güncellendiyse geri bildirimi yazdır
            if (updated && exercise.getLatestFeedback() != null) {
                System.out.printf("Frame %d: %s (Reps: %d/%d)\n", 
                        i, exercise.getLatestFeedback(), 
                        exercise.getCurrentRepetitions(), exercise.getTargetRepetitions());
            }
        }
        
        // Son durumu yazdır
        System.out.printf("Exercise completed: %s\n", exercise.isCompleted());
    }
} 