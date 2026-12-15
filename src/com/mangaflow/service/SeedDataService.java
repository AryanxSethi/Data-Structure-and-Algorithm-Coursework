package com.mangaflow.service;

import com.mangaflow.model.Activity;
import com.mangaflow.model.ActivityType;
import com.mangaflow.model.AppData;
import com.mangaflow.model.Project;
import com.mangaflow.model.Role;
import com.mangaflow.model.StageState;
import com.mangaflow.model.StageStatus;
import com.mangaflow.model.StageType;
import com.mangaflow.model.User;
import com.mangaflow.util.PasswordUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds the demo dataset of users, projects and activity used on first launch
 * and by the automated test fixtures.
 */
public final class SeedDataService {
    private SeedDataService() {
    }

    public static Map<String, String> defaultDemoPasswords() {
        Map<String, String> passwords = new LinkedHashMap<>();
        passwords.put("admin", "admin123");
        passwords.put("clean1", "clean123");
        passwords.put("clean2", "clean123");
        passwords.put("trans1", "trans123");
        passwords.put("qc1", "qc123");
        passwords.put("qc2", "qc123");
        return passwords;
    }

    public static AppData createSeedData() {
        AppData data = new AppData();
        LocalDateTime now = LocalDateTime.now().withNano(0);
        LocalDate today = LocalDate.now();

        User admin = addUser(data, "System Administrator", "admin", "admin123", Role.ADMIN,
                now.minusDays(45));
        User clean1 = addUser(data, "Alice Chen", "clean1", "clean123", Role.CLEANER,
                now.minusDays(30));
        User clean2 = addUser(data, "Ben Carter", "clean2", "clean123", Role.CLEANER,
                now.minusDays(28));
        User trans1 = addUser(data, "Chloe Tran", "trans1", "trans123", Role.TRANSLATOR,
                now.minusDays(26));
        User qc1 = addUser(data, "Dana Kim", "qc1", "qc123", Role.QC, now.minusDays(24));
        User qc2 = addUser(data, "Eli Park", "qc2", "qc123", Role.QC, now.minusDays(22));

        Project blueSky = createProject(data, admin,
                "Blue Sky Chapter 12",
                "A school-life chapter with several damaged rooftops and speed lines that need redrawing.",
                "blue-sky", 24, today.plusDays(5), now.minusDays(2));
        assign(blueSky, StageType.REDRAW, clean1.getUsername(), clean2.getUsername());
        blueSky.getStage(StageType.REDRAW).setStatus(StageStatus.IN_PROGRESS);
        blueSky.getStage(StageType.REDRAW).markUserDone(clean1.getUsername(), now.minusHours(5));
        blueSky.getStage(StageType.REDRAW).setUpdatedAt(now.minusHours(5));

        Project nightfall = createProject(data, admin,
                "Nightfall Vol. 3",
                "Dark action volume with heavy screentone cleanup and missing page corners.",
                "nightfall", 30, today.plusDays(2), now.minusDays(3));
        completeStage(nightfall, StageType.REDRAW, now.minusDays(1).withHour(15),
                "Redraw completed by both cleaners.", clean1.getUsername(), clean2.getUsername());
        awaitAdmin(nightfall, StageType.QC_REDRAW, now.minusHours(2),
                "Cleaned pages checked. Minor page 14 tone notes added.", qc1.getUsername());

        Project sakura = createProject(data, admin,
                "Sakura Days Ch. 7",
                "Romance chapter with handwritten sound effects and small background text.",
                "sakura-days", 18, today.plusDays(7), now.minusDays(4));
        completeStage(sakura, StageType.REDRAW, now.minusDays(3).withHour(11),
                "Pages cleaned and approved.", clean1.getUsername(), clean2.getUsername());
        completeStage(sakura, StageType.QC_REDRAW, now.minusDays(2).withHour(16),
                "QC passed with no further redraw required.", qc1.getUsername());
        startStage(sakura, StageType.TRANSLATE, now.minusDays(2).withHour(17),
                trans1.getUsername());

        Project ironHeart = createProject(data, admin,
                "Iron Heart Ch. 21",
                "Fight chapter with dense impact frames and translated weapon labels.",
                "iron-heart", 22, today.minusDays(1), now.minusDays(5));
        completeStage(ironHeart, StageType.REDRAW, now.minusDays(4).withHour(10),
                "All impact frames cleaned.", clean1.getUsername(), clean2.getUsername());
        completeStage(ironHeart, StageType.QC_REDRAW, now.minusDays(3).withHour(14),
                "Redraw approved.", qc1.getUsername());
        completeStage(ironHeart, StageType.TRANSLATE, now.minusDays(2).withHour(18),
                "Translation complete.", trans1.getUsername());
        awaitAdmin(ironHeart, StageType.QC_TRANSLATE, now.minusHours(3),
                "Terminology checked; awaiting admin approval.", qc2.getUsername());

        Project starlight = createProject(data, admin,
                "Starlight Ch. 5",
                "Fantasy chapter ready for the final admin inspection.",
                "starlight", 16, today.plusDays(6), now.minusDays(6));
        completeStage(starlight, StageType.REDRAW, now.minusDays(5).withHour(9),
                "Cleanup complete.", clean1.getUsername(), clean2.getUsername());
        completeStage(starlight, StageType.QC_REDRAW, now.minusDays(4).withHour(13),
                "QC passed.", qc1.getUsername());
        completeStage(starlight, StageType.TRANSLATE, now.minusDays(3).withHour(15),
                "Translation complete.", trans1.getUsername());
        completeStage(starlight, StageType.QC_TRANSLATE, now.minusDays(2).withHour(11),
                "Translation QC passed.", qc2.getUsername());
        StageState finalStage = starlight.getStage(StageType.FINAL_ADMIN);
        finalStage.setStatus(StageStatus.IN_PROGRESS);
        finalStage.setUpdatedAt(now.minusDays(1).withHour(10));

        createProject(data, admin,
                "Moonlit Path Ch. 2",
                "New project awaiting a cleaner assignment.",
                "moonlit-path", 20, today.plusDays(10), now.minusDays(1));

        Project crimson = createProject(data, admin,
                "Crimson Sky Ch. 9",
                "Completed reference project showing the full production workflow.",
                "crimson-sky", 28, today.minusDays(20), now.minusDays(15));
        completeStage(crimson, StageType.REDRAW, now.minusDays(13).withHour(10),
                "Redraw and cleaning signed off.", clean1.getUsername(), clean2.getUsername());
        completeStage(crimson, StageType.QC_REDRAW, now.minusDays(12).withHour(12),
                "Redraw QC complete.", qc1.getUsername());
        completeStage(crimson, StageType.TRANSLATE, now.minusDays(10).withHour(16),
                "Translation complete.", trans1.getUsername());
        completeStage(crimson, StageType.QC_TRANSLATE, now.minusDays(9).withHour(14),
                "Translation QC complete.", qc2.getUsername());
        completeStage(crimson, StageType.FINAL_ADMIN, now.minusDays(8).withHour(17),
                "Final admin check passed. Project complete.");

        logSeed(data, now.minusDays(15), admin, ActivityType.PROJECT_CREATED, crimson, null,
                "Project 'Crimson Sky Ch. 9' created.");
        logSeed(data, now.minusDays(8), admin, ActivityType.FINAL_CHECK_COMPLETED, crimson,
                StageType.FINAL_ADMIN,
                "Admin completed the final check for 'Crimson Sky Ch. 9'.");
        logSeed(data, now.minusDays(6), admin, ActivityType.PROJECT_CREATED, starlight, null,
                "Project 'Starlight Ch. 5' created.");
        logSeed(data, now.minusDays(2).withHour(11), admin, ActivityType.ADMIN_APPROVED, starlight,
                StageType.QC_TRANSLATE,
                "Admin approved QC - Translation for 'Starlight Ch. 5'.");
        logSeed(data, now.minusDays(5), admin, ActivityType.PROJECT_CREATED, ironHeart, null,
                "Project 'Iron Heart Ch. 21' created.");
        logSeed(data, now.minusHours(3), qc2, ActivityType.USER_SUBMITTED, ironHeart,
                StageType.QC_TRANSLATE,
                "Eli Park submitted QC - Translation for 'Iron Heart Ch. 21'.");
        logSeed(data, now.minusDays(4), admin, ActivityType.PROJECT_CREATED, sakura, null,
                "Project 'Sakura Days Ch. 7' created.");
        logSeed(data, now.minusDays(2).withHour(17), trans1, ActivityType.ASSIGNEES_UPDATED, sakura,
                StageType.TRANSLATE,
                "Chloe Tran was assigned to Translate for 'Sakura Days Ch. 7'.");
        logSeed(data, now.minusDays(3), admin, ActivityType.PROJECT_CREATED, nightfall, null,
                "Project 'Nightfall Vol. 3' created.");
        logSeed(data, now.minusDays(1).withHour(15), admin, ActivityType.ADMIN_APPROVED, nightfall,
                StageType.REDRAW,
                "Admin approved Redraw / Cleaning for 'Nightfall Vol. 3'.");
        logSeed(data, now.minusHours(2), qc1, ActivityType.USER_SUBMITTED, nightfall,
                StageType.QC_REDRAW,
                "Dana Kim submitted QC - Redraw for 'Nightfall Vol. 3'.");
        logSeed(data, now.minusDays(2), admin, ActivityType.PROJECT_CREATED, blueSky, null,
                "Project 'Blue Sky Chapter 12' created.");
        logSeed(data, now.minusHours(5), clean1, ActivityType.USER_SUBMITTED, blueSky,
                StageType.REDRAW,
                "Alice Chen submitted Redraw / Cleaning for 'Blue Sky Chapter 12'.");
        logSeed(data, now.minusDays(1), admin, ActivityType.PROJECT_CREATED,
                data.getProjects().get(5), null,
                "Project 'Moonlit Path Ch. 2' created.");

        data.getActivityLog().sort(Comparator.comparing(Activity::getTimestamp));
        return data;
    }

    private static User addUser(AppData data, String fullName, String username, String password,
                                Role role, LocalDateTime createdAt) {
        String salt = PasswordUtil.newSalt();
        User user = new User(data.nextUserId(), fullName, username, role, salt,
                PasswordUtil.hash(password, salt), createdAt);
        data.getUsers().add(user);
        return user;
    }

    private static Project createProject(AppData data, User creator, String title, String description,
                                         String slug, int pages, LocalDate deadline,
                                         LocalDateTime createdAt) {
        Project project = new Project(
                data.nextProjectId(),
                title,
                description,
                "https://drive.google.com/drive/folders/mangaflow-" + slug,
                "https://drive.google.com/drive/folders/mangaflow-" + slug + "-raw",
                "https://drive.google.com/drive/folders/mangaflow-" + slug + "-cleaned",
                "https://drive.google.com/drive/folders/mangaflow-" + slug + "-translated",
                "Quality check notes for " + title + ".",
                "Additional production notes for " + title + ".",
                pages,
                deadline,
                creator.getUsername(),
                createdAt
        );
        data.getProjects().add(project);
        return project;
    }

    private static void assign(Project project, StageType type, String... usernames) {
        project.getStage(type).setAssigneeUsernames(Arrays.asList(usernames));
    }

    private static void startStage(Project project, StageType type, LocalDateTime at,
                                   String... usernames) {
        StageState stage = project.getStage(type);
        assign(project, type, usernames);
        stage.setStatus(StageStatus.IN_PROGRESS);
        stage.setUpdatedAt(at);
    }

    private static void awaitAdmin(Project project, StageType type, LocalDateTime submittedAt,
                                   String note, String... usernames) {
        StageState stage = project.getStage(type);
        assign(project, type, usernames);
        stage.setStatus(StageStatus.IN_PROGRESS);
        for (String username : usernames) {
            stage.markUserDone(username, submittedAt);
        }
        stage.setStatus(StageStatus.AWAITING_ADMIN);
        stage.setNote(note);
        stage.setUpdatedAt(submittedAt);
    }

    private static void completeStage(Project project, StageType type, LocalDateTime completedAt,
                                      String note, String... usernames) {
        StageState stage = project.getStage(type);
        assign(project, type, usernames);
        for (String username : usernames) {
            stage.markUserDone(username, completedAt.minusHours(3));
        }
        stage.setAdminDoneAt(completedAt);
        stage.setStatus(StageStatus.COMPLETED);
        stage.setNote(note);
        stage.setUpdatedAt(completedAt);
    }

    private static void logSeed(AppData data, LocalDateTime timestamp, User actor,
                                ActivityType type, Project project, StageType stage,
                                String message) {
        data.getActivityLog().add(new Activity(
                data.nextActivityId(),
                timestamp,
                actor.getUsername(),
                actor.getFullName(),
                type,
                project == null ? null : project.getId(),
                project == null ? null : project.getTitle(),
                stage,
                message
        ));
    }
}
