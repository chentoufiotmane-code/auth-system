package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.condidature.entity.FormationType;

/**
 * A single filière choice of a candidature, in the candidate's priority order.
 */
public record CandidatureChoixResponse(
        Long id,
        Long filiereId,
        String filiereName,
        String filiereDescription,
        FormationType formationType,
        Integer ordre
) {
}
