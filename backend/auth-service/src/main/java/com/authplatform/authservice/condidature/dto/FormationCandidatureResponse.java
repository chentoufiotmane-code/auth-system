package com.authplatform.authservice.condidature.dto;

import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.filiere.dto.FiliereResponse;

import java.util.List;

public record FormationCandidatureResponse(
        Long id,
        FormationType formationType,
        List<FiliereResponse> filieres,
        List<CandidatureChoixResponse> choix
) {
}
