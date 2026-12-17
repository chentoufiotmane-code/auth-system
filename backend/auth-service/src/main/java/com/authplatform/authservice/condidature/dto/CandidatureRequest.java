package com.authplatform.authservice.condidature.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CandidatureRequest(

        @NotEmpty(message = "Sélectionnez au moins une filière")
        List<Long> filiereIds,

        boolean legalNoticeAccepted

) {
}
