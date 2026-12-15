package com.mangaflow.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Serializable domain entity representing a manga production project and its
 * ordered workflow stages, with derived progress, status and deadline helpers.
 */
public class Project implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String title;
    private String description;
    private String sharedDriveUrl;
    private String rawPagesUrl;
    private String cleanedPagesUrl;
    private String translatedPagesUrl;
    private String qcNote;
    private String additionalNotes;
    private int pageCount;
    private LocalDate deadline;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<StageState> stages = new ArrayList<>();

    public Project() {
    }

    public Project(String id, String title, String description, String sharedDriveUrl,
                   String rawPagesUrl, String cleanedPagesUrl, String translatedPagesUrl,
                   String qcNote, String additionalNotes, int pageCount, LocalDate deadline,
                   String createdBy, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.sharedDriveUrl = sharedDriveUrl;
        this.rawPagesUrl = rawPagesUrl;
        this.cleanedPagesUrl = cleanedPagesUrl;
        this.translatedPagesUrl = translatedPagesUrl;
        this.qcNote = qcNote;
        this.additionalNotes = additionalNotes;
        this.pageCount = pageCount;
        this.deadline = deadline;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
        this.stages = new ArrayList<>();
        for (StageType type : StageType.values()) {
            StageState state = new StageState(type);
            if (type == StageType.REDRAW) {
                state.setStatus(StageStatus.UNASSIGNED);
            }
            this.stages.add(state);
        }
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSharedDriveUrl() {
        return sharedDriveUrl;
    }

    public void setSharedDriveUrl(String sharedDriveUrl) {
        this.sharedDriveUrl = sharedDriveUrl;
    }

    public String getRawPagesUrl() {
        return rawPagesUrl;
    }

    public void setRawPagesUrl(String rawPagesUrl) {
        this.rawPagesUrl = rawPagesUrl;
    }

    public String getCleanedPagesUrl() {
        return cleanedPagesUrl;
    }

    public void setCleanedPagesUrl(String cleanedPagesUrl) {
        this.cleanedPagesUrl = cleanedPagesUrl;
    }

    public String getTranslatedPagesUrl() {
        return translatedPagesUrl;
    }

    public void setTranslatedPagesUrl(String translatedPagesUrl) {
        this.translatedPagesUrl = translatedPagesUrl;
    }

    public String getQcNote() {
        return qcNote;
    }

    public void setQcNote(String qcNote) {
        this.qcNote = qcNote;
    }

    public String getAdditionalNotes() {
        return additionalNotes;
    }

    public void setAdditionalNotes(String additionalNotes) {
        this.additionalNotes = additionalNotes;
    }

    public int getPageCount() {
        return pageCount;
    }

    public void setPageCount(int pageCount) {
        this.pageCount = pageCount;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<StageState> getStages() {
        return stages;
    }

    public StageState getStage(StageType type) {
        for (StageState stage : stages) {
            if (stage.getType() == type) {
                return stage;
            }
        }
        throw new IllegalArgumentException("Stage not found: " + type);
    }

    public int getCompletedStageCount() {
        int count = 0;
        for (StageState stage : stages) {
            if (stage.getStatus() == StageStatus.COMPLETED) {
                count++;
            }
        }
        return count;
    }

    public int getProgressPercent() {
        return (int) Math.round((getCompletedStageCount() * 100.0) / StageType.values().length);
    }

    public StageState getCurrentStageState() {
        for (StageState stage : stages) {
            if (stage.getStatus() != StageStatus.COMPLETED) {
                return stage;
            }
        }
        return getStage(StageType.FINAL_ADMIN);
    }

    public StageType getCurrentStage() {
        return getCurrentStageState().getType();
    }

    public boolean isCompleted() {
        return getStage(StageType.FINAL_ADMIN).getStatus() == StageStatus.COMPLETED;
    }

    public ProjectStatus getStatus() {
        return isCompleted() ? ProjectStatus.COMPLETED : ProjectStatus.IN_PROGRESS;
    }

    public boolean isOverdue() {
        return !isCompleted() && deadline != null && deadline.isBefore(LocalDate.now());
    }

    public StageState getNextStage(StageType current) {
        int index = current.ordinal();
        if (index + 1 < stages.size()) {
            return stages.get(index + 1);
        }
        return null;
    }

    public List<StageState> getActiveAssignedStages(String username) {
        List<StageState> result = new ArrayList<>();
        for (StageState stage : stages) {
            if (stage.getAssigneeUsernames().contains(username)
                    && stage.getStatus() != StageStatus.COMPLETED
                    && stage.getStatus() != StageStatus.LOCKED) {
                result.add(stage);
            }
        }
        return result;
    }

    @Override
    public String toString() {
        return title;
    }
}
