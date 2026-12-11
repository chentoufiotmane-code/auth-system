package com.authplatform.authservice.professor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProfessorUpdateRequest(
        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100, message = "Le prénom est trop long")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom est trop long")
        String lastName,

        @NotEmpty(message = "Sélectionnez au moins une filière")
        @Size(max = 2, message = "Un professeur peut gérer au maximum 2 filières")
        List<Long> filiereIds,

        Boolean active
) {
}
