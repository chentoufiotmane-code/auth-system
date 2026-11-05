package com.authplatform.authservice.filiere.dto;

public record FiliereResponse(
        Long id,
        String name,
        String description    ,
        boolean initialeAvailable,
        boolean amenageAvailable
) {
}
