package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureRequest;
import com.authplatform.authservice.condidature.dto.CandidatureResponse;
import com.authplatform.authservice.condidature.dto.FormationCandidatureRequest;
import com.authplatform.authservice.condidature.dto.FormationCandidatureResponse;
import com.authplatform.authservice.condidature.entity.Candidature;
import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import com.authplatform.authservice.condidature.entity.CandidatureStatus;
import com.authplatform.authservice.condidature.entity.FormationCandidature;
import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.condidature.repository.CandidatureRepository;
import com.authplatform.authservice.condidature.repository.FormationCandidatureRepository;
import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.filiere.FiliereRepository;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import com.authplatform.authservice.student.StudentProfile;
import com.authplatform.authservice.student.StudentProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
@Transactional(readOnly = true)
public class CandidatureService {

    private final CandidatureRepository candidatureRepository;
    private final FormationCandidatureRepository formationCandidatureRepository;
    private final FiliereRepository filiereRepository;
    private final StudentProfileRepository studentProfileRepository;

    @Value("${app.academic-year:2025-2026}")
    private String academicYear;

    public CandidatureService(
            CandidatureRepository candidatureRepository,
            FormationCandidatureRepository formationCandidatureRepository,
            FiliereRepository filiereRepository,
            StudentProfileRepository studentProfileRepository) {

        this.candidatureRepository = candidatureRepository;
        this.formationCandidatureRepository = formationCandidatureRepository;
        this.filiereRepository = filiereRepository;
        this.studentProfileRepository = studentProfileRepository;
    }

    // SUBMIT CANDIDATURE (Overload)
    @Transactional
    public CandidatureResponse submitCandidature(
            String studentIdentifier,
            CandidatureRequest request) {
        return submitCandidature(studentIdentifier, studentIdentifier, request);
    }

    // SUBMIT CANDIDATURE
    @Transactional
    public CandidatureResponse submitCandidature(
            String keycloakId,
            String email,
            CandidatureRequest request) {

        // 1. Find student profile (by keycloakId or email)
        StudentProfile student = findStudentOpt(keycloakId, email)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Profil étudiant introuvable. Veuillez compléter votre profil avant de postuler."
                        ));

        // 2. Validate profile completeness and uploaded document
        validateStudentProfile(student);

        // 3. Prevent duplicate candidature for the same academic year
        if (candidatureRepository.existsByStudentProfileIdAndAcademicYear(
                student.getId(), academicYear)) {

            throw new IllegalStateException(
                    "Vous avez déjà soumis une candidature pour l'année universitaire " + academicYear
            );
        }

        // 4. Validate formation selections (must be 1 or 2 distinct formations)
        if (request.formations() == null || request.formations().isEmpty()) {
            throw new IllegalArgumentException(
                    "Vous devez sélectionner au moins un type de formation (Formation Initiale et/ou Formation Temps Aménagé)"
            );
        }

        if (request.formations().size() > 2) {
            throw new IllegalArgumentException(
                    "Vous ne pouvez sélectionner que les types de formations valides (Initiale et/ou Temps Aménagé)"
            );
        }

        Set<FormationType> selectedTypes = new HashSet<>();

        Candidature candidature = new Candidature();
        candidature.setStudentProfile(student);
        candidature.setAcademicYear(academicYear);

        // 5. Process each formation choice
        for (FormationCandidatureRequest formationRequest : request.formations()) {

            FormationType type = formationRequest.formationType();

            if (type == null) {
                throw new IllegalArgumentException("Le type de formation est obligatoire.");
            }

            if (!selectedTypes.add(type)) {
                throw new IllegalArgumentException(
                        "Type de formation sélectionné plusieurs fois : " + type
                );
            }

            List<Long> filiereIdsList = formationRequest.filiereIds();

            if (filiereIdsList == null || filiereIdsList.isEmpty()) {
                throw new IllegalArgumentException(
                        "Sélectionnez au moins une filière pour la formation " + type
                );
            }

            // Student can apply for at most 3 filieres per formation
            if (filiereIdsList.size() > 3) {
                throw new IllegalArgumentException(
                        "Vous ne pouvez pas sélectionner plus de 3 filières pour la formation " + type
                );
            }

            // Prevent duplicate filiere IDs
            Set<Long> filiereIdsSet = new LinkedHashSet<>(filiereIdsList);

            if (filiereIdsSet.size() != filiereIdsList.size()) {
                throw new IllegalArgumentException(
                        "Une filière ne peut pas être sélectionnée plusieurs fois dans la même formation"
                );
            }

            // Load filieres
            Map<Long, Filiere> filiereMap = new HashMap<>();
            filiereRepository.findAllById(filiereIdsSet).forEach(f -> {
                if (filiereIdsSet.contains(f.getId())) {
                    filiereMap.put(f.getId(), f);
                }
            });

            if (filiereMap.size() != filiereIdsSet.size()) {
                throw new IllegalArgumentException(
                        "Une ou plusieurs filières sélectionnées sont introuvables"
                );
            }

            FormationCandidature formation = new FormationCandidature();
            formation.setFormationType(type);
            formation.setStatus(CandidatureStatus.SUBMITTED);

            // Validate each filiere in the chosen order (Choix 1, Choix 2, Choix 3)
            int order = 1;
            for (Long filiereId : filiereIdsList) {
                Filiere filiere = filiereMap.get(filiereId);

                if (!filiere.isActive()) {
                    throw new IllegalArgumentException(
                            "La filière '" + filiere.getName() + "' n'est plus active"
                    );
                }

                if (!isAvailable(filiere, type)) {
                    String typeLabel = type == FormationType.INITIALE ? "Temps Initial" : "Temps Aménagé";
                    throw new IllegalArgumentException(
                            "La filière '" + filiere.getName() + "' n'est pas ouverte en " + typeLabel
                    );
                }

                CandidatureChoix choix = new CandidatureChoix();
                choix.setFiliere(filiere);
                choix.setOrdre(order++);

                formation.addChoix(choix);
            }

            candidature.addFormation(formation);
        }

        // 6. Save the complete candidature
        Candidature saved = candidatureRepository.save(candidature);

        return toResponse(saved);
    }

    // GET STUDENT CANDIDATURE (Overload)
    public CandidatureResponse getMyCandidature(String studentIdentifier) {
        return getMyCandidature(studentIdentifier, studentIdentifier);
    }

    // GET STUDENT CANDIDATURE
    public CandidatureResponse getMyCandidature(String keycloakId, String email) {

        StudentProfile student = findStudentOpt(keycloakId, email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Aucune candidature trouvée"
                        ));

        Candidature candidature = candidatureRepository
                .findByStudentProfileIdAndAcademicYear(student.getId(), academicYear)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Aucune candidature trouvée pour l'année universitaire " + academicYear
                        ));

        return toResponse(candidature);
    }

    // CANCEL MY CANDIDATURE (Overload)
    @Transactional
    public void cancelMyCandidature(String studentIdentifier) {
        cancelMyCandidature(studentIdentifier, studentIdentifier);
    }

    // CANCEL MY CANDIDATURE
    @Transactional
    public void cancelMyCandidature(String keycloakId, String email) {

        StudentProfile student = findStudentOpt(keycloakId, email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Aucune candidature trouvée"
                        ));

        Candidature candidature = candidatureRepository
                .findByStudentProfileIdAndAcademicYear(student.getId(), academicYear)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Aucune candidature trouvée"
                        ));

        // Check if any formation is already processed or under review
        boolean inReviewOrProcessed = candidature.getFormations().stream()
                .anyMatch(f -> f.getStatus() != CandidatureStatus.SUBMITTED);

        if (inReviewOrProcessed) {
            throw new IllegalStateException(
                    "Impossible d'annuler une candidature en cours de traitement ou déjà évaluée."
            );
        }

        candidatureRepository.delete(candidature);
    }

    // ADMIN: GET ALL CANDIDATURES
    public List<AdminCandidatureResponse> getAllCandidatures() {
        return candidatureRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toAdminResponse)
                .toList();
    }

    // ADMIN: UPDATE FORMATION STATUS
    @Transactional
    public FormationCandidatureResponse updateFormationStatus(
            Long formationId,
            CandidatureStatus newStatus) {

        FormationCandidature formation = formationCandidatureRepository.findById(formationId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Candidature de formation introuvable : " + formationId
                        ));

        formation.setStatus(newStatus);
        FormationCandidature updated = formationCandidatureRepository.save(formation);

        return toFormationResponse(updated);
    }

    // ADMIN: GET CANDIDATE PDF DOCUMENT
    public StudentProfile getCandidateDocument(Long studentProfileId) {
        StudentProfile profile = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Profil étudiant introuvable"
                        ));

        if (profile.getDocumentData() == null || profile.getDocumentData().length == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Aucun document téléversé pour cet étudiant"
            );
        }

        return profile;
    }

    // FIND STUDENT HELPER: checks keycloakId first, then email
    private Optional<StudentProfile> findStudentOpt(String keycloakId, String email) {
        if (keycloakId != null && !keycloakId.isBlank()) {
            Optional<StudentProfile> byKeycloak = studentProfileRepository.findByKeycloakId(keycloakId);
            if (byKeycloak.isPresent()) {
                return byKeycloak;
            }
        }

        if (email != null && !email.isBlank()) {
            Optional<StudentProfile> byEmail = studentProfileRepository.findByEmail(email);
            if (byEmail.isPresent()) {
                return byEmail;
            }
        }

        return Optional.empty();
    }

    // CHECK FILIERE AVAILABILITY
    private boolean isAvailable(Filiere filiere, FormationType type) {
        return switch (type) {
            case INITIALE -> filiere.isInitialeAvailable();
            case TEMPS_AMENAGE -> filiere.isAmenageAvailable();
        };
    }

    // VALIDATE STUDENT PROFILE
    private void validateStudentProfile(StudentProfile student) {
        if (student == null) {
            throw new IllegalArgumentException("Profil étudiant introuvable.");
        }

        if (student.getFirstName() == null || student.getFirstName().trim().isEmpty() ||
                student.getLastName() == null || student.getLastName().trim().isEmpty()) {
            throw new IllegalStateException(
                    "Veuillez compléter votre profil : nom et prénom sont obligatoires."
            );
        }

        if (student.getEmail() == null || student.getEmail().trim().isEmpty()) {
            throw new IllegalStateException(
                    "Veuillez compléter votre profil : adresse email manquante."
            );
        }

        if (student.getDiplomaType() == null) {
            throw new IllegalStateException(
                    "Veuillez compléter vos informations académiques : type de diplôme obligatoire."
            );
        }

        if (student.getDocumentData() == null || student.getDocumentData().length == 0) {
            throw new IllegalStateException(
                    "Veuillez téléverser votre dossier justificatif (fichier PDF) dans votre profil avant de soumettre votre candidature."
            );
        }
    }

    // ENTITY TO RESPONSE DTO
    private CandidatureResponse toResponse(Candidature candidature) {

        List<FormationCandidatureResponse> formations =
                candidature.getFormations()
                        .stream()
                        .map(this::toFormationResponse)
                        .toList();

        return new CandidatureResponse(
                candidature.getId(),
                candidature.getAcademicYear(),
                candidature.getCreatedAt(),
                formations
        );
    }

    private FormationCandidatureResponse toFormationResponse(FormationCandidature formation) {
        List<FiliereResponse> filieres =
                formation.getChoix()
                        .stream()
                        .sorted(Comparator.comparing(
                                CandidatureChoix::getOrdre,
                                Comparator.nullsLast(Comparator.naturalOrder())
                        ))
                        .map(choix -> {
                            Filiere f = choix.getFiliere();
                            return new FiliereResponse(
                                    f.getId(),
                                    f.getName(),
                                    f.getDescription(),
                                    f.isInitialeAvailable(),
                                    f.isAmenageAvailable()
                            );
                        })
                        .toList();

        return new FormationCandidatureResponse(
                formation.getId(),
                formation.getFormationType(),
                formation.getStatus(),
                filieres
        );
    }

    private AdminCandidatureResponse toAdminResponse(Candidature candidature) {
        StudentProfile s = candidature.getStudentProfile();

        List<FormationCandidatureResponse> formations =
                candidature.getFormations()
                        .stream()
                        .map(this::toFormationResponse)
                        .toList();

        return new AdminCandidatureResponse(
                candidature.getId(),
                s != null ? s.getId() : null,
                s != null ? s.getKeycloakId() : null,
                s != null ? s.getFirstName() : null,
                s != null ? s.getLastName() : null,
                s != null ? s.getEmail() : null,
                s != null ? s.getPhone() : null,
                s != null ? s.getDiplomaType() : null,
                s != null ? s.getDiplomaName() : null,
                s != null ? s.getInstitution() : null,
                s != null ? s.getGraduationYear() : null,
                s != null ? s.getFirstYearGrade() : null,
                s != null ? s.getSecondYearGrade() : null,
                s != null && s.getDocumentData() != null && s.getDocumentData().length > 0,
                s != null ? s.getDocumentName() : null,
                s != null ? s.getDocumentSize() : null,
                candidature.getAcademicYear(),
                candidature.getCreatedAt(),
                formations
        );
    }
}