package com.phyvision.ui;

import com.phyvision.model.User;
import com.phyvision.service.AuthenticationService;
import com.phyvision.service.impl.InMemoryAuthenticationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;

/**
 * Login frame for user authentication.
 */
public class LoginFrame extends JFrame {
    private JTextField emailField;
    private JPasswordField passwordField;
    private JCheckBox rememberMeCheckBox;
    private JButton loginButton;
    private JButton googleButton;
    private JButton facebookButton;
    private JLabel registerLabel;
    private JLabel forgotPasswordLabel;
    
    private final AuthenticationService authService;

    /**
     * Creates a new login frame.
     */
    public LoginFrame() {
        // Initialize the authentication service
        this.authService = new InMemoryAuthenticationService();
        
        initializeUI();
    }

    /**
     * Initializes the UI components.
     */
    private void initializeUI() {
        // Set frame properties
        setTitle("PhyVision - Fizik Tedavi Egzersiz Analizi");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);
        setBackground(Color.WHITE);
        
        // Create main panel with BorderLayout
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Create left panel for logo
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(Color.WHITE);
        leftPanel.setPreferredSize(new Dimension(350, 0));
        
        // Add logo
        JLabel logoLabel = new JLabel("PhyVision");
        logoLabel.setFont(new Font("Arial", Font.BOLD, 36));
        logoLabel.setForeground(new Color(138, 116, 185)); // Purple color
        logoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        leftPanel.add(logoLabel, BorderLayout.CENTER);
        
        // Create right panel for login form
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 10, 10, 10);
        
        // Welcome message
        JLabel welcomeLabel = new JLabel("Hoş Geldiniz!");
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 32));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        rightPanel.add(welcomeLabel, gbc);
        
        // Registration message
        JPanel registerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        registerPanel.setBackground(Color.WHITE);
        JLabel newUserLabel = new JLabel("Yeni kullanıcı mısınız?");
        registerLabel = new JLabel("Kayıt Olun");
        registerLabel.setForeground(new Color(138, 116, 185)); // Purple color
        registerLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        registerPanel.add(newUserLabel);
        registerPanel.add(registerLabel);
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(5, 10, 20, 10);
        rightPanel.add(registerPanel, gbc);
        
        // Email field
        JLabel emailLabel = new JLabel("Email");
        emailLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(10, 10, 5, 10);
        rightPanel.add(emailLabel, gbc);
        
        emailField = new JTextField(20);
        emailField.setPreferredSize(new Dimension(emailField.getPreferredSize().width, 40));
        emailField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY, 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 10, 15, 10);
        rightPanel.add(emailField, gbc);
        
        // Password field
        JLabel passwordLabel = new JLabel("Şifre");
        passwordLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(10, 10, 5, 10);
        rightPanel.add(passwordLabel, gbc);
        
        passwordField = new JPasswordField(20);
        passwordField.setPreferredSize(new Dimension(passwordField.getPreferredSize().width, 40));
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY, 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 10, 15, 10);
        rightPanel.add(passwordField, gbc);
        
        // Remember me and forgot password
        JPanel optionsPanel = new JPanel(new BorderLayout());
        optionsPanel.setBackground(Color.WHITE);
        
        rememberMeCheckBox = new JCheckBox("Beni hatırla");
        rememberMeCheckBox.setBackground(Color.WHITE);
        rememberMeCheckBox.setFocusPainted(false);
        optionsPanel.add(rememberMeCheckBox, BorderLayout.WEST);
        
        forgotPasswordLabel = new JLabel("Şifreyi mi unuttun?");
        forgotPasswordLabel.setForeground(new Color(138, 116, 185)); // Purple color
        forgotPasswordLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        optionsPanel.add(forgotPasswordLabel, BorderLayout.EAST);
        
        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 10, 20, 10);
        rightPanel.add(optionsPanel, gbc);
        
        // Login button - Custom rounded button
        loginButton = new JButton("Giriş Yap") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(138, 116, 185));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.dispose();
                
                super.paintComponent(g);
            }
            
            @Override
            public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                size.height = 50;
                return size;
            }
        };
        loginButton.setForeground(Color.WHITE);
        loginButton.setContentAreaFilled(false);
        loginButton.setBorderPainted(false);
        loginButton.setFocusPainted(false);
        loginButton.setOpaque(false);
        loginButton.setFont(new Font("Arial", Font.BOLD, 14));
        
        gbc.gridx = 0;
        gbc.gridy = 7;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 10, 20, 10);
        rightPanel.add(loginButton, gbc);
        
        // Or label
        JPanel orPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        orPanel.setBackground(Color.WHITE);
        JLabel orLabel = new JLabel("ya da");
        orLabel.setForeground(Color.GRAY);
        orPanel.add(orLabel);
        gbc.gridx = 0;
        gbc.gridy = 8;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 10, 20, 10);
        rightPanel.add(orPanel, gbc);
        
        // Social login buttons
        JPanel socialPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        socialPanel.setBackground(Color.WHITE);
        
        // Google button - Custom rounded button
        googleButton = new JButton("Google") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(234, 67, 53));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.dispose();
                
                super.paintComponent(g);
            }
            
            @Override
            public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                size.height = 50;
                return size;
            }
        };
        googleButton.setForeground(Color.WHITE);
        googleButton.setContentAreaFilled(false);
        googleButton.setBorderPainted(false);
        googleButton.setFocusPainted(false);
        googleButton.setOpaque(false);
        googleButton.setFont(new Font("Arial", Font.BOLD, 14));
        socialPanel.add(googleButton);
        
        // Facebook button - Custom rounded button
        facebookButton = new JButton("Facebook") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(66, 103, 178));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.dispose();
                
                super.paintComponent(g);
            }
            
            @Override
            public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                size.height = 50;
                return size;
            }
        };
        facebookButton.setForeground(Color.WHITE);
        facebookButton.setContentAreaFilled(false);
        facebookButton.setBorderPainted(false);
        facebookButton.setFocusPainted(false);
        facebookButton.setOpaque(false);
        facebookButton.setFont(new Font("Arial", Font.BOLD, 14));
        socialPanel.add(facebookButton);
        
        gbc.gridx = 0;
        gbc.gridy = 9;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 10, 10, 10);
        rightPanel.add(socialPanel, gbc);
        
        // Add panels to main panel
        mainPanel.add(leftPanel, BorderLayout.WEST);
        mainPanel.add(rightPanel, BorderLayout.CENTER);
        
        // Add main panel to frame
        setContentPane(mainPanel);
        
        // Add event listeners
        addEventListeners();
    }
    
    private void addEventListeners() {
        loginButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                login();
            }
        });
        
        registerLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                openRegistrationForm();
            }
        });
        
        forgotPasswordLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                String email = JOptionPane.showInputDialog(LoginFrame.this, 
                        "Şifrenizi sıfırlamak için email adresinizi girin:", 
                        "Şifre Sıfırlama", 
                        JOptionPane.QUESTION_MESSAGE);
                
                if (email != null && !email.isEmpty()) {
                    boolean resetRequested = authService.requestPasswordReset(email);
                    if (resetRequested) {
                        JOptionPane.showMessageDialog(LoginFrame.this, 
                                "Şifre sıfırlama bağlantısı email adresinize gönderildi.", 
                                "Bilgi", 
                                JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(LoginFrame.this, 
                                "Bu email adresi sistemde bulunamadı.", 
                                "Hata", 
                                JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        });
        
        googleButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(LoginFrame.this, 
                        "Google ile giriş özelliği henüz uygulanmadı.", 
                        "Bilgi", 
                        JOptionPane.INFORMATION_MESSAGE);
            }
        });
        
        facebookButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(LoginFrame.this, 
                        "Facebook ile giriş özelliği henüz uygulanmadı.", 
                        "Bilgi", 
                        JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }
    
    private void login() {
        String email = emailField.getText();
        String password = new String(passwordField.getPassword());
        
        // For testing purposes, add some demo users if they don't exist
        addDemoUsers();
        
        User authenticatedUser = authService.login(email, password);
        if (authenticatedUser != null) {
            JOptionPane.showMessageDialog(LoginFrame.this, 
                    "Giriş başarılı! Hoş geldiniz, " + authenticatedUser.getFullName(), 
                    "Başarılı", 
                    JOptionPane.INFORMATION_MESSAGE);
            openMainApplication(authenticatedUser);
        } else {
            JOptionPane.showMessageDialog(LoginFrame.this, 
                    "Geçersiz email veya şifre!", 
                    "Hata", 
                    JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /**
     * Adds demo users to the authentication service for testing.
     */
    private void addDemoUsers() {
        // Add demo users for testing
        if (authService instanceof InMemoryAuthenticationService) {
            InMemoryAuthenticationService inMemoryService = (InMemoryAuthenticationService) authService;
            
            // Check if users already exist
            if (inMemoryService.getUserByEmail("patient@example.com") == null) {
                User patient = new User("1", "Ahmet", "Yılmaz", "patient@example.com", "password", User.UserRole.PATIENT);
                inMemoryService.registerUser(patient);
            }
            
            if (inMemoryService.getUserByEmail("physio@example.com") == null) {
                User physio = new User("2", "Ayşe", "Demir", "physio@example.com", "password", User.UserRole.PHYSIOTHERAPIST);
                inMemoryService.registerUser(physio);
            }
            
            if (inMemoryService.getUserByEmail("admin@example.com") == null) {
                User admin = new User("3", "Mehmet", "Kaya", "admin@example.com", "password", User.UserRole.ADMIN);
                inMemoryService.registerUser(admin);
            }
        }
    }
    
    private void openMainApplication(User user) {
        MainApplicationFrame mainFrame = new MainApplicationFrame(user);
        mainFrame.setVisible(true);
        dispose();
    }
    
    private void openRegistrationForm() {
        RegistrationFrame registrationFrame = new RegistrationFrame(authService);
        registrationFrame.setVisible(true);
    }
} 