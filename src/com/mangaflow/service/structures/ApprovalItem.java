package com.mangaflow.service.structures;

import com.mangaflow.model.StageType;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Immutable record describing a stage awaiting admin approval, including its
 * project, assignees and submission progress.
 */
public record ApprovalItem(
        String projectId,
        String projectTitle,
        StageType stage,
        List<String> assignees,
        int doneCount,
        LocalDateTime submittedAt
) {
    public ApprovalItem {
        assignees = List.copyOf(assignees);
    }

    public int totalAssignees() {
        return assignees.size();
    }

    public String teamText() {
        return doneCount + " of " + assignees.size() + " submitted";
    }
}
