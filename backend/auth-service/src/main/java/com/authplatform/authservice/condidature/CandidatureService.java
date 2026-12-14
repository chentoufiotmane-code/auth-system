package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureChoixResponse;
import com.authplatform.authservice.condidature.dto.CandidatureRequest;
import com.authplatform.authservice.condidature.dto.CandidatureResponse;
import com.authplatform.authservice.condidature.dto.FiliereCandidatureStats;
import com.authplatform.authservice.condidature.dto.FormationCandidatureResponse;
import com.authplatform.authservice.condidature.entity.Candidature;
import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import com.authplatform.authservice.condidature.entity.CandidatureStatus;
import com.authplatform.authservice.condidature.entity.FormationCandidature;
import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.condidature.repository.CandidatureRepository;
import com.authplatform.authservice.condidature.repository.FormationCandidatureRepository;
import com.authplatform.authservice.config.InstanceConfig;
import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.filiere.FiliereRepository;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import com.authplatform.authservice.student.StudentProfile;
import com.authplatform.authservice.student.StudentProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class CandidatureService {

    private final CandidatureRepository candidatureRepository;
    private final FormationCandidatureRepository formationCandidatureRepository;
    private final FiliereRepository filiereRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final InstanceConfig instanceConfig;

    public CandidatureService(
            CandidatureRepository candidatureRepository,
            FormationCandidatureRepository formationCandidatureRepository,
            FiliereRepository filiereRepository,
            StudentProfileRepository studentProfileRepository,
            InstanceConfig instanceConfig) {

        this.candidatureRepository = candidatureRepository;
        this.formationCandidatureRepository = formationCandidatureRepository;
        this.filiereRepository = filiereRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.instanceConfig = instanceConfig;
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

        FormationType formationType = instanceConfig.formationType();
        String label = instanceConfig.label();
        String academicYear = instanceConfig.academicYear();

        // 1. Find student profile (by keycloakId or email)
        StudentProfile student = findStudentOpt(keycloakId, email)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Profil étudiant introuvable. Veuillez compléter votre profil avant de postuler."
                        ));

        // 2. Validate profile completeness and uploaded document
        validateStudentProfile(student);

        // 3. Prevent duplicate candidature for the same formation and academic year
        if (candidatureRepository.existsByStudentProfileIdAndAcademicYearAndFormationType(
                student.getId(), academicYear, formationType)) {

            throw new IllegalStateException(
                    "Vous avez déjà soumis une candidature en " + label
                            + " pour l'année universitaire " + academicYear
            );
        }

        // 4. Validate the filiere selection (1 to 3 distinct filieres)
        List<Long> filiereIds = request.filiereIds();

        if (filiereIds == null || filiereIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Sélectionnez au moins une filière pour la " + label
            );
        }

        if (filiereIds.size() > 3) {
            throw new IllegalArgumentException(
                    "Vous ne pouvez pas sélectionner plus de 3 filières pour la " + label
            );
        }

        Set<Long> uniqueFiliereIds = new LinkedHashSet<>(filiereIds);

        if (uniqueFiliereIds.size() != filiereIds.size()) {
            throw new IllegalArgumentException(
                    "Une filière ne peut pas être sélectionnée plusieurs fois"
            );
        }

        // 5. Load and validate the filieres (they must belong to this instance)
        Map<Long, Filiere> filiereMap = new HashMap<>();
        filiereRepository.findAllById(uniqueFiliereIds)
                .forEach(filiere -> filiereMap.put(filiere.getId(), filiere));

        if (filiereMap.size() != uniqueFiliereIds.size()) {
            throw new IllegalArgumentException(
                    "Une ou plusieurs filières sélectionnées sont introuvables"
            );
        }

        Candidature candidature = new Candidature();
        candidature.setStudentProfile(student);
        candidature.setAcademicYear(academicYear);
        candidature.setFormationType(formationType);

        FormationCandidature formation = new FormationCandidature();
        formation.setFormationType(formationType);
        formation.setStatus(CandidatureStatus.UNDER_REVIEW);

        int order = 1;
        for (Long filiereId : filiereIds) {
            Filiere filiere = filiereMap.get(filiereId);

            if (!filiere.isActive()) {
                throw new IllegalArgumentException(
                        "La filière '" + filiere.getName() + "' n'est plus active"
                );
            }

            if (filiere.getFormationType() != formationType) {
                throw new IllegalArgumentException(
                        "La filière '" + filiere.getName() + "' n'appartient pas à la " + label
                );
            }

            CandidatureChoix choix = new CandidatureChoix();
            choix.setFiliere(filiere);
            choix.setOrdre(order++);
            choix.setStatus(CandidatureStatus.UNDER_REVIEW);

            formation.addChoix(choix);
        }

        candidature.addFormation(formation);

        // 6. Confirming the choices: they become final and locked
        candidature.setFinalized(true);
        candidature.setConfirmedAt(LocalDateTime.now());

        // 7. Save the complete candidature
        Candidature saved = candidatureRepository.save(candidature);

        return toResponse(saved);
    }

    // GET STUDENT CANDIDATURE (Overload)
    public CandidatureResponse getMyCandidature(String studentIdentifier) {
        return getMyCandidature(studentIdentifier, studentIdentifier);
    }

    // GET STUDENT CANDIDATURE
    public CandidatureResponse getMyCandidature(String keycloakId, String email) {
        return toResponse(findMyCandidature(keycloakId, email));
    }

    // GET STUDENT CANDIDATURE RECEIPT (PDF)
    public byte[] getMyReceipt(String studentIdentifier) {
        return getMyReceipt(studentIdentifier, studentIdentifier);
    }

    // GET STUDENT CANDIDATURE RECEIPT (PDF)
    public byte[] getMyReceipt(String keycloakId, String email) {
        Candidature candidature = findMyCandidature(keycloakId, email);
        return CandidatureReceiptPdfGenerator.generate(candidature, instanceConfig);
    }

    // CANCEL MY CANDIDATURE (Overload)
    @Transactional
    public void cancelMyCandidature(String studentIdentifier) {
        cancelMyCandidature(studentIdentifier, studentIdentifier);
    }

    // CANCEL MY CANDIDATURE
    @Transactional
    public void cancelMyCandidature(String keycloakId, String email) {

        Candidature candidature = findMyCandidature(keycloakId, email);

        // A confirmed candidature is locked and can no longer be cancelled
        if (Boolean.TRUE.equals(candidature.getFinalized())) {
            throw new IllegalStateException(
                    "Votre candidature a déjà été confirmée et ne peut plus être modifiée."
            );
        }

        // Check if any formation is already processed
        boolean inReviewOrProcessed = candidature.getFormations().stream()
                .anyMatch(f -> f.getStatus() != CandidatureStatus.UNDER_REVIEW);

        if (inReviewOrProcessed) {
            throw new IllegalStateException(
                    "Impossible d'annuler une candidature en cours de traitement ou déjà évaluée."
            );
        }

        candidatureRepository.delete(candidature);
    }

    // ADMIN: CANDIDATE COUNTS PER FILIERE (ALL INSTANCES, INCLUDING EMPTY ONES)
    public List<FiliereCandidatureStats> getFiliereCandidatureStats() {
        Map<Long, Set<Long>> studentIdsByFiliere = new HashMap<>();
        Map<Long, long[]> countsByFiliere = new HashMap<>();

        for (Candidature candidature : candidatureRepository.findAllByOrderByCreatedAtDesc()) {
            Long studentId = candidature.getStudentProfile().getId();

            for (FormationCandidature formation : candidature.getFormations()) {
                for (CandidatureChoix choix : formation.getChoix()) {
                    Long filiereId = choix.getFiliere().getId();

                    studentIdsByFiliere
                            .computeIfAbsent(filiereId, ignored -> new HashSet<>())
                            .add(studentId);

                    long[] counts = countsByFiliere.computeIfAbsent(
                            filiereId, ignored -> new long[3]);

                    switch (choix.effectiveStatus()) {
                        case UNDER_REVIEW -> counts[0]++;
                        case ACCEPTED -> counts[1]++;
                        case REJECTED -> counts[2]++;
                    }
                }
            }
        }

        return filiereRepository.findAllByOrderByFormationTypeAscNameAsc()
                .stream()
                .map(filiere -> {
                    long[] counts = countsByFiliere.getOrDefault(filiere.getId(), new long[3]);
                    Set<Long> studentIds = studentIdsByFiliere.getOrDefault(
                            filiere.getId(), Set.of());

                    return new FiliereCandidatureStats(
                            filiere.getId(),
                            filiere.getName(),
                            filiere.getFormationType(),
                            filiere.isActive(),
                            studentIds.size(),
                            counts[0],
                            counts[1],
                            counts[2]
                    );
                })
                .toList();
    }

    // ADMIN: GET ALL CANDIDATURES (EVERY FORMATION TYPE, SHARED DATABASE)
    public List<AdminCandidatureResponse> getAllCandidatures() {
        return candidatureRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toAdminResponse)
                .toList();
    }

    // PROFESSOR: CANDIDATURES INVOLVING THE GIVEN FILIERES.
    // Only the choices belonging to those filières are exposed: the professor
    // must never see the student's other choices.
    public List<AdminCandidatureResponse> getCandidaturesForFiliereIds(
            Collection<Long> filiereIds) {

        if (filiereIds == null || filiereIds.isEmpty()) {
            return List.of();
        }

        Set<Long> scope = Set.copyOf(filiereIds);

        return candidatureRepository
                .findAllByFiliereIds(filiereIds)
                .stream()
                .map(candidature -> toAdminResponse(candidature, scope))
                .toList();
    }

    // ADMIN: UPDATE FORMATION STATUS (BULK OVERRIDE ON EVERY CHOICE)
    @Transactional
    public FormationCandidatureResponse updateFormationStatus(
            Long formationId,
            CandidatureStatus newStatus,
            String rejectionReason) {

        FormationCandidature formation = formationCandidatureRepository.findById(formationId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Candidature de formation introuvable : " + formationId
                        ));

        String normalizedReason = normalizeRejectionReason(newStatus, rejectionReason);

        // Admins manage every formation type, whichever instance they are
        // connected to (both instances share the same database).
        LocalDateTime decidedAt = LocalDateTime.now();
        for (CandidatureChoix choix : formation.getChoix()) {
            choix.setStatus(newStatus);
            choix.setDecidedAt(decidedAt);
            choix.setDecidedBy(null);
            choix.setRejectionReason(normalizedReason);
        }
        formation.setStatus(newStatus);

        FormationCandidature updated = formationCandidatureRepository.save(formation);

        return toFormationResponse(updated);
    }

    /**
     * A rejection must always be justified. Accepting (or resetting) a choice
     * clears any previous rejection reason.
     */
    public static String normalizeRejectionReason(
            CandidatureStatus status,
            String rejectionReason) {

        if (status != CandidatureStatus.REJECTED) {
            return null;
        }

        if (rejectionReason == null || rejectionReason.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Veuillez indiquer le motif du refus."
            );
        }

        String trimmed = rejectionReason.trim();

        if (trimmed.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le motif du refus ne peut pas dépasser 500 caractères."
            );
        }

        return trimmed;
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

    // FIND THE CANDIDATURE OF THE CURRENT STUDENT FOR THIS INSTANCE AND YEAR
    private Candidature findMyCandidature(String keycloakId, String email) {

        FormationType formationType = instanceConfig.formationType();

        StudentProfile student = findStudentOpt(keycloakId, email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Aucune candidature trouvée"
                        ));

        return candidatureRepository
                .findByStudentProfileIdAndAcademicYearAndFormationType(
                        student.getId(),
                        instanceConfig.academicYear(),
                        formationType
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Aucune candidature trouvée en " + instanceConfig.label()
                                        + " pour l'année universitaire " + instanceConfig.academicYear()
                        ));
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

        if (student.getCinOrPassport() == null || student.getCinOrPassport().trim().isEmpty()) {
            throw new IllegalStateException(
                    "Veuillez compléter votre profil : numéro CIN ou passeport obligatoire."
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
                candidature.getFinalized(),
                candidature.getConfirmedAt(),
                formations
        );
    }

    private FormationCandidatureResponse toFormationResponse(FormationCandidature formation) {
        return toFormationResponse(formation, null);
    }

    /**
     * Builds a formation response.
     *
     * <p>When {@code filiereScope} is provided, only choices in that scope are
     * included and formations without any visible choice are dropped (the
     * caller must filter nulls). The formation status is then derived from the
     * visible choices only so the professor's view is self-consistent.</p>
     */
    private FormationCandidatureResponse toFormationResponse(
            FormationCandidature formation,
            Set<Long> filiereScope) {

        List<CandidatureChoix> orderedChoix = formation.getChoix()
                .stream()
                .filter(choix -> filiereScope == null
                        || filiereScope.contains(choix.getFiliere().getId()))
                .sorted(Comparator.comparing(
                        CandidatureChoix::getOrdre,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .toList();

        if (filiereScope != null && orderedChoix.isEmpty()) {
            return null;
        }

        List<FiliereResponse> filieres = orderedChoix.stream()
                .map(choix -> {
                    Filiere f = choix.getFiliere();
                    return new FiliereResponse(
                            f.getId(),
                            f.getName(),
                            f.getDescription(),
                            f.getFormationType()
                    );
                })
                .toList();

        List<CandidatureChoixResponse> choix = orderedChoix.stream()
                .map(this::toChoiceResponse)
                .toList();

        CandidatureStatus status = filiereScope == null
                ? formation.getStatus()
                : deriveStatus(orderedChoix);

        return new FormationCandidatureResponse(
                formation.getId(),
                formation.getFormationType(),
                status,
                filieres,
                choix
        );
    }

    public CandidatureChoixResponse toChoiceResponse(CandidatureChoix choix) {
        Filiere filiere = choix.getFiliere();

        return new CandidatureChoixResponse(
                choix.getId(),
                filiere.getId(),
                filiere.getName(),
                filiere.getDescription(),
                filiere.getFormationType(),
                choix.getOrdre(),
                choix.effectiveStatus(),
                choix.getRejectionReason(),
                choix.getDecidedAt()
        );
    }

    /**
     * Derives the overall formation status from the individual choice
     * decisions. Legacy choices with a null status count as UNDER_REVIEW.
     */
    public static CandidatureStatus deriveStatus(Collection<CandidatureChoix> choix) {
        if (choix == null || choix.isEmpty()) {
            return CandidatureStatus.UNDER_REVIEW;
        }

        List<CandidatureStatus> statuses = choix.stream()
                .map(CandidatureChoix::effectiveStatus)
                .toList();

        if (statuses.contains(CandidatureStatus.ACCEPTED)) {
            return CandidatureStatus.ACCEPTED;
        }

        if (statuses.contains(CandidatureStatus.UNDER_REVIEW)) {
            return CandidatureStatus.UNDER_REVIEW;
        }

        if (statuses.stream().allMatch(status -> status == CandidatureStatus.REJECTED)) {
            return CandidatureStatus.REJECTED;
        }

        return CandidatureStatus.UNDER_REVIEW;
    }

    private AdminCandidatureResponse toAdminResponse(Candidature candidature) {
        return toAdminResponse(candidature, null);
    }

    private AdminCandidatureResponse toAdminResponse(
            Candidature candidature,
            Set<Long> filiereScope) {

        StudentProfile s = candidature.getStudentProfile();

        List<FormationCandidatureResponse> formations =
                candidature.getFormations()
                        .stream()
                        .map(formation -> toFormationResponse(formation, filiereScope))
                        .filter(Objects::nonNull)
                        .toList();

        return new AdminCandidatureResponse(
                candidature.getId(),
                s != null ? s.getId() : null,
                s != null ? s.getKeycloakId() : null,
                s != null ? s.getFirstName() : null,
                s != null ? s.getLastName() : null,
                s != null ? s.getEmail() : null,
                s != null ? s.getPhone() : null,
                s != null ? s.getCinOrPassport() : null,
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
