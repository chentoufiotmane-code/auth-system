package com.authplatform.authservice.professor.dto;

import com.authplatform.authservice.filiere.dto.FiliereResponse;

import java.time.LocalDateTime;
import java.util.List;

public record ProfessorResponse(
        Long id,
        String keycloakId,
        String firstName,
        String lastName,
        String email,
        boolean active,
        List<FiliereResponse> filieres,
        LocalDateTime createdAt
) {
}
