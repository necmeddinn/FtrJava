package com.phyvision.ui;

import com.phyvision.exercise.Exercise;
import com.phyvision.exercise.arm.BicepCurlExercise;
import com.phyvision.exercise.leg.SquatExercise;
import com.phyvision.exercise.shoulder.ShoulderPressExercise;
import com.phyvision.exercise.shoulder.ShoulderRaiseExercise;
import com.phyvision.model.Pose;
import com.phyvision.model.User;
import com.phyvision.service.ExerciseService;
import com.phyvision.util.PoseDataSimulator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main application window displayed after successful login.
 */
public class MainApplicationFrame extends JFrame {
    private final User currentUser;
    private JPanel contentPanel;
    private JPanel sidebarPanel;
    private ExerciseAnalysisPanel analysisPanel;
    private BodyRegionsPanel bodyRegionsPanel;
    private LiveExerciseAnalysisPanel liveExerciseAnalysisPanel;
    private final ExerciseService exerciseService;
    
    // Exercise analysis components
    private JComboBox<String> exerciseSelector;
    private JButton startButton;
    private JButton resetButton;
    private Timer animationTimer;
    private Exercise currentExercise;
    private Pose[] poseSequence;
    private int currentFrameIndex;
    private static final int ANIMATION_DELAY = 200; // milliseconds
    
    public MainApplicationFrame(User user) {
        this.currentUser = user;
        this.exerciseService = new ExerciseService();
        initializeUI();
    }
    
    private void initializeUI() {
        // Set frame properties
        setTitle("PhyVision - Fizik Tedavi Egzersiz Analizi");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        // Add window listener to clean up resources on close
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                // Clean up resources
                if (liveExerciseAnalysisPanel != null) {
                    liveExerciseAnalysisPanel.cleanup();
                }
            }
        });
        
        // Create main panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        
        // Create header panel
        JPanel headerPanel = createHeaderPanel();
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        
        // Create sidebar panel
        sidebarPanel = createSidebarPanel();
        mainPanel.add(sidebarPanel, BorderLayout.WEST);
        
        // Create content panel
        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Add welcome message to content panel
        JPanel welcomePanel = createWelcomePanel();
        contentPanel.add(welcomePanel, BorderLayout.CENTER);
        
        mainPanel.add(contentPanel, BorderLayout.CENTER);
        
        // Add main panel to frame
        setContentPane(mainPanel);
        
        // Initialize animation timer for exercise analysis
        animationTimer = new Timer(ANIMATION_DELAY, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (currentFrameIndex < poseSequence.length) {
                    // Process next pose
                    Pose pose = poseSequence[currentFrameIndex++];
                    currentExercise.processPose(pose);
                    analysisPanel.update(pose, currentExercise);
                } else {
                    // Stop animation when sequence is complete
                    animationTimer.stop();
                    startButton.setEnabled(true);
                }
            }
        });
    }
    
    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(138, 116, 185)); // Purple color
        headerPanel.setPreferredSize(new Dimension(0, 60));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        
        // Add logo
        JLabel logoLabel = new JLabel("PhyVision");
        logoLabel.setFont(new Font("Arial", Font.BOLD, 24));
        logoLabel.setForeground(Color.WHITE);
        headerPanel.add(logoLabel, BorderLayout.WEST);
        
        // Add user info and logout button
        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        userPanel.setOpaque(false);
        
        JLabel userLabel = new JLabel(currentUser.getFullName() + " (" + getUserRoleText(currentUser.getRole()) + ")");
        userLabel.setForeground(Color.WHITE);
        userLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        userPanel.add(userLabel);
        
        JButton logoutButton = new JButton("Çıkış");
        logoutButton.setFocusPainted(false);
        logoutButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                logout();
            }
        });
        userPanel.add(logoutButton);
        
        headerPanel.add(userPanel, BorderLayout.EAST);
        
        return headerPanel;
    }
    
    private JPanel createSidebarPanel() {
        JPanel sidebarPanel = new JPanel();
        sidebarPanel.setBackground(new Color(245, 245, 250));
        sidebarPanel.setPreferredSize(new Dimension(250, 0));
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
        
        // Add menu items based on user role
        if (currentUser.getRole() == User.UserRole.PATIENT) {
            addMenuButton(sidebarPanel, "Ana Sayfa", e -> showWelcomePanel());
            addMenuButton(sidebarPanel, "Profil", e -> showProfilePanel());
        } else if (currentUser.getRole() == User.UserRole.PHYSIOTHERAPIST) {
            addMenuButton(sidebarPanel, "Ana Sayfa", e -> showWelcomePanel());
            addMenuButton(sidebarPanel, "Hastalarım", e -> showPatientsPanel());
            addMenuButton(sidebarPanel, "Egzersiz Oluştur", e -> showCreateExercisePanel());
            addMenuButton(sidebarPanel, "Analiz Raporları", e -> showAnalysisReportsPanel());
            addMenuButton(sidebarPanel, "Profil", e -> showProfilePanel());
        } else if (currentUser.getRole() == User.UserRole.ADMIN) {
            addMenuButton(sidebarPanel, "Ana Sayfa", e -> showWelcomePanel());
            addMenuButton(sidebarPanel, "Kullanıcı Yönetimi", e -> showUserManagementPanel());
            addMenuButton(sidebarPanel, "Sistem Ayarları", e -> showSystemSettingsPanel());
            addMenuButton(sidebarPanel, "Profil", e -> showProfilePanel());
        }
        
        // Add filler to push everything to the top
        sidebarPanel.add(Box.createVerticalGlue());
        
        return sidebarPanel;
    }
    
    private void addMenuButton(JPanel panel, String text, ActionListener listener) {
        JButton button = new JButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(230, 40));
        button.setPreferredSize(new Dimension(230, 40));
        button.setFont(new Font("Arial", Font.PLAIN, 14));
        button.setFocusPainted(false);
        
        // Add modern styling to buttons
        button.setBackground(new Color(245, 245, 250));
        button.setForeground(new Color(50, 50, 50));
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        
        // Add hover effect
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(138, 116, 185));
                button.setForeground(Color.WHITE);
            }
            
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(245, 245, 250));
                button.setForeground(new Color(50, 50, 50));
            }
        });
        
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.addActionListener(listener);
        
        panel.add(button);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
    }
    
    private JPanel createWelcomePanel() {
        JPanel welcomePanel = new JPanel(new BorderLayout(0, 20));
        welcomePanel.setBackground(new Color(245, 245, 250));
        
        // Create a modern welcome header with gradient background
        JPanel headerPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gradient = new GradientPaint(0, 0, new Color(138, 116, 185), getWidth(), 0, new Color(108, 86, 155));
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
            }
        };
        headerPanel.setLayout(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        headerPanel.setPreferredSize(new Dimension(0, 100));
        
        JLabel welcomeLabel = new JLabel("Hoş geldiniz, " + currentUser.getFullName() + "!");
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 26));
        welcomeLabel.setForeground(Color.WHITE);
        headerPanel.add(welcomeLabel, BorderLayout.WEST);
        
        // Add date and time
        JLabel dateLabel = new JLabel(new java.text.SimpleDateFormat("dd MMMM yyyy, EEEE").format(new java.util.Date()));
        dateLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        dateLabel.setForeground(new Color(230, 230, 230));
        headerPanel.add(dateLabel, BorderLayout.EAST);
        
        welcomePanel.add(headerPanel, BorderLayout.NORTH);
        
        // Create a tabbed pane with modern styling
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Arial", Font.PLAIN, 14));
        tabbedPane.setBackground(new Color(245, 245, 250));
        tabbedPane.setBorder(BorderFactory.createEmptyBorder());
        
        // Add the main info panel as the first tab with a card design
        JPanel infoPanel = createInfoPanel();
        
        // Create icons for tabs
        ImageIcon infoIcon = null;
        ImageIcon regionsIcon = null;
        ImageIcon progressIcon = null;
        
        try {
            // Try to load icons if available
            infoIcon = new ImageIcon(getClass().getResource("/icons/info.png"));
            regionsIcon = new ImageIcon(getClass().getResource("/icons/body.png"));
            progressIcon = new ImageIcon(getClass().getResource("/icons/chart.png"));
        } catch (Exception e) {
            // Icons not available, will use text-only tabs
        }
        
        // Add tabs with icons if available
        tabbedPane.addTab("Genel Bilgi", infoIcon, infoPanel);
        
        // Create and add Bölgeler tab
        if (bodyRegionsPanel == null) {
            bodyRegionsPanel = new BodyRegionsPanel(exerciseService);
            bodyRegionsPanel.setExerciseSelectionListener(new BodyRegionsPanel.ExerciseSelectionListener() {
                @Override
                public void onExerciseSelected(Exercise exercise) {
                    showLiveExerciseAnalysisPanel(exercise);
                }
            });
        }
        tabbedPane.addTab("Bölgeler", regionsIcon, bodyRegionsPanel);
        
        // Create and add İlerleme Raporu tab with a modern design
        JPanel progressPanel = createProgressPanel();
        tabbedPane.addTab("İlerleme Raporu", progressIcon, progressPanel);
        
        welcomePanel.add(tabbedPane, BorderLayout.CENTER);
        
        return welcomePanel;
    }
    
    private JPanel createInfoPanel() {
        // Create a card-like panel with shadow effect
        JPanel cardPanel = new JPanel(new BorderLayout(0, 20));
        cardPanel.setBackground(Color.WHITE);
        cardPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 230, 230), 1),
            BorderFactory.createEmptyBorder(25, 25, 25, 25)
        ));
        
        // Add user summary section
        JPanel userSummaryPanel = new JPanel(new BorderLayout(20, 0));
        userSummaryPanel.setBackground(Color.WHITE);
        
        // User avatar placeholder (circle)
        JPanel avatarPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(new Color(138, 116, 185));
                g2d.fillOval(0, 0, 80, 80);
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Arial", Font.BOLD, 32));
                FontMetrics fm = g2d.getFontMetrics();
                String initials = String.valueOf(currentUser.getFullName().charAt(0));
                int x = (80 - fm.stringWidth(initials)) / 2;
                int y = ((80 - fm.getHeight()) / 2) + fm.getAscent();
                g2d.drawString(initials, x, y);
            }
            
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(80, 80);
            }
        };
        
        userSummaryPanel.add(avatarPanel, BorderLayout.WEST);
        
        // User details
        JPanel userDetailsPanel = new JPanel();
        userDetailsPanel.setLayout(new BoxLayout(userDetailsPanel, BoxLayout.Y_AXIS));
        userDetailsPanel.setBackground(Color.WHITE);
        
        JLabel nameLabel = new JLabel(currentUser.getFullName());
        nameLabel.setFont(new Font("Arial", Font.BOLD, 18));
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel roleLabel = new JLabel(getUserRoleText(currentUser.getRole()));
        roleLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        roleLabel.setForeground(new Color(100, 100, 100));
        roleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel emailLabel = new JLabel(currentUser.getEmail());
        emailLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        emailLabel.setForeground(new Color(120, 120, 120));
        emailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        userDetailsPanel.add(nameLabel);
        userDetailsPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        userDetailsPanel.add(roleLabel);
        userDetailsPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        userDetailsPanel.add(emailLabel);
        
        userSummaryPanel.add(userDetailsPanel, BorderLayout.CENTER);
        
        cardPanel.add(userSummaryPanel, BorderLayout.NORTH);
        
        // Add description in a card
        JPanel descriptionPanel = new JPanel(new BorderLayout());
        descriptionPanel.setBackground(new Color(248, 248, 255));
        descriptionPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 230, 240), 1),
            BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));
        
        JLabel infoIcon = new JLabel("\uD83D\uDCA1"); // Lightbulb emoji
        infoIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
        descriptionPanel.add(infoIcon, BorderLayout.WEST);
        
        JLabel descriptionLabel = new JLabel("<html><body width='400'>" + getWelcomeDescription() + "</body></html>");
        descriptionLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        descriptionPanel.add(descriptionLabel, BorderLayout.CENTER);
        
        cardPanel.add(descriptionPanel, BorderLayout.CENTER);
        
        // Quick actions panel
        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionsPanel.setBackground(Color.WHITE);
        
        addActionButton(actionsPanel, "Profil Düzenle", e -> showProfilePanel());
        addActionButton(actionsPanel, "Yardım", e -> JOptionPane.showMessageDialog(this, "Yardım özelliği henüz uygulanmadı.", "Yardım", JOptionPane.INFORMATION_MESSAGE));
        
        cardPanel.add(actionsPanel, BorderLayout.SOUTH);
        
        // Wrap the card in a container with padding
        JPanel containerPanel = new JPanel(new BorderLayout());
        containerPanel.setBackground(new Color(245, 245, 250));
        containerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        containerPanel.add(cardPanel, BorderLayout.NORTH);
        
        return containerPanel;
    }
    
    private JPanel createProgressPanel() {
        JPanel progressPanel = new JPanel(new BorderLayout(0, 20));
        progressPanel.setBackground(new Color(245, 245, 250));
        progressPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Create a card for the progress content
        JPanel cardPanel = new JPanel(new BorderLayout());
        cardPanel.setBackground(Color.WHITE);
        cardPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 230, 230), 1),
            BorderFactory.createEmptyBorder(25, 25, 25, 25)
        ));
        
        // Create a title panel
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(Color.WHITE);
        
        JLabel titleLabel = new JLabel("Egzersiz İlerleme Raporu");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titlePanel.add(titleLabel, BorderLayout.WEST);
        
        // Add refresh button
        JButton refreshButton = new JButton("Yenile");
        refreshButton.setFocusPainted(false);
        refreshButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        refreshButton.setBackground(new Color(138, 116, 185));
        refreshButton.setForeground(Color.WHITE);
        refreshButton.addActionListener(e -> refreshProgressPanel());
        titlePanel.add(refreshButton, BorderLayout.EAST);
        
        cardPanel.add(titlePanel, BorderLayout.NORTH);
        
        // Create a panel for the exercise results
        JPanel resultsPanel = new JPanel();
        resultsPanel.setLayout(new BoxLayout(resultsPanel, BoxLayout.Y_AXIS));
        resultsPanel.setBackground(Color.WHITE);
        
        // Try to get exercise results from the service
        try {
            // Import and use the PythonPoseService
            com.phyvision.service.PythonPoseService poseService = new com.phyvision.service.PythonPoseService();
            List<com.phyvision.model.ExerciseResult> results = poseService.getExerciseData(currentUser);
            
            if (results.isEmpty()) {
                // No results yet
                JLabel noResultsLabel = new JLabel("Henüz egzersiz kaydınız bulunmamaktadır.");
                noResultsLabel.setFont(new Font("Arial", Font.PLAIN, 14));
                noResultsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                resultsPanel.add(noResultsLabel);
            } else {
                // Group results by exercise type
                Map<String, List<com.phyvision.model.ExerciseResult>> resultsByType = new HashMap<>();
                for (com.phyvision.model.ExerciseResult result : results) {
                    String exerciseType = result.getExerciseType();
                    if (!resultsByType.containsKey(exerciseType)) {
                        resultsByType.put(exerciseType, new ArrayList<>());
                    }
                    resultsByType.get(exerciseType).add(result);
                }
                
                // Create a panel for each exercise type
                for (Map.Entry<String, List<com.phyvision.model.ExerciseResult>> entry : resultsByType.entrySet()) {
                    String exerciseType = entry.getKey();
                    List<com.phyvision.model.ExerciseResult> exerciseResults = entry.getValue();
                    
                    // Get the first result to get the exercise name
                    String exerciseName = exerciseResults.get(0).getExerciseTypeName();
                    
                    // Create a panel for this exercise type
                    JPanel exercisePanel = new JPanel();
                    exercisePanel.setLayout(new BoxLayout(exercisePanel, BoxLayout.Y_AXIS));
                    exercisePanel.setBackground(new Color(248, 248, 255));
                    exercisePanel.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(230, 230, 240), 1),
                        BorderFactory.createEmptyBorder(15, 15, 15, 15)
                    ));
                    exercisePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
                    
                    // Add exercise name
                    JLabel exerciseNameLabel = new JLabel(exerciseName);
                    exerciseNameLabel.setFont(new Font("Arial", Font.BOLD, 16));
                    exerciseNameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                    exercisePanel.add(exerciseNameLabel);
                    exercisePanel.add(Box.createRigidArea(new Dimension(0, 10)));
                    
                    // Calculate total stats
                    int totalRepetitions = 0;
                    int totalCorrectRepetitions = 0;
                    for (com.phyvision.model.ExerciseResult result : exerciseResults) {
                        totalRepetitions += result.getRepetitions();
                        totalCorrectRepetitions += result.getCorrectRepetitions();
                    }
                    double totalAccuracy = totalRepetitions > 0 ? (double) totalCorrectRepetitions / totalRepetitions : 0;
                    
                    // Add total stats
                    JPanel statsPanel = new JPanel(new GridLayout(1, 3, 10, 0));
                    statsPanel.setBackground(new Color(248, 248, 255));
                    statsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
                    statsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
                    
                    addStatLabel(statsPanel, "Toplam Tekrar", String.valueOf(totalRepetitions));
                    addStatLabel(statsPanel, "Doğru Tekrar", String.valueOf(totalCorrectRepetitions));
                    addStatLabel(statsPanel, "Doğruluk Oranı", String.format("%.1f%%", totalAccuracy * 100));
                    
                    exercisePanel.add(statsPanel);
                    exercisePanel.add(Box.createRigidArea(new Dimension(0, 15)));
                    
                    // Add a table for the results
                    String[] columnNames = {"Tarih", "Tekrar", "Doğru", "Doğruluk"};
                    Object[][] data = new Object[exerciseResults.size()][4];
                    
                    for (int i = 0; i < exerciseResults.size(); i++) {
                        com.phyvision.model.ExerciseResult result = exerciseResults.get(i);
                        data[i][0] = result.getDate();
                        data[i][1] = result.getRepetitions();
                        data[i][2] = result.getCorrectRepetitions();
                        data[i][3] = result.getFormattedAccuracy();
                    }
                    
                    JTable table = new JTable(data, columnNames);
                    table.setFillsViewportHeight(true);
                    table.setRowHeight(25);
                    table.getTableHeader().setReorderingAllowed(false);
                    
                    JScrollPane scrollPane = new JScrollPane(table);
                    scrollPane.setAlignmentX(Component.LEFT_ALIGNMENT);
                    scrollPane.setPreferredSize(new Dimension(500, 150));
                    
                    exercisePanel.add(scrollPane);
                    
                    // Add this exercise panel to the results panel
                    resultsPanel.add(exercisePanel);
                    resultsPanel.add(Box.createRigidArea(new Dimension(0, 20)));
                }
            }
        } catch (Exception e) {
            // Error getting results
            JLabel errorLabel = new JLabel("Egzersiz sonuçları alınırken bir hata oluştu: " + e.getMessage());
            errorLabel.setFont(new Font("Arial", Font.PLAIN, 14));
            errorLabel.setForeground(Color.RED);
            errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            resultsPanel.add(errorLabel);
        }
        
        // Add the results panel to a scroll pane
        JScrollPane scrollPane = new JScrollPane(resultsPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        cardPanel.add(scrollPane, BorderLayout.CENTER);
        progressPanel.add(cardPanel, BorderLayout.CENTER);
        
        return progressPanel;
    }
    
    // Helper method to add a stat label to the stats panel
    private void addStatLabel(JPanel panel, String title, String value) {
        JPanel statPanel = new JPanel();
        statPanel.setLayout(new BoxLayout(statPanel, BoxLayout.Y_AXIS));
        statPanel.setBackground(new Color(248, 248, 255));
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        titleLabel.setForeground(new Color(100, 100, 100));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Arial", Font.BOLD, 16));
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        statPanel.add(titleLabel);
        statPanel.add(valueLabel);
        
        panel.add(statPanel);
    }
    
    // Method to refresh the progress panel
    private void refreshProgressPanel() {
        showProgressPanel();
    }
    
    private void addActionButton(JPanel panel, String text, ActionListener listener) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.PLAIN, 14));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Modern button styling with light background and black text
        button.setBackground(new Color(240, 240, 245));
        button.setForeground(Color.BLACK);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 210), 1, true),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        
        // Add hover effect
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(230, 230, 235));
            }
            
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(new Color(240, 240, 245));
            }
        });
        
        button.addActionListener(listener);
        panel.add(button);
    }
    
    private String getWelcomeDescription() {
        switch (currentUser.getRole()) {
            case PATIENT:
                return "Hoş geldiniz! Ana sayfa sekmelerinden vücut bölgelerini görüntüleyebilir, egzersizlerinizi yapabilir ve ilerleme raporunuzu takip edebilirsiniz.";
            case PHYSIOTHERAPIST:
                return "Hoş geldiniz! Ana sayfa sekmelerinden vücut bölgelerini inceleyebilir ve hasta ilerleme raporlarını görüntüleyebilirsiniz.";
            case ADMIN:
                return "Hoş geldiniz! Ana sayfa sekmelerinden sistem durumunu ve kullanıcı istatistiklerini takip edebilirsiniz.";
            default:
                return "";
        }
    }
    
    private String getUserRoleText(User.UserRole role) {
        switch (role) {
            case PATIENT:
                return "Hasta";
            case PHYSIOTHERAPIST:
                return "Fizyoterapist";
            case ADMIN:
                return "Yönetici";
            default:
                return "";
        }
    }
    
    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Çıkış yapmak istediğinize emin misiniz?",
                "Çıkış",
                JOptionPane.YES_NO_OPTION);
        
        if (choice == JOptionPane.YES_OPTION) {
            // Clean up resources
            if (liveExerciseAnalysisPanel != null) {
                liveExerciseAnalysisPanel.cleanup();
            }
            
            dispose();
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        }
    }
    
    // Content panel switching methods
    private void showWelcomePanel() {
        contentPanel.removeAll();
        contentPanel.add(createWelcomePanel(), BorderLayout.CENTER);
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showBodyRegionsPanel() {
        contentPanel.removeAll();
        JLabel label = new JLabel("Vücut Bölgeleri");
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        if (bodyRegionsPanel == null) {
            bodyRegionsPanel = new BodyRegionsPanel(exerciseService);
            bodyRegionsPanel.setExerciseSelectionListener(new BodyRegionsPanel.ExerciseSelectionListener() {
                @Override
                public void onExerciseSelected(Exercise exercise) {
                    showLiveExerciseAnalysisPanel(exercise);
                }
            });
        }
        
        contentPanel.add(bodyRegionsPanel, BorderLayout.CENTER);
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showLiveExerciseAnalysisPanel(Exercise exercise) {
        contentPanel.removeAll();
        
        JLabel label = new JLabel("Egzersiz Analizi: " + exercise.getName());
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        if (liveExerciseAnalysisPanel == null) {
            liveExerciseAnalysisPanel = new LiveExerciseAnalysisPanel();
        }
        
        liveExerciseAnalysisPanel.setExercise(exercise);
        liveExerciseAnalysisPanel.setCurrentUser(currentUser);
        contentPanel.add(liveExerciseAnalysisPanel, BorderLayout.CENTER);
        
        // Add back button
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton backButton = new JButton("Geri");
        backButton.setFont(new Font("Arial", Font.PLAIN, 14));
        backButton.setFocusPainted(false);
        backButton.setBackground(new Color(138, 116, 185));
        backButton.setForeground(Color.WHITE);
        backButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(118, 96, 165), 1, true),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        backButton.addActionListener(e -> {
            // Cleanup resources before going back
            liveExerciseAnalysisPanel.cleanup();
            showBodyRegionsPanel();
        });
        buttonPanel.add(backButton);
        contentPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showProgressPanel() {
        contentPanel.removeAll();
        JLabel label = new JLabel("İlerleme Raporu");
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        panel.add(new JLabel("Bu özellik henüz uygulanmadı."), BorderLayout.CENTER);
        contentPanel.add(panel, BorderLayout.CENTER);
        
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showProfilePanel() {
        contentPanel.removeAll();
        JLabel label = new JLabel("Profil");
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        panel.add(new JLabel("Bu özellik henüz uygulanmadı."), BorderLayout.CENTER);
        contentPanel.add(panel, BorderLayout.CENTER);
        
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showPatientsPanel() {
        contentPanel.removeAll();
        JLabel label = new JLabel("Hastalarım");
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        panel.add(new JLabel("Bu özellik henüz uygulanmadı."), BorderLayout.CENTER);
        contentPanel.add(panel, BorderLayout.CENTER);
        
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showCreateExercisePanel() {
        contentPanel.removeAll();
        JLabel label = new JLabel("Egzersiz Oluştur");
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        panel.add(new JLabel("Bu özellik henüz uygulanmadı."), BorderLayout.CENTER);
        contentPanel.add(panel, BorderLayout.CENTER);
        
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showAnalysisReportsPanel() {
        contentPanel.removeAll();
        JLabel label = new JLabel("Analiz Raporları");
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        panel.add(new JLabel("Bu özellik henüz uygulanmadı."), BorderLayout.CENTER);
        contentPanel.add(panel, BorderLayout.CENTER);
        
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showUserManagementPanel() {
        contentPanel.removeAll();
        JLabel label = new JLabel("Kullanıcı Yönetimi");
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        panel.add(new JLabel("Bu özellik henüz uygulanmadı."), BorderLayout.CENTER);
        contentPanel.add(panel, BorderLayout.CENTER);
        
        contentPanel.revalidate();
        contentPanel.repaint();
    }
    
    private void showSystemSettingsPanel() {
        contentPanel.removeAll();
        JLabel label = new JLabel("Sistem Ayarları");
        label.setFont(new Font("Arial", Font.BOLD, 24));
        contentPanel.add(label, BorderLayout.NORTH);
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        panel.add(new JLabel("Bu özellik henüz uygulanmadı."), BorderLayout.CENTER);
        contentPanel.add(panel, BorderLayout.CENTER);
        
        contentPanel.revalidate();
        contentPanel.repaint();
    }
} 