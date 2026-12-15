package com.mangaflow.service;

import com.mangaflow.model.ActivityType;
import com.mangaflow.model.AppData;
import com.mangaflow.model.Role;
import com.mangaflow.model.User;
import com.mangaflow.util.PasswordUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Manages user accounts: authentication, creation, profile and password
 * changes, and deletion, all guarded by validation rules.
 */
public class UserService {
    private final AppData data;
    private final ActivityService activity;
    private final ValidationService validation;

    public UserService(AppData data, ActivityService activity, ValidationService validation) {
        this.data = data;
        this.activity = activity;
        this.validation = validation;
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(data.getUsers());
    }

    public List<User> getGeneralUsers() {
        List<User> result = new ArrayList<>();
        for (User user : data.getUsers()) {
            if (!user.isAdmin()) {
                result.add(user);
            }
        }
        result.sort(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public List<User> getUsersByRole(Role role) {
        List<User> result = new ArrayList<>();
        for (User user : data.getUsers()) {
            if (!user.isAdmin() && user.getRole() == role) {
                result.add(user);
            }
        }
        result.sort(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public Optional<User> findUser(String username) {
        return data.findUser(username);
    }

    public Optional<User> authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            return Optional.empty();
        }
        return data.findUser(username.trim())
                .filter(user -> PasswordUtil.verify(password, user.getSalt(), user.getPasswordHash()));
    }

    public User createUser(User actor, String fullName, String username, String password,
                           String confirmPassword, Role role) {
        validation.validateNewUser(fullName, username, password, confirmPassword, role);
        String salt = PasswordUtil.newSalt();
        User user = new User(
                data.nextUserId(),
                fullName.trim(),
                username.trim(),
                role,
                salt,
                PasswordUtil.hash(password, salt),
                LocalDateTime.now()
        );
        data.getUsers().add(user);
        activity.log(actor, ActivityType.USER_CREATED, null, null,
                "Created " + role.getDisplayName() + " account @" + user.getUsername()
                        + " for " + user.getFullName() + ".");
        return user;
    }

    public void updateProfile(User actor, User target, String fullName, Role role) {
        if (target.isAdmin()) {
            throw new ValidationException("username", "The administrator account cannot be edited.");
        }
        validation.validateUserProfile(target, fullName, role);
        if (target.getRole() != role && validation.userHasActiveAssignments(target.getUsername())) {
            throw new ValidationException("role",
                    "This user has active assignments. Reassign or complete them before changing the role.");
        }
        target.setFullName(fullName.trim());
        target.setRole(role);
        activity.log(actor, ActivityType.USER_UPDATED, null, null,
                "Updated account @" + target.getUsername() + " (" + target.getFullName()
                        + ", " + role.getDisplayName() + ").");
    }

    public void updateUser(User actor, User target, String fullName, Role role,
                           String newPassword, String confirmPassword) {
        if (target.isAdmin()) {
            throw new ValidationException("username", "The administrator account cannot be edited.");
        }
        validation.validateUserProfile(target, fullName, role);
        boolean passwordChanged = newPassword != null && !newPassword.isBlank();
        if (passwordChanged) {
            validation.validatePassword(newPassword, confirmPassword);
        }
        if (target.getRole() != role && validation.userHasActiveAssignments(target.getUsername())) {
            throw new ValidationException("role",
                    "This user has active assignments. Reassign or complete them before changing the role.");
        }
        target.setFullName(fullName.trim());
        target.setRole(role);
        if (passwordChanged) {
            String salt = PasswordUtil.newSalt();
            target.setPasswordCredentials(salt, PasswordUtil.hash(newPassword, salt));
            activity.log(actor, ActivityType.PASSWORD_RESET, null, null,
                    "Reset the password for @" + target.getUsername() + ".");
        }
        activity.log(actor, ActivityType.USER_UPDATED, null, null,
                "Updated account @" + target.getUsername() + " (" + target.getFullName()
                        + ", " + role.getDisplayName() + ").");
    }

    public void resetPassword(User actor, User target, String password, String confirmPassword) {
        validation.validatePassword(password, confirmPassword);
        String salt = PasswordUtil.newSalt();
        target.setPasswordCredentials(salt, PasswordUtil.hash(password, salt));
        activity.log(actor, ActivityType.PASSWORD_RESET, null, null,
                "Reset the password for @" + target.getUsername() + ".");
    }

    public void deleteUser(User actor, User target) {
        if (target.isAdmin()) {
            throw new ValidationException("username", "The administrator account cannot be deleted.");
        }
        if (validation.userHasActiveAssignments(target.getUsername())) {
            throw new ValidationException("username",
                    "This user has active assignments and cannot be deleted.");
        }
        String name = target.getFullName();
        String username = target.getUsername();
        data.getUsers().remove(target);
        activity.log(actor, ActivityType.USER_DELETED, null, null,
                "Deleted account @" + username + " (" + name + ").");
    }
}
