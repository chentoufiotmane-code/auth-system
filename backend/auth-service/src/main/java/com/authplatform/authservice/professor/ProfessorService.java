package com.authplatform.authservice.professor;

import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.filiere.FiliereRepository;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import com.authplatform.authservice.professor.dto.ProfessorCreateRequest;
import com.authplatform.authservice.professor.dto.ProfessorResponse;
import com.authplatform.authservice.professor.dto.ProfessorUpdateRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProfessorService {

    private static final int MAX_FILIERES = 2;

    private final ProfessorProfileRepository professorRepository;
    private final FiliereRepository filiereRepository;
    private final KeycloakAdminService keycloakAdminService;

    public ProfessorService(
            ProfessorProfileRepository professorRepository,
            FiliereRepository filiereRepository,
            KeycloakAdminService keycloakAdminService) {

        this.professorRepository = professorRepository;
        this.filiereRepository = filiereRepository;
        this.keycloakAdminService = keycloakAdminService;
    }

    public List<ProfessorResponse> getAll() {
        return professorRepository
                .findAllByOrderByLastNameAscFirstNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProfessorResponse create(ProfessorCreateRequest request) {
        String email = request.email().trim().toLowerCase();

        if (professorRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Un professeur existe déjà avec cet email."
            );
        }

        List<Filiere> filieres = resolveFilieres(request.filiereIds());

        String keycloakId = keycloakAdminService.createUser(
                request.firstName().trim(),
                request.lastName().trim(),
                email,
                request.temporaryPassword()
        );

        try {
            keycloakAdminService.assignRealmRole(
                    keycloakId,
                    KeycloakAdminService.PROFESSOR_ROLE
            );

            ProfessorProfile professor = new ProfessorProfile();
            professor.setKeycloakId(keycloakId);
            professor.setFirstName(request.firstName().trim());
            professor.setLastName(request.lastName().trim());
            professor.setEmail(email);
            professor.setActive(true);
            professor.setFilieres(new LinkedHashSet<>(filieres));

            return toResponse(professorRepository.save(professor));

        } catch (RuntimeException exception) {
            // Compensate the external account creation if the local save fails.
            try {
                keycloakAdminService.deleteUser(keycloakId);
            } catch (RuntimeException ignored) {
                // The original exception is more useful to the caller.
            }
            throw exception;
        }
    }

    @Transactional
    public ProfessorResponse update(Long id, ProfessorUpdateRequest request) {
        ProfessorProfile professor = findProfessor(id);
        List<Filiere> filieres = resolveFilieres(request.filiereIds());

        boolean active = request.active() != null
                ? request.active()
                : professor.isActive();

        professor.setFirstName(request.firstName().trim());
        professor.setLastName(request.lastName().trim());
        professor.setActive(active);
        professor.setFilieres(new LinkedHashSet<>(filieres));

        keycloakAdminService.updateUser(
                professor.getKeycloakId(),
                professor.getFirstName(),
                professor.getLastName(),
                active
        );

        return toResponse(professorRepository.save(professor));
    }

    @Transactional
    public ProfessorResponse setActive(Long id, boolean active) {
        ProfessorProfile professor = findProfessor(id);
        professor.setActive(active);

        keycloakAdminService.updateUser(
                professor.getKeycloakId(),
                professor.getFirstName(),
                professor.getLastName(),
                active
        );

        return toResponse(professorRepository.save(professor));
    }

    @Transactional(readOnly = true)
    public ProfessorProfile requireActiveProfessor(String keycloakId) {
        ProfessorProfile professor = professorRepository
                .findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Aucun compte professeur associé à cet utilisateur."
                ));

        if (!professor.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce compte professeur est désactivé."
            );
        }

        return professor;
    }

    @Transactional(readOnly = true)
    public Set<Long> getFiliereIds(String keycloakId) {
        return requireActiveProfessor(keycloakId)
                .getFilieres()
                .stream()
                .map(Filiere::getId)
                .collect(Collectors.toSet());
    }

    private List<Filiere> resolveFilieres(List<Long> filiereIds) {
        if (filiereIds == null || filiereIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Sélectionnez au moins une filière pour ce professeur."
            );
        }

        List<Long> distinctIds = filiereIds.stream().distinct().toList();

        if (distinctIds.size() > MAX_FILIERES) {
            throw new IllegalArgumentException(
                    "Un professeur peut gérer au maximum " + MAX_FILIERES + " filières."
            );
        }

        List<Filiere> filieres = filiereRepository.findAllById(distinctIds);

        if (filieres.size() != distinctIds.size()) {
            throw new IllegalArgumentException(
                    "Une ou plusieurs filières sélectionnées sont introuvables."
            );
        }

        return filieres;
    }

    private ProfessorProfile findProfessor(Long id) {
        return professorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Professeur introuvable : " + id
                ));
    }

    private ProfessorResponse toResponse(ProfessorProfile professor) {
        List<FiliereResponse> filieres = professor.getFilieres()
                .stream()
                .sorted(Comparator
                        .comparing(Filiere::getFormationType)
                        .thenComparing(Filiere::getName, String.CASE_INSENSITIVE_ORDER))
                .map(filiere -> new FiliereResponse(
                        filiere.getId(),
                        filiere.getName(),
                        filiere.getDescription(),
                        filiere.getFormationType()
                ))
                .toList();

        return new ProfessorResponse(
                professor.getId(),
                professor.getKeycloakId(),
                professor.getFirstName(),
                professor.getLastName(),
                professor.getEmail(),
                professor.isActive(),
                filieres,
                professor.getCreatedAt()
        );
    }
}
