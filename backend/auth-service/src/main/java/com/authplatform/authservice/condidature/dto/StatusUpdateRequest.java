package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.condidature.entity.CandidatureStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(
        @NotNull(message = "Le statut est obligatoire")
        CandidatureStatus status
) {
}
