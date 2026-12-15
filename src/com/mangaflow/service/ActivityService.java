package com.mangaflow.service;

import com.mangaflow.model.Activity;
import com.mangaflow.model.ActivityType;
import com.mangaflow.model.AppData;
import com.mangaflow.model.Project;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;

import java.time.LocalDateTime;
import java.util.LinkedList;

/**
 * Appends audit events to the shared activity log and trims the oldest
 * entries once the log exceeds its fixed capacity.
 */
public class ActivityService {
    private static final int MAX_ACTIVITIES = 500;

    private final AppData data;

    public ActivityService(AppData data) {
        this.data = data;
    }

    public void log(User actor, ActivityType type, Project project, StageType stage, String message) {
        String actorUsername = actor == null ? "system" : actor.getUsername();
        String actorName = actor == null ? "System" : actor.getFullName();
        Activity activity = new Activity(
                data.nextActivityId(),
                LocalDateTime.now(),
                actorUsername,
                actorName,
                type,
                project == null ? null : project.getId(),
                project == null ? null : project.getTitle(),
                stage,
                message
        );
        data.getActivityLog().add(activity);
        trim();
    }

    public void logAt(User actor, ActivityType type, Project project, StageType stage,
                      String message, LocalDateTime timestamp, String id) {
        String actorUsername = actor == null ? "system" : actor.getUsername();
        String actorName = actor == null ? "System" : actor.getFullName();
        data.getActivityLog().add(new Activity(
                id,
                timestamp,
                actorUsername,
                actorName,
                type,
                project == null ? null : project.getId(),
                project == null ? null : project.getTitle(),
                stage,
                message
        ));
        trim();
    }

    private void trim() {
        LinkedList<Activity> log = data.getActivityLog();
        while (log.size() > MAX_ACTIVITIES) {
            log.removeFirst();
        }
    }
}
