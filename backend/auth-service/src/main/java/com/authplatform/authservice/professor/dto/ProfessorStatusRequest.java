package com.authplatform.authservice.professor.dto;

import jakarta.validation.constraints.NotNull;

public record ProfessorStatusRequest(
        @NotNull(message = "Le statut est obligatoire")
        Boolean active
) {
}
