package com.authplatform.authservice.condidature.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CandidatureResponse(
        Long id,
        String academicYear,
        LocalDateTime createdAt,
        List<FormationCandidatureResponse> formations
) {
}