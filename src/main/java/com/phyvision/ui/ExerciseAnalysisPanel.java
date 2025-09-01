package com.phyvision.ui;

import com.phyvision.exercise.Exercise;
import com.phyvision.exercise.shoulder.ShoulderPressExercise;
import com.phyvision.model.Joint;
import com.phyvision.model.Pose;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.Map;

/**
 * Panel for visualizing exercise analysis with pose data.
 */
public class ExerciseAnalysisPanel extends JPanel {
    private Pose currentPose;
    private Exercise currentExercise;
    private JLabel statusLabel;
    private JLabel feedbackLabel;
    private JLabel repCountLabel;
    private JLabel accuracyLabel;
    private JLabel movementStateLabel;
    private JLabel formQualityLabel;
    private JProgressBar progressBar;
    private JPanel qualityBarPanel;
    private JPanel repCountersPanel;
    
    private static final int POINT_SIZE = 10;
    private static final Color POINT_COLOR = new Color(138, 116, 185);
    private static final Color LINE_COLOR = new Color(180, 180, 180);
    private static final Color BACKGROUND_COLOR = Color.WHITE;
    private static final Color CORRECT_COLOR = new Color(0, 150, 0); // Yeşil
    private static final Color INCORRECT_COLOR = new Color(150, 0, 0); // Kırmızı
    
    /**
     * Creates a new exercise analysis panel.
     */
    public ExerciseAnalysisPanel() {
        setLayout(new BorderLayout());
        setBackground(BACKGROUND_COLOR);
        
        // Create visualization panel
        JPanel visualPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawPose(g);
            }
        };
        visualPanel.setBackground(BACKGROUND_COLOR);
        visualPanel.setPreferredSize(new Dimension(600, 400));
        
        // Create info panel
        JPanel infoPanel = createInfoPanel();
        
        // Add panels to main panel
        add(visualPanel, BorderLayout.CENTER);
        add(infoPanel, BorderLayout.SOUTH);
    }
    
    /**
     * Creates the information panel with exercise status.
     * 
     * @return The info panel
     */
    private JPanel createInfoPanel() {
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new GridLayout(8, 1, 5, 5));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        infoPanel.setBackground(BACKGROUND_COLOR);
        
        // Status label
        statusLabel = new JLabel("Durum: Başlamadı");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        infoPanel.add(statusLabel);
        
        // Movement state label
        movementStateLabel = new JLabel("Hareket: -");
        movementStateLabel.setFont(new Font("Arial", Font.BOLD, 14));
        movementStateLabel.setForeground(new Color(0, 0, 128)); // Koyu mavi
        infoPanel.add(movementStateLabel);
        
        // Feedback label
        feedbackLabel = new JLabel("Geribildirim: -");
        feedbackLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        infoPanel.add(feedbackLabel);
        
        // Rep count label
        repCountLabel = new JLabel("Tekrar: 0/0");
        repCountLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        infoPanel.add(repCountLabel);
        
        // Accuracy label
        accuracyLabel = new JLabel("Doğruluk: 0.0%");
        accuracyLabel.setFont(new Font("Arial", Font.BOLD, 14));
        accuracyLabel.setForeground(new Color(0, 128, 0)); // Koyu yeşil
        infoPanel.add(accuracyLabel);
        
        // Form quality label
        formQualityLabel = new JLabel("Form Kalitesi: 0.0%");
        formQualityLabel.setFont(new Font("Arial", Font.BOLD, 14));
        formQualityLabel.setForeground(new Color(0, 0, 128)); // Koyu mavi
        infoPanel.add(formQualityLabel);
        
        // Custom panel for rep counters with color bars
        repCountersPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawRepCounters(g);
            }
        };
        repCountersPanel.setPreferredSize(new Dimension(0, 25));
        repCountersPanel.setBackground(BACKGROUND_COLOR);
        infoPanel.add(repCountersPanel);
        
        // Progress bar
        progressBar = new JProgressBar(0, 100);
        progressBar.setValue(0);
        progressBar.setStringPainted(true);
        infoPanel.add(progressBar);
        
        return infoPanel;
    }
    
    /**
     * Draws the rep counters as a stacked bar chart.
     * 
     * @param g The graphics context
     */
    private void drawRepCounters(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        int width = getWidth();
        int height = repCountersPanel.getHeight();
        int barHeight = height - 4;
        
        // Draw background
        g2d.setColor(Color.LIGHT_GRAY);
        g2d.fillRect(2, 2, width - 4, barHeight);
        
        if (currentExercise instanceof com.phyvision.exercise.leg.ImprovedSquatExercise) {
            com.phyvision.exercise.leg.ImprovedSquatExercise exercise = (com.phyvision.exercise.leg.ImprovedSquatExercise) currentExercise;
            int correct = exercise.getCorrectRepetitions();
            int incorrect = exercise.getIncorrectRepetitions();
            int total = correct + incorrect;
            
            if (total > 0) {
                int correctWidth = (int)((double)correct / total * (width - 4));
                
                // Draw correct bar
                g2d.setColor(CORRECT_COLOR);
                g2d.fillRect(2, 2, correctWidth, barHeight);
                
                // Draw incorrect bar
                g2d.setColor(INCORRECT_COLOR);
                g2d.fillRect(2 + correctWidth, 2, width - 4 - correctWidth, barHeight);
                
                // Draw labels
                String correctText = String.valueOf(correct);
                String incorrectText = String.valueOf(incorrect);
                
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Arial", Font.BOLD, 12));
                
                // Draw correct count if bar is wide enough
                if (correctWidth > 20) {
                    int textWidth = g2d.getFontMetrics().stringWidth(correctText);
                    g2d.drawString(correctText, 2 + correctWidth/2 - textWidth/2, height/2 + 4);
                }
                
                // Draw incorrect count if bar is wide enough
                int incorrectWidth = width - 4 - correctWidth;
                if (incorrectWidth > 20) {
                    int textWidth = g2d.getFontMetrics().stringWidth(incorrectText);
                    g2d.drawString(incorrectText, 2 + correctWidth + incorrectWidth/2 - textWidth/2, height/2 + 4);
                }
                
                // Draw text below bar
                g2d.setColor(Color.BLACK);
                g2d.setFont(new Font("Arial", Font.PLAIN, 10));
                g2d.drawString("Doğru/Yanlış Tekrar Oranı", 5, height + 12);
            }
        } else if (currentExercise instanceof ShoulderPressExercise) {
            ShoulderPressExercise exercise = (ShoulderPressExercise) currentExercise;
            int correct = exercise.getCorrectRepetitions();
            int incorrect = exercise.getIncorrectRepetitions();
            int total = correct + incorrect;
            
            if (total > 0) {
                int correctWidth = (int)((double)correct / total * (width - 4));
                
                // Draw correct bar
                g2d.setColor(CORRECT_COLOR);
                g2d.fillRect(2, 2, correctWidth, barHeight);
                
                // Draw incorrect bar
                g2d.setColor(INCORRECT_COLOR);
                g2d.fillRect(2 + correctWidth, 2, width - 4 - correctWidth, barHeight);
                
                // Draw labels
                String correctText = String.valueOf(correct);
                String incorrectText = String.valueOf(incorrect);
                
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Arial", Font.BOLD, 12));
                
                // Draw correct count if bar is wide enough
                if (correctWidth > 20) {
                    int textWidth = g2d.getFontMetrics().stringWidth(correctText);
                    g2d.drawString(correctText, 2 + correctWidth/2 - textWidth/2, height/2 + 4);
                }
                
                // Draw incorrect count if bar is wide enough
                int incorrectWidth = width - 4 - correctWidth;
                if (incorrectWidth > 20) {
                    int textWidth = g2d.getFontMetrics().stringWidth(incorrectText);
                    g2d.drawString(incorrectText, 2 + correctWidth + incorrectWidth/2 - textWidth/2, height/2 + 4);
                }
                
                // Draw text below bar
                g2d.setColor(Color.BLACK);
                g2d.setFont(new Font("Arial", Font.PLAIN, 10));
                g2d.drawString("Doğru/Yanlış Tekrar Oranı", 5, height + 12);
            }
        }
    }
    
    /**
     * Draws the current pose on the panel.
     * 
     * @param g The graphics context
     */
    private void drawPose(Graphics g) {
        if (currentPose == null) {
            return;
        }
        
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        int width = getWidth();
        int height = getHeight();
        
        // Draw connections between joints
        g2d.setStroke(new BasicStroke(2f));
        g2d.setColor(LINE_COLOR);
        drawConnections(g2d, width, height);
        
        // Draw joints
        g2d.setColor(POINT_COLOR);
        for (Joint joint : currentPose.getJoints().values()) {
            // Skip joints with low visibility
            if (joint.getVisibility() < 0.5f) {
                continue;
            }
            
            // Convert normalized coordinates to screen coordinates
            int x = (int) ((joint.getPosition().getX() + 1.0) * width / 2);
            int y = (int) ((joint.getPosition().getY() + 1.0) * height / 2);
            
            // Draw joint as a circle
            Ellipse2D.Double circle = new Ellipse2D.Double(
                    x - POINT_SIZE / 2.0, 
                    y - POINT_SIZE / 2.0, 
                    POINT_SIZE, 
                    POINT_SIZE);
            g2d.fill(circle);
        }
    }
    
    /**
     * Draws connections between related joints.
     * 
     * @param g2d The graphics context
     * @param width The panel width
     * @param height The panel height
     */
    private void drawConnections(Graphics2D g2d, int width, int height) {
        // Define connections between joints
        int[][] connections = {
            // Face
            {Pose.NOSE, Pose.LEFT_EYE_INNER},
            {Pose.LEFT_EYE_INNER, Pose.LEFT_EYE},
            {Pose.LEFT_EYE, Pose.LEFT_EYE_OUTER},
            {Pose.LEFT_EYE_OUTER, Pose.LEFT_EAR},
            {Pose.NOSE, Pose.RIGHT_EYE_INNER},
            {Pose.RIGHT_EYE_INNER, Pose.RIGHT_EYE},
            {Pose.RIGHT_EYE, Pose.RIGHT_EYE_OUTER},
            {Pose.RIGHT_EYE_OUTER, Pose.RIGHT_EAR},
            {Pose.MOUTH_LEFT, Pose.MOUTH_RIGHT},
            
            // Upper body
            {Pose.LEFT_SHOULDER, Pose.RIGHT_SHOULDER},
            {Pose.LEFT_SHOULDER, Pose.LEFT_ELBOW},
            {Pose.LEFT_ELBOW, Pose.LEFT_WRIST},
            {Pose.RIGHT_SHOULDER, Pose.RIGHT_ELBOW},
            {Pose.RIGHT_ELBOW, Pose.RIGHT_WRIST},
            
            // Hands
            {Pose.LEFT_WRIST, Pose.LEFT_THUMB},
            {Pose.LEFT_WRIST, Pose.LEFT_PINKY},
            {Pose.LEFT_WRIST, Pose.LEFT_INDEX},
            {Pose.RIGHT_WRIST, Pose.RIGHT_THUMB},
            {Pose.RIGHT_WRIST, Pose.RIGHT_PINKY},
            {Pose.RIGHT_WRIST, Pose.RIGHT_INDEX},
            
            // Torso
            {Pose.LEFT_SHOULDER, Pose.LEFT_HIP},
            {Pose.RIGHT_SHOULDER, Pose.RIGHT_HIP},
            {Pose.LEFT_HIP, Pose.RIGHT_HIP},
            
            // Lower body
            {Pose.LEFT_HIP, Pose.LEFT_KNEE},
            {Pose.LEFT_KNEE, Pose.LEFT_ANKLE},
            {Pose.RIGHT_HIP, Pose.RIGHT_KNEE},
            {Pose.RIGHT_KNEE, Pose.RIGHT_ANKLE},
            
            // Feet
            {Pose.LEFT_ANKLE, Pose.LEFT_HEEL},
            {Pose.LEFT_HEEL, Pose.LEFT_FOOT_INDEX},
            {Pose.LEFT_ANKLE, Pose.LEFT_FOOT_INDEX},
            {Pose.RIGHT_ANKLE, Pose.RIGHT_HEEL},
            {Pose.RIGHT_HEEL, Pose.RIGHT_FOOT_INDEX},
            {Pose.RIGHT_ANKLE, Pose.RIGHT_FOOT_INDEX}
        };
        
        for (int[] connection : connections) {
            Joint joint1 = currentPose.getJoint(connection[0]);
            Joint joint2 = currentPose.getJoint(connection[1]);
            
            if (joint1 != null && joint2 != null && 
                joint1.getVisibility() >= 0.5f && joint2.getVisibility() >= 0.5f) {
                
                // Convert normalized coordinates to screen coordinates
                int x1 = (int) ((joint1.getPosition().getX() + 1.0) * width / 2);
                int y1 = (int) ((joint1.getPosition().getY() + 1.0) * height / 2);
                int x2 = (int) ((joint2.getPosition().getX() + 1.0) * width / 2);
                int y2 = (int) ((joint2.getPosition().getY() + 1.0) * height / 2);
                
                // Draw line between joints
                Line2D.Double line = new Line2D.Double(x1, y1, x2, y2);
                g2d.draw(line);
            }
        }
    }
    
    /**
     * Updates the panel with a new pose and exercise state.
     * 
     * @param pose The new pose
     * @param exercise The current exercise
     */
    public void update(Pose pose, Exercise exercise) {
        this.currentPose = pose;
        this.currentExercise = exercise;
        
        // Update UI elements
        if (exercise != null) {
            // Türkçe durum gösterimi
            String stateText;
            switch (exercise.getState()) {
                case NOT_STARTED:
                    stateText = "Başlamadı";
                    break;
                case IN_PROGRESS:
                    stateText = "Devam Ediyor";
                    break;
                case COMPLETED:
                    stateText = "Tamamlandı";
                    break;
                case FAILED:
                    stateText = "Başarısız";
                    break;
                default:
                    stateText = exercise.getState().toString();
            }
            statusLabel.setText("Durum: " + stateText);
            
            String feedback = exercise.getLatestFeedback();
            feedbackLabel.setText("<html>Geribildirim: " + (feedback != null ? feedback : "-") + "</html>");
            
            repCountLabel.setText(String.format("Tekrar: %d/%d", 
                    exercise.getCurrentRepetitions(), exercise.getTargetRepetitions()));
            
            // ImprovedSquatExercise
            if (exercise instanceof com.phyvision.exercise.leg.ImprovedSquatExercise) {
                com.phyvision.exercise.leg.ImprovedSquatExercise squat = (com.phyvision.exercise.leg.ImprovedSquatExercise) exercise;

                // Hareket durumu
                String movementState = squat.getMovementState();
                movementStateLabel.setText("Hareket: " + movementState);

                // Accuracy
                accuracyLabel.setText("Doğruluk: " + squat.getAccuracyPercentage());

                // Renk kodlama basit
                double acc = squat.getAccuracy();
                if (acc >= 0.8) {
                    accuracyLabel.setForeground(new Color(0, 128, 0));
                } else if (acc >= 0.6) {
                    accuracyLabel.setForeground(new Color(255, 140, 0));
                } else {
                    accuracyLabel.setForeground(new Color(178, 34, 34));
                }

                formQualityLabel.setText("Form Kalitesi: -");
                formQualityLabel.setForeground(Color.GRAY);
            }
            // Update accuracy for ShoulderPressExercise
            else if (exercise instanceof ShoulderPressExercise) {
                ShoulderPressExercise shoulderPress = (ShoulderPressExercise) exercise;
                
                // Hareket durumunu göster
                String movementState = shoulderPress.getMovementState();
                String movementText = "Hareket: ";
                
                // Hareket türüne göre renklendir
                switch (movementState) {
                    case "hazır":
                        movementText += "Hazır";
                        movementStateLabel.setForeground(new Color(100, 100, 100)); // Gri
                        break;
                    case "başlangıç":
                        movementText += "Başlangıç Pozisyonu";
                        movementStateLabel.setForeground(new Color(0, 0, 150)); // Mavi
                        break;
                    case "kaldırıyor":
                        movementText += "Kaldırıyor ↑";
                        movementStateLabel.setForeground(new Color(0, 150, 0)); // Yeşil
                        break;
                    case "yukarıda":
                        movementText += "Yukarıda ▲";
                        movementStateLabel.setForeground(new Color(150, 0, 0)); // Kırmızı
                        break;
                    case "indiriyor":
                        movementText += "İndiriyor ↓";
                        movementStateLabel.setForeground(new Color(150, 150, 0)); // Sarı
                        break;
                    case "tamamlandı":
                        movementText += "Tekrar Tamamlandı ✓";
                        movementStateLabel.setForeground(new Color(0, 150, 150)); // Turkuaz
                        break;
                    default:
                        movementText += movementState;
                }
                movementStateLabel.setText(movementText);
                
                // Doğruluk yüzdesini göster
                accuracyLabel.setText("Doğruluk: " + shoulderPress.getAccuracyPercentage());
                
                // Form kalitesini göster
                double formQuality = shoulderPress.getFormQualityScore() * 100;
                formQualityLabel.setText(String.format("Form Kalitesi: %.1f%%", formQuality));
                
                // Form kalitesine göre renk değiştir
                if (formQuality >= 80) {
                    formQualityLabel.setForeground(new Color(0, 128, 0)); // Koyu yeşil
                } else if (formQuality >= 60) {
                    formQualityLabel.setForeground(new Color(255, 140, 0)); // Turuncu
                } else {
                    formQualityLabel.setForeground(new Color(178, 34, 34)); // Kırmızı
                }
                
                // Change color based on accuracy
                double accuracy = shoulderPress.getAccuracy();
                if (accuracy >= 0.8) {
                    accuracyLabel.setForeground(new Color(0, 128, 0)); // Koyu yeşil
                } else if (accuracy >= 0.6) {
                    accuracyLabel.setForeground(new Color(255, 140, 0)); // Turuncu
                } else {
                    accuracyLabel.setForeground(new Color(178, 34, 34)); // Kırmızı
                }
            } else {
                movementStateLabel.setText("Hareket: -");
                movementStateLabel.setForeground(Color.GRAY);
                
                accuracyLabel.setText("Doğruluk: -");
                accuracyLabel.setForeground(Color.GRAY);
                
                formQualityLabel.setText("Form Kalitesi: -");
                formQualityLabel.setForeground(Color.GRAY);
            }
            
            int progress = (int) (100.0 * exercise.getCurrentRepetitions() / exercise.getTargetRepetitions());
            progressBar.setValue(progress);
        }
        
        // Repaint the panel
        repaint();
        repCountersPanel.repaint();
    }
} 