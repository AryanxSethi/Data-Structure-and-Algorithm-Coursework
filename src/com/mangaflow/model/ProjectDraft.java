package com.mangaflow.model;

import java.time.LocalDate;

/**
 * Immutable form-input record carrying project field values before validation
 * and persistence.
 */
public record ProjectDraft(
        String title,
        String description,
        int pageCount,
        LocalDate deadline,
        String sharedDriveUrl,
        String rawPagesUrl,
        String cleanedPagesUrl,
        String translatedPagesUrl,
        String qcNote,
        String additionalNotes
) {
}
