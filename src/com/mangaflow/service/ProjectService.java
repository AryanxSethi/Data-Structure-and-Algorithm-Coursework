package com.mangaflow.service;

import com.mangaflow.model.ActivityType;
import com.mangaflow.model.AppData;
import com.mangaflow.model.Project;
import com.mangaflow.model.ProjectDraft;
import com.mangaflow.model.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Creates, updates and deletes projects after validation, recording each
 * change in the activity log.
 */
public class ProjectService {
    private final AppData data;
    private final ActivityService activity;
    private final ValidationService validation;

    public ProjectService(AppData data, ActivityService activity, ValidationService validation) {
        this.data = data;
        this.activity = activity;
        this.validation = validation;
    }

    public List<Project> getAllProjects() {
        return new ArrayList<>(data.getProjects());
    }

    public Optional<Project> findProject(String projectId) {
        return data.findProject(projectId);
    }

    public Project requireProject(String projectId) {
        return data.findProject(projectId)
                .orElseThrow(() -> new WorkflowException("Project not found: " + projectId));
    }

    public Project createProject(User actor, ProjectDraft draft) {
        validation.validateProject(draft, null);
        Project project = new Project(
                data.nextProjectId(),
                draft.title().trim(),
                safeTrim(draft.description()),
                safeTrim(draft.sharedDriveUrl()),
                safeTrim(draft.rawPagesUrl()),
                safeTrim(draft.cleanedPagesUrl()),
                safeTrim(draft.translatedPagesUrl()),
                safeTrim(draft.qcNote()),
                safeTrim(draft.additionalNotes()),
                draft.pageCount(),
                draft.deadline(),
                actor.getUsername(),
                LocalDateTime.now()
        );
        data.getProjects().add(project);
        activity.log(actor, ActivityType.PROJECT_CREATED, project, null,
                "Created project '" + project.getTitle() + "'.");
        return project;
    }

    public void updateProject(User actor, String projectId, ProjectDraft draft) {
        Project project = requireProject(projectId);
        validation.validateProject(draft, projectId);
        project.setTitle(draft.title().trim());
        project.setDescription(safeTrim(draft.description()));
        project.setSharedDriveUrl(safeTrim(draft.sharedDriveUrl()));
        project.setRawPagesUrl(safeTrim(draft.rawPagesUrl()));
        project.setCleanedPagesUrl(safeTrim(draft.cleanedPagesUrl()));
        project.setTranslatedPagesUrl(safeTrim(draft.translatedPagesUrl()));
        project.setQcNote(safeTrim(draft.qcNote()));
        project.setAdditionalNotes(safeTrim(draft.additionalNotes()));
        project.setPageCount(draft.pageCount());
        project.setDeadline(draft.deadline());
        project.setUpdatedAt(LocalDateTime.now());
        activity.log(actor, ActivityType.PROJECT_UPDATED, project, null,
                "Updated project details for '" + project.getTitle() + "'.");
    }

    public void deleteProject(User actor, String projectId) {
        Project project = requireProject(projectId);
        data.getProjects().remove(project);
        activity.log(actor, ActivityType.PROJECT_DELETED, project, null,
                "Deleted project '" + project.getTitle() + "'.");
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
