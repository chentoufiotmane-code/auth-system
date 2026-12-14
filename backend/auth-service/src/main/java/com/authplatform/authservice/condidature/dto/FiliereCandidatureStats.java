package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.condidature.entity.FormationType;

/**
 * Number of distinct candidates who applied to a filière, with a breakdown
 * by the status of their choice. Filières without any candidate are included
 * with zeroed counters so the super admin sees the complete picture.
 */
public record FiliereCandidatureStats(
        Long filiereId,
        String filiereName,
        FormationType formationType,
        boolean active,
        long totalCandidates,
        long underReview,
        long accepted,
        long rejected
) {
}
