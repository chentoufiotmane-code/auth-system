package com.authplatform.authservice.condidature.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CandidatureRequest(

        @NotEmpty
        List<@Valid FormationCandidatureRequest> formations

) {
}