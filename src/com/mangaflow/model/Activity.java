package com.mangaflow.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Serializable domain entity representing a single audit-log entry with its
 * actor, event type, optional project and stage, and human-readable message.
 */
public class Activity implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private LocalDateTime timestamp;
    private String actorUsername;
    private String actorName;
    private ActivityType type;
    private String projectId;
    private String projectTitle;
    private StageType stage;
    private String message;

    public Activity() {
    }

    public Activity(String id, LocalDateTime timestamp, String actorUsername, String actorName,
                    ActivityType type, String projectId, String projectTitle, StageType stage,
                    String message) {
        this.id = id;
        this.timestamp = timestamp;
        this.actorUsername = actorUsername;
        this.actorName = actorName;
        this.type = type;
        this.projectId = projectId;
        this.projectTitle = projectTitle;
        this.stage = stage;
        this.message = message;
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getActorUsername() {
        return actorUsername;
    }

    public String getActorName() {
        return actorName;
    }

    public ActivityType getType() {
        return type;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public StageType getStage() {
        return stage;
    }

    public String getMessage() {
        return message;
    }
}
