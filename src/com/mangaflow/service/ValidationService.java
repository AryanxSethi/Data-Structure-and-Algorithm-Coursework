package com.mangaflow.service;

import com.mangaflow.model.AppData;
import com.mangaflow.model.Project;
import com.mangaflow.model.ProjectDraft;
import com.mangaflow.model.Role;
import com.mangaflow.model.User;

import java.net.URI;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Applies the application's input constraints for user accounts, passwords
 * and project details, collecting all field errors before throwing.
 */
public class ValidationService {
    private final AppData data;

    public ValidationService(AppData data) {
        this.data = data;
    }

    public void validateNewUser(String fullName, String username, String password,
                                String confirmPassword, Role role) {
        Map<String, String> errors = new LinkedHashMap<>();
        validateFullName(fullName, errors);
        validateUsername(username, null, errors);
        validatePassword(password, confirmPassword, errors);
        if (role == null) {
            errors.put("role", "Select a role.");
        } else if (role == Role.ADMIN) {
            errors.put("role", "Administrator accounts cannot be created from this screen.");
        }
        throwIfErrors(errors);
    }

    public void validateUserProfile(User existing, String fullName, Role role) {
        Map<String, String> errors = new LinkedHashMap<>();
        validateFullName(fullName, errors);
        if (role == null) {
            errors.put("role", "Select a role.");
        } else if (role == Role.ADMIN) {
            errors.put("role", "Administrator accounts cannot be edited here.");
        }
        throwIfErrors(errors);
    }

    public void validatePassword(String password, String confirmPassword) {
        Map<String, String> errors = new LinkedHashMap<>();
        validatePassword(password, confirmPassword, errors);
        throwIfErrors(errors);
    }

    public void validateUsername(String username, String editingUsername) {
        Map<String, String> errors = new LinkedHashMap<>();
        validateUsername(username, editingUsername, errors);
        throwIfErrors(errors);
    }

    /**
     * Validates project input: a unique 3-100 character title, 1-5000 pages,
     * a deadline between 2000 and five years ahead, http(s) URLs with a host,
     * and notes of at most 2000 characters.
     */
    public void validateProject(ProjectDraft draft, String editingProjectId) {
        Map<String, String> errors = new LinkedHashMap<>();
        String title = safeTrim(draft.title());
        if (title.isEmpty()) {
            errors.put("title", "Project title is required.");
        } else if (title.length() < 3) {
            errors.put("title", "Project title must be at least 3 characters.");
        } else if (title.length() > 100) {
            errors.put("title", "Project title cannot exceed 100 characters.");
        } else {
            boolean duplicate = data.getProjects().stream()
                    .filter(project -> editingProjectId == null
                            || !project.getId().equals(editingProjectId))
                    .anyMatch(project -> project.getTitle().equalsIgnoreCase(title));
            if (duplicate) {
                errors.put("title", "A project with this title already exists.");
            }
        }

        if (draft.description() != null && draft.description().length() > 2000) {
            errors.put("description", "Description cannot exceed 2000 characters.");
        }

        if (draft.pageCount() <= 0) {
            errors.put("pageCount", "Page count must be greater than zero.");
        } else if (draft.pageCount() > 5000) {
            errors.put("pageCount", "Page count looks unreasonable (maximum 5000).");
        }

        LocalDate deadline = draft.deadline();
        if (deadline == null) {
            errors.put("deadline", "Deadline is required.");
        } else if (deadline.isBefore(LocalDate.of(2000, 1, 1))) {
            errors.put("deadline", "Deadline must be later than 2000-01-01.");
        } else if (deadline.isAfter(LocalDate.now().plusYears(5))) {
            errors.put("deadline", "Deadline must be within the next 5 years.");
        }

        validateUrl("sharedDriveUrl", draft.sharedDriveUrl(), true, errors);
        validateUrl("rawPagesUrl", draft.rawPagesUrl(), true, errors);
        validateUrl("cleanedPagesUrl", draft.cleanedPagesUrl(), false, errors);
        validateUrl("translatedPagesUrl", draft.translatedPagesUrl(), false, errors);

        if (draft.qcNote() != null && draft.qcNote().length() > 2000) {
            errors.put("qcNote", "Quality check note cannot exceed 2000 characters.");
        }
        if (draft.additionalNotes() != null && draft.additionalNotes().length() > 2000) {
            errors.put("additionalNotes", "Additional notes cannot exceed 2000 characters.");
        }
        throwIfErrors(errors);
    }

    public boolean userHasActiveAssignments(String username) {
        return data.getProjects().stream()
                .flatMap(project -> project.getStages().stream())
                .anyMatch(stage -> stage.getAssigneeUsernames().contains(username)
                        && stage.getStatus() != com.mangaflow.model.StageStatus.COMPLETED);
    }

    public int countActiveAssignments(String username) {
        int count = 0;
        for (Project project : data.getProjects()) {
            for (var stage : project.getStages()) {
                if (stage.getAssigneeUsernames().contains(username)
                        && stage.getStatus() != com.mangaflow.model.StageStatus.COMPLETED) {
                    count++;
                }
            }
        }
        return count;
    }

    private void validateFullName(String fullName, Map<String, String> errors) {
        String value = safeTrim(fullName);
        if (value.isEmpty()) {
            errors.put("fullName", "Full name is required.");
        } else if (value.length() < 2) {
            errors.put("fullName", "Full name must be at least 2 characters.");
        } else if (value.length() > 60) {
            errors.put("fullName", "Full name cannot exceed 60 characters.");
        }
    }

    /**
     * Requires 3-20 letters, digits or underscores and a username that is
     * unique ignoring case; the edited user is excluded from the duplicate
     * check.
     */
    private void validateUsername(String username, String editingUsername, Map<String, String> errors) {
        String value = safeTrim(username);
        if (value.isEmpty()) {
            errors.put("username", "Username is required.");
        } else if (!value.matches("^[A-Za-z0-9_]{3,20}$")) {
            errors.put("username", "Use 3-20 letters, numbers or underscores.");
        } else {
            boolean duplicate = data.getUsers().stream()
                    .filter(user -> editingUsername == null
                            || !user.getUsername().equalsIgnoreCase(editingUsername))
                    .anyMatch(user -> user.getUsername().equalsIgnoreCase(value));
            if (duplicate) {
                errors.put("username", "That username is already taken.");
            }
        }
    }

    /**
     * Requires 6-64 characters, forbids the pipe character and line breaks
     * used by the credential export format, and checks confirmation matches.
     */
    private void validatePassword(String password, String confirmPassword, Map<String, String> errors) {
        if (password == null || password.isEmpty()) {
            errors.put("password", "Password is required.");
        } else if (password.length() < 6) {
            errors.put("password", "Password must be at least 6 characters.");
        } else if (password.length() > 64) {
            errors.put("password", "Password cannot exceed 64 characters.");
        } else if (password.contains("|") || password.contains("\n") || password.contains("\r")) {
            errors.put("password", "Password cannot contain the | character or line breaks.");
        }
        if (confirmPassword != null && !password.equals(confirmPassword)) {
            errors.put("confirmPassword", "Passwords do not match.");
        }
    }

    /**
     * Accepts at most 500 characters and requires an absolute http or https
     * URL with a host; empty values fail only when the field is required.
     */
    private void validateUrl(String field, String value, boolean required,
                             Map<String, String> errors) {
        String url = safeTrim(value);
        if (url.isEmpty()) {
            if (required) {
                errors.put(field, "This link is required.");
            }
            return;
        }
        if (url.length() > 500) {
            errors.put(field, "Link cannot exceed 500 characters.");
            return;
        }
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (scheme == null
                    || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null) {
                errors.put(field, "Enter a valid http:// or https:// link.");
            }
        } catch (Exception e) {
            errors.put(field, "Enter a valid http:// or https:// link.");
        }
    }

    private void throwIfErrors(Map<String, String> errors) {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
