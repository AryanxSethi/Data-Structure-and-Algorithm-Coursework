package com.mangaflow.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Serializable domain entity tracking one workflow stage's status, assignees,
 * per-user submissions, admin timestamp and stage note.
 */
public class StageState implements Serializable {
    private static final long serialVersionUID = 1L;

    private StageType type;
    private StageStatus status = StageStatus.LOCKED;
    private List<String> assigneeUsernames = new ArrayList<>();
    private Map<String, LocalDateTime> userDoneAt = new LinkedHashMap<>();
    private LocalDateTime adminDoneAt;
    private String note = "";
    private LocalDateTime updatedAt = LocalDateTime.now();

    public StageState() {
    }

    public StageState(StageType type) {
        this.type = type;
        this.updatedAt = LocalDateTime.now();
    }

    public StageType getType() {
        return type;
    }

    public StageStatus getStatus() {
        return status;
    }

    public void setStatus(StageStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public List<String> getAssigneeUsernames() {
        return assigneeUsernames;
    }

    public void setAssigneeUsernames(List<String> usernames) {
        this.assigneeUsernames = new ArrayList<>(usernames);
        this.updatedAt = LocalDateTime.now();
    }

    public int getDoneCount() {
        int done = 0;
        for (String username : assigneeUsernames) {
            if (userDoneAt.containsKey(username)) {
                done++;
            }
        }
        return done;
    }

    public boolean areAllUsersDone() {
        if (assigneeUsernames.isEmpty()) {
            return false;
        }
        for (String username : assigneeUsernames) {
            if (!userDoneAt.containsKey(username)) {
                return false;
            }
        }
        return true;
    }

    public boolean isUserDone(String username) {
        return userDoneAt.containsKey(username);
    }

    public LocalDateTime getUserDoneTime(String username) {
        return userDoneAt.get(username);
    }

    public Map<String, LocalDateTime> getUserDoneAt() {
        return userDoneAt;
    }

    public void markUserDone(String username, LocalDateTime time) {
        userDoneAt.put(username, time);
        this.updatedAt = time;
    }

    public void undoUserDone(String username) {
        userDoneAt.remove(username);
        this.updatedAt = LocalDateTime.now();
    }

    public void clearUserTicks() {
        userDoneAt.clear();
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getLatestUserDoneAt() {
        LocalDateTime latest = null;
        for (String username : assigneeUsernames) {
            LocalDateTime time = userDoneAt.get(username);
            if (time != null && (latest == null || time.isAfter(latest))) {
                latest = time;
            }
        }
        return latest;
    }

    public LocalDateTime getAdminDoneAt() {
        return adminDoneAt;
    }

    public void setAdminDoneAt(LocalDateTime adminDoneAt) {
        this.adminDoneAt = adminDoneAt;
        this.updatedAt = LocalDateTime.now();
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note == null ? "" : note;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
