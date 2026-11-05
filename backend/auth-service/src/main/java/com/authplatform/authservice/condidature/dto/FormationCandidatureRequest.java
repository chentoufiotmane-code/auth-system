package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.condidature.entity.FormationType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record FormationCandidatureRequest(

        @NotNull
        FormationType formationType,

        @NotEmpty
        List<Long> filiereIds

) {
}