package com.authplatform.authservice.filiere.dto;

import com.authplatform.authservice.condidature.entity.FormationType;

public record FiliereResponse(
        Long id,
        String name,
        String description,
        FormationType formationType
) {
}
