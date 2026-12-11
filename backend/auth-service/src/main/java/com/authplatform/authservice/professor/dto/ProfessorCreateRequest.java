package com.authplatform.authservice.professor.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record ProfessorCreateRequest(
        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100, message = "Le prénom est trop long")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom est trop long")
        String lastName,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'email n'est pas valide")
        @Size(max = 150, message = "L'email est trop long")
        String email,

        @NotBlank(message = "Le mot de passe temporaire est obligatoire")
        @Size(min = 8, max = 100, message = "Le mot de passe doit contenir entre 8 et 100 caractères")
        String temporaryPassword,

        @NotEmpty(message = "Sélectionnez au moins une filière")
        @Size(max = 2, message = "Un professeur peut gérer au maximum 2 filières")
        List<Long> filiereIds
) {
}
