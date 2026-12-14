package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.student.DiplomaType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdminCandidatureResponse(
        Long id,
        Long studentProfileId,
        String keycloakId,
        String firstName,
        String lastName,
        String email,
        String phone,
        String cinOrPassport,
        DiplomaType diplomaType,
        String diplomaName,
        String institution,
        Integer graduationYear,
        BigDecimal firstYearGrade,
        BigDecimal secondYearGrade,
        boolean hasDocument,
        String documentName,
        Long documentSize,
        String academicYear,
        LocalDateTime createdAt,
        List<FormationCandidatureResponse> formations
) {
}
