package com.phyvision.model;

/**
 * Sistemdeki bir kullanıcıyı temsil eder.
 */
public class User {
    public enum UserRole {
        PATIENT,
        PHYSIOTHERAPIST,
        ADMIN
    }
    
    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private UserRole role;
    
    /**
     * Yeni bir kullanıcı oluşturur.
     *
     * @param id Kullanıcı kimliği
     * @param firstName İsim
     * @param lastName Soyisim
     * @param email E-posta adresi
     * @param password Şifre
     * @param role Kullanıcı rolü
     */
    public User(String id, String firstName, String lastName, String email, String password, UserRole role) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.password = password;
        this.role = role;
    }
    
    /**
     * Kullanıcı kimliğini alır.
     *
     * @return Kullanıcı kimliği
     */
    public String getId() {
        return id;
    }
    
    /**
     * Kullanıcı kimliğini ayarlar.
     *
     * @param id Kullanıcı kimliği
     */
    public void setId(String id) {
        this.id = id;
    }
    
    /**
     * İsmi alır.
     *
     * @return İsim
     */
    public String getFirstName() {
        return firstName;
    }
    
    /**
     * İsmi ayarlar.
     *
     * @param firstName İsim
     */
    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }
    
    /**
     * Soyismi alır.
     *
     * @return Soyisim
     */
    public String getLastName() {
        return lastName;
    }
    
    /**
     * Soyismi ayarlar.
     *
     * @param lastName Soyisim
     */
    public void setLastName(String lastName) {
        this.lastName = lastName;
    }
    
    /**
     * Tam adı alır (isim + soyisim).
     *
     * @return Tam ad
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }
    
    /**
     * E-posta adresini alır.
     *
     * @return E-posta adresi
     */
    public String getEmail() {
        return email;
    }
    
    /**
     * E-posta adresini ayarlar.
     *
     * @param email E-posta adresi
     */
    public void setEmail(String email) {
        this.email = email;
    }
    
    /**
     * Şifreyi alır.
     *
     * @return Şifre
     */
    public String getPassword() {
        return password;
    }
    
    /**
     * Şifreyi ayarlar.
     *
     * @param password Şifre
     */
    public void setPassword(String password) {
        this.password = password;
    }
    
    /**
     * Kullanıcı rolünü alır.
     *
     * @return Kullanıcı rolü
     */
    public UserRole getRole() {
        return role;
    }
    
    /**
     * Kullanıcı rolünü ayarlar.
     *
     * @param role Kullanıcı rolü
     */
    public void setRole(UserRole role) {
        this.role = role;
    }
    
    @Override
    public String toString() {
        return String.format("%s %s (%s)", firstName, lastName, role);
    }
} 