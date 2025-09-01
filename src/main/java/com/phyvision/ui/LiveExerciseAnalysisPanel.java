package com.phyvision.ui;

import com.phyvision.exercise.Exercise;
import com.phyvision.model.User;
import com.phyvision.service.PythonIntegrationService;
import com.phyvision.service.PythonPoseService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.awt.GridBagLayout;
import java.awt.GridBagConstraints;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Panel for live exercise analysis using the Python pose detection server.
 */
public class LiveExerciseAnalysisPanel extends JPanel {
    private Exercise exercise;
    private final PythonPoseService poseService;
    private final PythonIntegrationService pythonIntegrationService;
    private final JLabel videoFeedLabel;
    private final JLabel statusLabel;
    private final JLabel repetitionLabel;
    private final JProgressBar accuracyProgressBar;
    private final JButton startButton;
    private final JButton stopButton;
    private final JButton saveButton;
    
    private Timer detectionTimer;
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicInteger repetitionCount = new AtomicInteger(0);
    private final AtomicInteger correctRepetitionCount = new AtomicInteger(0);
    private User currentUser;
    
    /**
     * Creates a new live exercise analysis panel.
     */
    public LiveExerciseAnalysisPanel() {
        setLayout(new BorderLayout(0, 20));
        setBackground(new Color(245, 245, 250));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Initialize pose service
        poseService = new PythonPoseService();
        
        // Initialize Python integration service with more robust path configuration
        String pythonPath = findPythonExecutable();  // Find Python executable
        
        // Find the absolute path to the script file
        String scriptPath = null;
        try {
            Path scriptFile = Paths.get(System.getProperty("user.dir"), "src", "main", "python", "pose_server.py");
            if (Files.exists(scriptFile)) {
                scriptPath = scriptFile.toAbsolutePath().toString();
                System.out.println("Script path: " + scriptPath);
            } else {
                // Try target directory for JAR execution
                scriptFile = Paths.get(System.getProperty("user.dir"), "target", "classes", "python", "pose_server.py");
                if (Files.exists(scriptFile)) {
                    scriptPath = scriptFile.toAbsolutePath().toString();
                    System.out.println("Script path (target): " + scriptPath);
                } else {
                    System.err.println("Python script not found in expected locations.");
                }
            }
        } catch (Exception e) {
            System.err.println("Error finding script path: " + e.getMessage());
            e.printStackTrace();
        }
        
        pythonIntegrationService = new PythonIntegrationService(pythonPath, scriptPath);
        
        // Create video feed panel
        JPanel videoPanel = new JPanel(new BorderLayout());
        videoPanel.setBackground(Color.BLACK);
        videoPanel.setPreferredSize(new Dimension(800, 600)); // Increased size
        
        videoFeedLabel = new JLabel("Kamera başlatılıyor...");
        videoFeedLabel.setForeground(Color.WHITE);
        videoFeedLabel.setHorizontalAlignment(SwingConstants.CENTER);
        videoFeedLabel.setVerticalAlignment(SwingConstants.CENTER);
        videoFeedLabel.setMinimumSize(new Dimension(800, 600));
        videoFeedLabel.setPreferredSize(new Dimension(800, 600));
        videoPanel.add(videoFeedLabel, BorderLayout.CENTER);
        
        // Make sure the video panel can expand to fill available space
        JPanel expandingPanel = new JPanel(new GridBagLayout());
        expandingPanel.setBackground(Color.BLACK);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        expandingPanel.add(videoPanel, gbc);
        
        add(expandingPanel, BorderLayout.CENTER);
        
        // Create control panel
        JPanel controlPanel = new JPanel(new BorderLayout(20, 0));
        controlPanel.setBackground(new Color(245, 245, 250));
        
        // Status panel (left side of control panel)
        JPanel statusPanel = new JPanel();
        statusPanel.setLayout(new BoxLayout(statusPanel, BoxLayout.Y_AXIS));
        statusPanel.setBackground(new Color(245, 245, 250));
        
        statusLabel = new JLabel("Hazır");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        repetitionLabel = new JLabel("Tekrar: 0");
        repetitionLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        repetitionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JPanel accuracyPanel = new JPanel(new BorderLayout(10, 0));
        accuracyPanel.setBackground(new Color(245, 245, 250));
        accuracyPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        accuracyPanel.setMaximumSize(new Dimension(300, 30));
        
        JLabel accuracyLabel = new JLabel("Doğruluk:");
        accuracyLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        accuracyPanel.add(accuracyLabel, BorderLayout.WEST);
        
        accuracyProgressBar = new JProgressBar(0, 100);
        accuracyProgressBar.setValue(0);
        accuracyProgressBar.setStringPainted(true);
        accuracyPanel.add(accuracyProgressBar, BorderLayout.CENTER);
        
        statusPanel.add(statusLabel);
        statusPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        statusPanel.add(repetitionLabel);
        statusPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        statusPanel.add(accuracyPanel);
        
        controlPanel.add(statusPanel, BorderLayout.WEST);
        
        // Button panel (right side of control panel)
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.X_AXIS));
        buttonPanel.setBackground(new Color(245, 245, 250));
        
        startButton = new JButton("Başlat");
        startButton.setFocusPainted(false);
        startButton.setBackground(new Color(76, 175, 80));
        startButton.setForeground(Color.WHITE);
        startButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startExerciseDetection();
            }
        });
        
        stopButton = new JButton("Durdur");
        stopButton.setFocusPainted(false);
        stopButton.setBackground(new Color(244, 67, 54));
        stopButton.setForeground(Color.WHITE);
        stopButton.setEnabled(false);
        stopButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                stopExerciseDetection();
            }
        });
        
        saveButton = new JButton("Kaydet");
        saveButton.setFocusPainted(false);
        saveButton.setBackground(new Color(33, 150, 243));
        saveButton.setForeground(Color.WHITE);
        saveButton.setEnabled(false);
        saveButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveExerciseResults();
            }
        });
        
        buttonPanel.add(startButton);
        buttonPanel.add(Box.createRigidArea(new Dimension(10, 0)));
        buttonPanel.add(stopButton);
        buttonPanel.add(Box.createRigidArea(new Dimension(10, 0)));
        buttonPanel.add(saveButton);
        
        controlPanel.add(buttonPanel, BorderLayout.EAST);
        
        add(controlPanel, BorderLayout.SOUTH);
    }
    
    /**
     * Sets the exercise to analyze.
     *
     * @param exercise The exercise.
     */
    public void setExercise(Exercise exercise) {
        this.exercise = exercise;
    }
    
    /**
     * Sets the current user.
     *
     * @param user The user.
     */
    public void setCurrentUser(User user) {
        this.currentUser = user;
    }
    
    /**
     * Starts the exercise detection.
     */
    private void startExerciseDetection() {
        if (exercise == null) {
            JOptionPane.showMessageDialog(this, "Lütfen önce bir egzersiz seçin.", "Hata", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Reset counters
        repetitionCount.set(0);
        correctRepetitionCount.set(0);
        updateUI();
        
        // Update status
        statusLabel.setText("Python sunucusu başlatılıyor...");
        
        // Start Python server first
        if (!pythonIntegrationService.startPythonServer()) {
            String errorDetails = "Python sunucusu başlatılamadı. Lütfen şunları kontrol edin:\n" +
                "1. Python yüklü mü?\n" +
                "2. Gerekli Python kütüphaneleri yüklü mü? (Flask, OpenCV, vb.)\n" +
                "3. Python script dosyası doğru konumda mı?";
            
            JOptionPane.showMessageDialog(this, errorDetails, "Hata", JOptionPane.ERROR_MESSAGE);
            statusLabel.setText("Hazır");
            return;
        }
        
        // Update status
        statusLabel.setText("Kamera başlatılıyor...");
        
        // Start camera
        if (poseService.startCamera()) {
            isRunning.set(true);
            
            // Update UI
            startButton.setEnabled(false);
            stopButton.setEnabled(true);
            saveButton.setEnabled(false);
            statusLabel.setText("Egzersiz analizi yapılıyor...");
            
            // Start detection timer
            detectionTimer = new Timer(100, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    detectPose();
                }
            });
            detectionTimer.start();
        } else {
            // Clean up if camera start fails
            pythonIntegrationService.stopPythonServer();
            JOptionPane.showMessageDialog(this, "Kamera başlatılamadı.", "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /**
     * Stops the exercise detection.
     */
    private void stopExerciseDetection() {
        isRunning.set(false);
        
        // Stop detection timer
        if (detectionTimer != null) {
            detectionTimer.stop();
        }
        
        // Stop camera
        poseService.stopCamera();
        
        // Stop Python server
        pythonIntegrationService.stopPythonServer();
        
        // Update UI
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
        saveButton.setEnabled(true);
        statusLabel.setText("Tamamlandı");
        
        // Show placeholder image
        videoFeedLabel.setIcon(null);
        videoFeedLabel.setText("Kamera durduruldu");
    }
    
    /**
     * Detects pose in the current camera frame.
     */
    private void detectPose() {
        if (!isRunning.get()) {
            return;
        }
        
        // Get exercise type
        String exerciseType = getExerciseType();
        
        // Detect pose
        poseService.detectPoseAsync(exerciseType)
            .thenAccept(result -> {
                if (result.isSuccess()) {
                    // Update video feed
                    BufferedImage image = result.getImage();
                    
                    // Scale the image to fill the available space while maintaining aspect ratio
                    int labelWidth = videoFeedLabel.getWidth();
                    int labelHeight = videoFeedLabel.getHeight();
                    
                    if (labelWidth > 0 && labelHeight > 0) {
                        double scaleX = (double) labelWidth / image.getWidth();
                        double scaleY = (double) labelHeight / image.getHeight();
                        double scale = Math.max(scaleX, scaleY); // Use the larger scale to fill the space
                        
                        int scaledWidth = (int) (image.getWidth() * scale);
                        int scaledHeight = (int) (image.getHeight() * scale);
                        
                        // Create a scaled version of the image that fills the label
                        Image scaledImage = image.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
                        ImageIcon icon = new ImageIcon(scaledImage);
                        videoFeedLabel.setIcon(icon);
                        videoFeedLabel.setText("");
                    } else {
                        // Fallback if dimensions are not available yet
                        ImageIcon icon = new ImageIcon(image);
                        videoFeedLabel.setIcon(icon);
                        videoFeedLabel.setText("");
                    }
                    
                    // Check if exercise is correct
                    if (result.isCorrect()) {
                        // Count repetition if needed
                        // This is a simplified approach - in a real implementation,
                        // you would need a more sophisticated repetition counting mechanism
                        if (Math.random() < 0.05) { // 5% chance to count a repetition
                            repetitionCount.incrementAndGet();
                            correctRepetitionCount.incrementAndGet();
                            updateCustomUI();
                        }
                    } else {
                        // Count incorrect repetition if needed
                        if (Math.random() < 0.02) { // 2% chance to count an incorrect repetition
                            repetitionCount.incrementAndGet();
                            updateCustomUI();
                        }
                    }
                    
                    // Update status
                    statusLabel.setText(result.getMessage());
                } else {
                    // Error detecting pose
                    videoFeedLabel.setIcon(null);
                    videoFeedLabel.setText("Hata: " + result.getMessage());
                }
            })
            .exceptionally(ex -> {
                // Handle exception
                videoFeedLabel.setIcon(null);
                videoFeedLabel.setText("Hata: " + ex.getMessage());
                return null;
            });
    }
    
    /**
     * Saves the exercise results.
     */
    private void saveExerciseResults() {
        if (currentUser == null) {
            JOptionPane.showMessageDialog(this, "Kullanıcı bilgisi bulunamadı.", "Hata", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Get exercise type
        String exerciseType = getExerciseType();
        
        // Save exercise data
        boolean success = poseService.saveExerciseData(
            currentUser,
            exerciseType,
            repetitionCount.get(),
            correctRepetitionCount.get()
        );
        
        if (success) {
            JOptionPane.showMessageDialog(this, "Egzersiz sonuçları başarıyla kaydedildi.", "Başarılı", JOptionPane.INFORMATION_MESSAGE);
            
            // Reset counters
            repetitionCount.set(0);
            correctRepetitionCount.set(0);
            updateCustomUI();
        } else {
            JOptionPane.showMessageDialog(this, "Egzersiz sonuçları kaydedilemedi.", "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /**
     * Updates the UI with the current repetition count and accuracy.
     */
    @Override
    public void updateUI() {
        // Call the parent's updateUI method
        super.updateUI();
    }
    
    /**
     * Updates our custom UI elements with the current repetition count and accuracy.
     */
    private void updateCustomUI() {
        // Update repetition label
        repetitionLabel.setText(String.format("Tekrar: %d", repetitionCount.get()));
        
        // Update accuracy progress bar
        int accuracy = repetitionCount.get() > 0
            ? (int) ((double) correctRepetitionCount.get() / repetitionCount.get() * 100)
            : 0;
        accuracyProgressBar.setValue(accuracy);
    }
    
    /**
     * Gets the exercise type for the Python server.
     *
     * @return The exercise type.
     */
    private String getExerciseType() {
        if (exercise == null) {
            return "generic";
        }
        
        String exerciseName = exercise.getName().toLowerCase();
        
        if (exerciseName.contains("squat")) {
            return "squat";
        } else if (exerciseName.contains("neck")) {
            return "neck_flexion_extension";
        } else if (exerciseName.contains("shoulder")) {
            return "shoulder_region";
        } else if (exerciseName.contains("arm")) {
            return "arm_raise_lateral_front";
        } else if (exerciseName.contains("thoracic")) {
            return "thoracic_extension";
        } else if (exerciseName.contains("lumbar")) {
            return "lumbar_side_bending_flexion";
        } else if (exerciseName.contains("hip")) {
            return "hip_abduction";
        } else if (exerciseName.contains("knee")) {
            return "knee_flexion_extension";
        } else if (exerciseName.contains("leg")) {
            return "leg_raise_straight_leg_raise";
        } else if (exerciseName.contains("abdominal")) {
            return "abdominal_crunches";
        } else {
            return "generic";
        }
    }
    
    /**
     * Cleans up resources when the panel is closed.
     * This method should be called when the panel is removed from view.
     */
    public void cleanup() {
        // Stop the detection if running
        if (isRunning.get()) {
            stopExerciseDetection();
        } else {
            // Make sure Python server is stopped
            pythonIntegrationService.stopPythonServer();
        }
        
        // Cancel timer if active
        if (detectionTimer != null && detectionTimer.isRunning()) {
            detectionTimer.stop();
        }
    }
    
    /**
     * Find the Python executable path.
     * This method tries to find the Python executable on the system.
     * 
     * @return The path to the Python executable
     */
    private String findPythonExecutable() {
        String[] possibleCommands = {"python", "python3", "/usr/bin/python", "/usr/bin/python3", 
                                     "/usr/local/bin/python", "/usr/local/bin/python3"};
        
        // First check if PYTHON_HOME environment variable is set
        String pythonHome = System.getenv("PYTHON_HOME");
        if (pythonHome != null && !pythonHome.isEmpty()) {
            Path pythonPath = Paths.get(pythonHome, "python");
            if (Files.exists(pythonPath)) {
                System.out.println("Found Python in PYTHON_HOME: " + pythonPath);
                return pythonPath.toString();
            }
        }
        
        // Check if virtual environment is active
        String virtualEnv = System.getenv("VIRTUAL_ENV");
        if (virtualEnv != null && !virtualEnv.isEmpty()) {
            Path pythonPath = Paths.get(virtualEnv, "bin", "python");
            if (Files.exists(pythonPath)) {
                System.out.println("Found Python in virtual environment: " + pythonPath);
                return pythonPath.toString();
            }
        }
        
        // Try different Python commands
        for (String command : possibleCommands) {
            try {
                Process process = new ProcessBuilder(command, "--version").start();
                int exitCode = process.waitFor();
                if (exitCode == 0) {
                    System.out.println("Found working Python command: " + command);
                    return command;
                }
            } catch (Exception e) {
                // Command not found or failed
            }
        }
        
        // Default to "python" if nothing else works
        System.out.println("No Python found, defaulting to 'python' command");
        return "python";
    }
} 