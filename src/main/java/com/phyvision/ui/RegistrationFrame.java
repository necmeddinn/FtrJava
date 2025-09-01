package com.phyvision.ui;

import com.phyvision.model.User;
import com.phyvision.service.AuthenticationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Frame for user registration.
 */
public class RegistrationFrame extends JFrame {
    private final AuthenticationService authService;
    private JTextField firstNameField;
    private JTextField lastNameField;
    private JTextField emailField;
    private JPasswordField passwordField;
    private JPasswordField confirmPasswordField;
    private JComboBox<String> roleComboBox;
    
    /**
     * Creates a new registration frame.
     *
     * @param authService The authentication service
     */
    public RegistrationFrame(AuthenticationService authService) {
        this.authService = authService;
        initializeUI();
    }
    
    /**
     * Initializes the UI components.
     */
    private void initializeUI() {
        // Set frame properties
        setTitle("PhyVision - Kayıt Ol");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(500, 500);
        setLocationRelativeTo(null);
        setResizable(false);
        
        // Create main panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        // Create header panel
        JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JLabel titleLabel = new JLabel("Yeni Hesap Oluştur");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(new Color(138, 116, 185));
        headerPanel.add(titleLabel);
        
        // Create form panel
        JPanel formPanel = new JPanel(new GridLayout(6, 2, 10, 20));
        formPanel.setBorder(new EmptyBorder(20, 0, 20, 0));
        
        // First name
        JLabel firstNameLabel = new JLabel("Ad:");
        firstNameField = new JTextField();
        formPanel.add(firstNameLabel);
        formPanel.add(firstNameField);
        
        // Last name
        JLabel lastNameLabel = new JLabel("Soyad:");
        lastNameField = new JTextField();
        formPanel.add(lastNameLabel);
        formPanel.add(lastNameField);
        
        // Email
        JLabel emailLabel = new JLabel("Email:");
        emailField = new JTextField();
        formPanel.add(emailLabel);
        formPanel.add(emailField);
        
        // Password
        JLabel passwordLabel = new JLabel("Şifre:");
        passwordField = new JPasswordField();
        formPanel.add(passwordLabel);
        formPanel.add(passwordField);
        
        // Confirm password
        JLabel confirmPasswordLabel = new JLabel("Şifre (Tekrar):");
        confirmPasswordField = new JPasswordField();
        formPanel.add(confirmPasswordLabel);
        formPanel.add(confirmPasswordField);
        
        // Role
        JLabel roleLabel = new JLabel("Kullanıcı Tipi:");
        String[] roles = {"Hasta", "Fizyoterapist"};
        roleComboBox = new JComboBox<>(roles);
        formPanel.add(roleLabel);
        formPanel.add(roleComboBox);
        
        // Create button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancelButton = new JButton("İptal");
        cancelButton.setFont(new Font("Arial", Font.PLAIN, 14));
        cancelButton.setFocusPainted(false);
        cancelButton.setBackground(new Color(200, 200, 200));
        cancelButton.setForeground(Color.BLACK);
        cancelButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(180, 180, 180), 1, true),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        cancelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
        
        JButton registerButton = new JButton("Kayıt Ol");
        registerButton.setFont(new Font("Arial", Font.PLAIN, 14));
        registerButton.setFocusPainted(false);
        registerButton.setBackground(new Color(138, 116, 185));
        registerButton.setForeground(Color.WHITE);
        registerButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(118, 96, 165), 1, true),
            BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        registerButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                register();
            }
        });
        
        buttonPanel.add(cancelButton);
        buttonPanel.add(registerButton);
        
        // Add panels to main panel
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        
        // Set content pane
        setContentPane(mainPanel);
        
        // Set default button
        getRootPane().setDefaultButton(registerButton);
    }
    
    /**
     * Handles the registration action.
     */
    private void register() {
        // Get input values
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        int roleIndex = roleComboBox.getSelectedIndex();
        
        // Validate input
        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Lütfen tüm alanları doldurun.",
                    "Kayıt Hatası",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (!password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this,
                    "Şifreler eşleşmiyor.",
                    "Kayıt Hatası",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Create user object
        User.UserRole role = roleIndex == 0 ? User.UserRole.PATIENT : User.UserRole.PHYSIOTHERAPIST;
        User user = new User("", firstName, lastName, email, password, role);
        
        // Register user
        boolean registered = authService.registerUser(user);
        
        if (registered) {
            JOptionPane.showMessageDialog(this,
                    "Kayıt başarılı! Giriş yapabilirsiniz.",
                    "Kayıt Başarılı",
                    JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Bu email adresi zaten kullanılıyor.",
                    "Kayıt Hatası",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
} 