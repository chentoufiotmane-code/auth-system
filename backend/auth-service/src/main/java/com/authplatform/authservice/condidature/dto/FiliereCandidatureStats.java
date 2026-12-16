package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.condidature.entity.FormationType;

/**
 * Number of distinct candidates who applied to a filière. Filières without any
 * candidate are included with a zero count so the admin sees the full picture.
 */
public record FiliereCandidatureStats(
        Long filiereId,
        String filiereName,
        FormationType formationType,
        boolean active,
        long totalCandidates
) {
}
