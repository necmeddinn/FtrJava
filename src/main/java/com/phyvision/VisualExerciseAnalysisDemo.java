package com.phyvision;

import com.phyvision.exercise.Exercise;
import com.phyvision.exercise.arm.BicepCurlExercise;
import com.phyvision.exercise.shoulder.ShoulderPressExercise;
import com.phyvision.model.Pose;
import com.phyvision.ui.ExerciseAnalysisPanel;
import com.phyvision.util.PoseDataSimulator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Egzersiz analiz sistemi için görsel demo uygulaması.
 */
public class VisualExerciseAnalysisDemo extends JFrame {
    private ExerciseAnalysisPanel analysisPanel;
    private JComboBox<String> exerciseSelector;
    private JButton startButton;
    private JButton resetButton;
    private Timer animationTimer;
    
    private Exercise currentExercise;
    private Pose[] poseSequence;
    private int currentFrameIndex;
    private static final int ANIMATION_DELAY = 200; // milisaniye
    
    /**
     * Yeni bir görsel egzersiz analiz demosu oluşturur.
     */
    public VisualExerciseAnalysisDemo() {
        // Frame özelliklerini ayarla
        setTitle("PhyVision Exercise Analysis Demo");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);
        
        // Ana paneli oluştur
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Kontrol panelini oluştur
        JPanel controlPanel = createControlPanel();
        mainPanel.add(controlPanel, BorderLayout.NORTH);
        
        // Analiz panelini oluştur
        analysisPanel = new ExerciseAnalysisPanel();
        mainPanel.add(analysisPanel, BorderLayout.CENTER);
        
        // Ana paneli frame'e ekle
        setContentPane(mainPanel);
        
        // Animasyon zamanlayıcısını başlat
        animationTimer = new Timer(ANIMATION_DELAY, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (currentFrameIndex < poseSequence.length) {
                    // Sonraki pozu işle
                    Pose pose = poseSequence[currentFrameIndex++];
                    currentExercise.processPose(pose);
                    analysisPanel.update(pose, currentExercise);
                } else {
                    // Dizi tamamlandığında animasyonu durdur
                    animationTimer.stop();
                    startButton.setEnabled(true);
                }
            }
        });
    }
    
    /**
     * Egzersiz seçimi ve butonlarla kontrol paneli oluşturur.
     * 
     * @return Kontrol paneli
     */
    private JPanel createControlPanel() {
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        // Egzersiz seçici
        JLabel selectorLabel = new JLabel("Select Exercise:");
        controlPanel.add(selectorLabel);
        
        String[] exercises = {"Bicep Curl (Right Arm)", "Bicep Curl (Left Arm)", "Squat", "Shoulder Press"};
        exerciseSelector = new JComboBox<>(exercises);
        controlPanel.add(exerciseSelector);
        
        // Başlat butonu
        startButton = new JButton("Start");
        startButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startExerciseAnimation();
            }
        });
        controlPanel.add(startButton);
        
        // Sıfırla butonu
        resetButton = new JButton("Reset");
        resetButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetExercise();
            }
        });
        controlPanel.add(resetButton);
        
        return controlPanel;
    }
    
    /**
     * Egzersiz animasyonunu başlatır.
     */
    private void startExerciseAnimation() {
        // Çalışan animasyonu durdur
        if (animationTimer.isRunning()) {
            animationTimer.stop();
        }
        
        // Seçilen egzersizi ve poz dizisini oluştur
        int selectedIndex = exerciseSelector.getSelectedIndex();
        int repetitions = 3; // Varsayılan tekrar sayısı
        
        switch (selectedIndex) {
            case 0: // Bicep Curl (Sağ Kol)
                currentExercise = new BicepCurlExercise(repetitions);
                poseSequence = PoseDataSimulator.simulateBicepCurl(true, repetitions);
                break;
                
            case 1: // Bicep Curl (Sol Kol)
                currentExercise = new BicepCurlExercise(repetitions);
                System.out.println("Not: Artık bicep curl egzersizi her iki kolu birlikte takip ediyor.");
                poseSequence = PoseDataSimulator.simulateBicepCurl(false, repetitions);
                break;
                
            case 2: // Squat
                currentExercise = new com.phyvision.exercise.leg.ImprovedSquatExercise(repetitions);
                poseSequence = PoseDataSimulator.simulateSquat(repetitions);
                break;
                
            case 3: // Shoulder Press
                currentExercise = new ShoulderPressExercise(repetitions);
                poseSequence = PoseDataSimulator.simulateShoulderPress(repetitions);
                break;
                
            default:
                return;
        }
        
        // Kare indeksini sıfırla ve animasyonu başlat
        currentFrameIndex = 0;
        startButton.setEnabled(false);
        animationTimer.start();
    }
    
    /**
     * Mevcut egzersizi sıfırlar.
     */
    private void resetExercise() {
        // Çalışan animasyonu durdur
        if (animationTimer.isRunning()) {
            animationTimer.stop();
        }
        
        // Egzersizi ve UI'ı sıfırla
        if (currentExercise != null) {
            currentExercise.reset();
            if (poseSequence != null && poseSequence.length > 0) {
                analysisPanel.update(poseSequence[0], currentExercise);
            }
        }
        
        // Kare indeksini sıfırla ve başlat butonunu etkinleştir
        currentFrameIndex = 0;
        startButton.setEnabled(true);
    }
    
    /**
     * Uygulamayı başlatan ana metot.
     * 
     * @param args Komut satırı argümanları
     */
    public static void main(String[] args) {
        // Görünümü sistem görünümüne ayarla
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Uygulamayı Event Dispatch Thread üzerinde başlat
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                VisualExerciseAnalysisDemo demo = new VisualExerciseAnalysisDemo();
                demo.setVisible(true);
            }
        });
    }
} 