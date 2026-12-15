package com.mangaflow.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

/**
 * Serializable root aggregate holding all users, projects and audit entries,
 * plus the ID sequences used to generate new entity identifiers.
 */
public class AppData implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<User> users = new ArrayList<>();
    private List<Project> projects = new ArrayList<>();
    private LinkedList<Activity> activityLog = new LinkedList<>();
    private long nextUserSequence = 1;
    private long nextProjectSequence = 1;
    private long nextActivitySequence = 1;

    public List<User> getUsers() {
        return users;
    }

    public List<Project> getProjects() {
        return projects;
    }

    public LinkedList<Activity> getActivityLog() {
        return activityLog;
    }

    public Optional<User> findUser(String username) {
        if (username == null) {
            return Optional.empty();
        }
        return users.stream()
                .filter(user -> user.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }

    public Optional<Project> findProject(String projectId) {
        if (projectId == null) {
            return Optional.empty();
        }
        return projects.stream()
                .filter(project -> project.getId().equals(projectId))
                .findFirst();
    }

    public String nextUserId() {
        return String.format("USR-%03d", nextUserSequence++);
    }

    public String nextProjectId() {
        return String.format("PRJ-%03d", nextProjectSequence++);
    }

    public String nextActivityId() {
        return String.format("ACT-%05d", nextActivitySequence++);
    }

    public long getNextUserSequence() {
        return nextUserSequence;
    }

    public long getNextProjectSequence() {
        return nextProjectSequence;
    }

    public long getNextActivitySequence() {
        return nextActivitySequence;
    }
}
