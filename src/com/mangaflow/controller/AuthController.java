package com.mangaflow.controller;

import com.mangaflow.model.User;
import com.mangaflow.service.ValidationException;

/**
 * Handles sign-in and sign-out requests, delegating credential checks to
 * {@link com.mangaflow.service.UserService} and tracking the session user.
 */
public class AuthController {
    private final AppContext context;

    public AuthController(AppContext context) {
        this.context = context;
    }

    public User login(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("username", "Username is required.");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("password", "Password is required.");
        }
        User user = context.getUserService().authenticate(username, password)
                .orElseThrow(() -> new ValidationException("login",
                        "Invalid username or password. Check login-details.txt if you need a demo account."));
        context.setCurrentUser(user);
        return user;
    }

    public void logout() {
        context.setCurrentUser(null);
    }
}
