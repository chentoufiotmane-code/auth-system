package com.authplatform.authservice.filiere.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FiliereRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 150, message = "Le nom ne doit pas dépasser 150 caractères")
        String name,

        @Size(max = 1000, message = "La description est trop longue")
        String description,

        boolean initialeAvailable,
        boolean amenageAvailable

) {
}
