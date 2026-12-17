package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureBundleExport;
import com.authplatform.authservice.condidature.dto.CandidatureChoixResponse;
import com.authplatform.authservice.condidature.dto.CandidatureRequest;
import com.authplatform.authservice.condidature.dto.CandidatureResponse;
import com.authplatform.authservice.condidature.dto.ExcelExport;
import com.authplatform.authservice.condidature.dto.FiliereCandidatureStats;
import com.authplatform.authservice.condidature.dto.FormationCandidatureResponse;
import com.authplatform.authservice.condidature.entity.Candidature;
import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import com.authplatform.authservice.condidature.entity.FormationCandidature;
import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.condidature.repository.CandidatureRepository;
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
    private final FiliereRepository filiereRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final InstanceConfig instanceConfig;

    public CandidatureService(
            CandidatureRepository candidatureRepository,
            FiliereRepository filiereRepository,
            StudentProfileRepository studentProfileRepository,
            InstanceConfig instanceConfig) {

        this.candidatureRepository = candidatureRepository;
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

        // 4. The legal notice must be accepted for new submissions
        if (!request.legalNoticeAccepted()) {
            throw new IllegalArgumentException(
                    "Vous devez accepter les mentions légales pour confirmer votre candidature"
            );
        }

        // 5. Validate the filiere selection (1 to 3 distinct filieres)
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

        // 6. Load and validate the filieres (they must belong to this instance)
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

            formation.addChoix(choix);
        }

        candidature.addFormation(formation);

        // 7. Confirming the choices: they become final and locked
        LocalDateTime now = LocalDateTime.now();
        candidature.setFinalized(true);
        candidature.setConfirmedAt(now);
        candidature.setLegalNoticeAccepted(true);
        candidature.setLegalNoticeAcceptedAt(now);

        // 8. Save the complete candidature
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

        candidatureRepository.delete(candidature);
    }

    // ADMIN: CANDIDATE COUNTS PER FILIERE (ALL INSTANCES, INCLUDING EMPTY ONES)
    public List<FiliereCandidatureStats> getFiliereCandidatureStats() {
        Map<Long, Set<Long>> studentIdsByFiliere = new HashMap<>();

        for (Candidature candidature : candidatureRepository.findAllByOrderByCreatedAtDesc()) {
            if (candidature.getStudentProfile() == null) {
                continue;
            }
            Long studentId = candidature.getStudentProfile().getId();

            for (FormationCandidature formation : candidature.getFormations()) {
                for (CandidatureChoix choix : formation.getChoix()) {
                    studentIdsByFiliere
                            .computeIfAbsent(choix.getFiliere().getId(), ignored -> new HashSet<>())
                            .add(studentId);
                }
            }
        }

        return filiereRepository.findAllByOrderByFormationTypeAscNameAsc()
                .stream()
                .map(filiere -> new FiliereCandidatureStats(
                        filiere.getId(),
                        filiere.getName(),
                        filiere.getFormationType(),
                        filiere.isActive(),
                        studentIdsByFiliere.getOrDefault(filiere.getId(), Set.of()).size()
                ))
                .toList();
    }

    // ADMIN: DOWNLOAD THE CANDIDATE LIST OF ONE FILIERE AS AN EXCEL FILE
    public ExcelExport exportFiliereCandidates(Long filiereId) {
        Filiere filiere = filiereRepository.findById(filiereId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Filière introuvable : " + filiereId
                ));

        List<AdminCandidatureResponse> candidatures =
                candidatureRepository.findAllByFiliereId(filiereId)
                        .stream()
                        .map(this::toAdminResponse)
                        .toList();

        byte[] content = CandidatureExcelExporter.generate(
                candidatures,
                filiere.getId(),
                filiere.getName(),
                filiere.getFormationType(),
                instanceConfig.academicYear()
        );

        String safeName = filiere.getName()
                .replaceAll("[^\\p{L}\\p{N}_-]+", "_");
        String fileName = "candidats-" + safeName + "-"
                + instanceConfig.academicYear() + ".xlsx";

        return new ExcelExport(fileName, content);
    }

    // ADMIN: DOWNLOAD THE EXCEL LIST AND ALL PDF DOSSIERS OF ONE FILIERE
    public CandidatureBundleExport exportFiliereBundle(Long filiereId) {
        ExcelExport excel = exportFiliereCandidates(filiereId);

        Filiere filiere = filiereRepository.findById(filiereId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Filière introuvable : " + filiereId
                ));

        Map<String, byte[]> documents = new LinkedHashMap<>();
        for (Candidature candidature
                : candidatureRepository.findAllByFiliereId(filiereId)) {

            AdminCandidatureResponse response = toAdminResponse(candidature);
            if (!response.hasDocument()) {
                continue;
            }

            String documentPath = CandidatureExcelExporter.documentFileName(response);
            StudentProfile student = candidature.getStudentProfile();
            if (student != null
                    && student.getDocumentData() != null
                    && student.getDocumentData().length > 0) {
                documents.putIfAbsent(documentPath, student.getDocumentData());
            }
        }

        String zipName = excel.fileName().replaceFirst("\\.xlsx$", "") + "-avec-dossiers.zip";

        return new CandidatureBundleExport(
                zipName,
                CandidatureBundleExporter.generate(
                        excel.fileName(), excel.content(), documents)
        );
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
     * caller filters nulls).</p>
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

        return new FormationCandidatureResponse(
                formation.getId(),
                formation.getFormationType(),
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
                choix.getOrdre()
        );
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
