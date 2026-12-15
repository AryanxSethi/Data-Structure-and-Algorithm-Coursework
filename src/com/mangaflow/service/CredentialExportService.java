package com.mangaflow.service;

import com.mangaflow.model.Role;
import com.mangaflow.model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Maintains the plain-text demo credential export, remembering known
 * passwords and rewriting the sorted login-details file.
 */
public class CredentialExportService {
    public static final String NOT_RECORDED = "(not recorded - reset required)";

    private final Path exportPath;
    private final Map<String, String> plaintextPasswords = new LinkedHashMap<>();

    public CredentialExportService(Path exportPath) {
        this.exportPath = exportPath;
    }

    public Path getExportPath() {
        return exportPath;
    }

    public void loadExisting() {
        if (!Files.exists(exportPath)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(exportPath, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line == null || line.isBlank() || !line.contains("|")) {
                    continue;
                }
                String[] parts = line.split("\\s*\\|\\s*", -1);
                if (parts.length < 4) {
                    continue;
                }
                try {
                    Role.valueOf(parts[0].trim());
                } catch (IllegalArgumentException e) {
                    continue;
                }
                String username = parts[1].trim();
                String password = parts[2].trim();
                if (!username.isEmpty() && !NOT_RECORDED.equals(password)) {
                    plaintextPasswords.put(username, password);
                }
            }
        } catch (IOException e) {
            throw new PersistenceService.DataAccessException(
                    "Could not read login-details.txt: " + e.getMessage(), e);
        }
    }

    public void fillMissing(Map<String, String> knownPasswords) {
        knownPasswords.forEach(plaintextPasswords::putIfAbsent);
    }

    public void recordPassword(String username, String password) {
        if (username != null && password != null && !password.isBlank()) {
            plaintextPasswords.put(username, password);
        }
    }

    public void removeUser(String username) {
        plaintextPasswords.remove(username);
    }

    public void export(List<User> users) {
        try {
            Path parent = exportPath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<User> sorted = new ArrayList<>(users);
            sorted.sort(Comparator
                    .comparing((User user) -> user.getRole().ordinal())
                    .thenComparing(User::getFullName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(User::getUsername, String.CASE_INSENSITIVE_ORDER));

            StringBuilder writer = new StringBuilder();
            writer.append("MangaFlow - Login Details").append(System.lineSeparator());
            writer.append("Generated: ")
                    .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                    .append(System.lineSeparator());
            writer.append("WARNING: Test/demo credentials only. Do not commit or share this file publicly.")
                    .append(System.lineSeparator());
            writer.append("Format: ROLE | USERNAME | PASSWORD | FULL NAME").append(System.lineSeparator());
            writer.append("--------------------------------------------------------------")
                    .append(System.lineSeparator());
            for (User user : sorted) {
                String password = Optional.ofNullable(plaintextPasswords.get(user.getUsername()))
                        .orElse(NOT_RECORDED);
                writer.append(user.getRole().name()).append(" | ")
                        .append(user.getUsername()).append(" | ")
                        .append(password).append(" | ")
                        .append(user.getFullName())
                        .append(System.lineSeparator());
            }
            Files.writeString(exportPath, writer.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenceService.DataAccessException(
                    "Could not write login-details.txt: " + e.getMessage(), e);
        }
    }
}
