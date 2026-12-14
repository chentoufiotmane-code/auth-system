package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.condidature.entity.CandidatureStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StatusUpdateRequest(
        @NotNull(message = "Le statut est obligatoire")
        CandidatureStatus status,

        @Size(max = 500, message = "Le motif du refus ne peut pas dépasser 500 caractères")
        String rejectionReason
) {
}
