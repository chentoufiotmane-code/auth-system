package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.condidature.entity.CandidatureStatus;
import com.authplatform.authservice.condidature.entity.FormationType;

import java.time.LocalDateTime;

/**
 * A single filière choice of a candidature, with its own decision status.
 */
public record CandidatureChoixResponse(
        Long id,
        Long filiereId,
        String filiereName,
        String filiereDescription,
        FormationType formationType,
        Integer ordre,
        CandidatureStatus status,
        String rejectionReason,
        LocalDateTime decidedAt
) {
}
