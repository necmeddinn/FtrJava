package com.phyvision.service;

import com.phyvision.model.User;

/**
 * Interface for authentication services.
 */
public interface AuthenticationService {
    /**
     * Authenticates a user with email and password.
     *
     * @param email The email address
     * @param password The password
     * @return The authenticated user, or null if authentication failed
     */
    User login(String email, String password);
    
    /**
     * Registers a new user.
     *
     * @param user The user to register
     * @return true if registration was successful, false otherwise
     */
    boolean registerUser(User user);
    
    /**
     * Requests a password reset for a user.
     *
     * @param email The email address of the user
     * @return true if the request was successful, false otherwise
     */
    boolean requestPasswordReset(String email);
} 