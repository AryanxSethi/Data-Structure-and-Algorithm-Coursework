package com.mangaflow.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Serializable domain entity for a user account, storing profile details,
 * workflow role and salted password credentials.
 */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String fullName;
    private String username;
    private Role role;
    private String salt;
    private String passwordHash;
    private LocalDateTime createdAt;

    public User() {
    }

    public User(String id, String fullName, String username, Role role,
                String salt, String passwordHash, LocalDateTime createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.role = role;
        this.salt = salt;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getSalt() {
        return salt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordCredentials(String salt, String passwordHash) {
        this.salt = salt;
        this.passwordHash = passwordHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public String getInitials() {
        if (fullName != null && !fullName.isBlank()) {
            String[] parts = fullName.trim().split("\\s+");
            if (parts.length == 1) {
                return parts[0].substring(0, 1).toUpperCase();
            }
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
        }
        if (username == null || username.isBlank()) {
            return "?";
        }
        return username.substring(0, 1).toUpperCase();
    }

    @Override
    public String toString() {
        return fullName == null || fullName.isBlank() ? username : fullName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User)) {
            return false;
        }
        User user = (User) o;
        return Objects.equals(id, user.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
