package com.phyvision.service.impl;

import com.phyvision.model.User;
import com.phyvision.service.AuthenticationService;

import java.util.HashMap;
import java.util.Map;

/**
 * In-memory implementation of the authentication service.
 * This is for demonstration purposes only and should not be used in production.
 */
public class InMemoryAuthenticationService implements AuthenticationService {
    private final Map<String, User> usersByEmail;
    
    /**
     * Creates a new in-memory authentication service.
     */
    public InMemoryAuthenticationService() {
        usersByEmail = new HashMap<>();
    }
    
    @Override
    public User login(String email, String password) {
        User user = usersByEmail.get(email);
        if (user != null && user.getPassword().equals(password)) {
            return user;
        }
        return null;
    }
    
    @Override
    public boolean registerUser(User user) {
        if (user == null || user.getEmail() == null || user.getEmail().isEmpty()) {
            return false;
        }
        
        if (usersByEmail.containsKey(user.getEmail())) {
            return false; // User already exists
        }
        
        usersByEmail.put(user.getEmail(), user);
        return true;
    }
    
    @Override
    public boolean requestPasswordReset(String email) {
        return usersByEmail.containsKey(email);
    }
    
    /**
     * Gets a user by email address.
     *
     * @param email The email address
     * @return The user, or null if not found
     */
    public User getUserByEmail(String email) {
        return usersByEmail.get(email);
    }
} 