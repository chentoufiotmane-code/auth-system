package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureChoixResponse;
import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import com.authplatform.authservice.condidature.entity.CandidatureStatus;
import com.authplatform.authservice.condidature.entity.FormationCandidature;
import com.authplatform.authservice.condidature.repository.CandidatureChoixRepository;
import com.authplatform.authservice.condidature.repository.CandidatureRepository;
import com.authplatform.authservice.condidature.repository.FormationCandidatureRepository;
import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import com.authplatform.authservice.professor.ProfessorProfile;
import com.authplatform.authservice.professor.ProfessorService;
import com.authplatform.authservice.student.StudentProfile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Professor-facing operations. Every method resolves the professor's scope
 * from the database (never from a client-provided filière) and only allows
 * actions on choices belonging to their filières.
 */
@Service
@Transactional(readOnly = true)
public class ProfessorCandidatureService {

    private final ProfessorService professorService;
    private final CandidatureService candidatureService;
    private final CandidatureRepository candidatureRepository;
    private final CandidatureChoixRepository candidatureChoixRepository;
    private final FormationCandidatureRepository formationCandidatureRepository;

    public ProfessorCandidatureService(
            ProfessorService professorService,
            CandidatureService candidatureService,
            CandidatureRepository candidatureRepository,
            CandidatureChoixRepository candidatureChoixRepository,
            FormationCandidatureRepository formationCandidatureRepository) {

        this.professorService = professorService;
        this.candidatureService = candidatureService;
        this.candidatureRepository = candidatureRepository;
        this.candidatureChoixRepository = candidatureChoixRepository;
        this.formationCandidatureRepository = formationCandidatureRepository;
    }

    public List<FiliereResponse> getMyFilieres(String keycloakId) {
        ProfessorProfile professor = professorService.requireActiveProfessor(keycloakId);

        return professor.getFilieres()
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
    }

    public List<AdminCandidatureResponse> getMyCandidatures(String keycloakId) {
        Set<Long> filiereIds = professorService.getFiliereIds(keycloakId);
        return candidatureService.getCandidaturesForFiliereIds(filiereIds);
    }

    @Transactional
    public CandidatureChoixResponse updateChoiceStatus(
            String keycloakId,
            Long choixId,
            CandidatureStatus status,
            String rejectionReason) {

        ProfessorProfile professor = professorService.requireActiveProfessor(keycloakId);
        Set<Long> filiereIds = professor.getFilieres()
                .stream()
                .map(Filiere::getId)
                .collect(java.util.stream.Collectors.toSet());

        CandidatureChoix choix = candidatureChoixRepository.findById(choixId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vœu de candidature introuvable : " + choixId
                ));

        if (!filiereIds.contains(choix.getFiliere().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas décider pour cette filière."
            );
        }

        choix.setStatus(status);
        choix.setDecidedAt(LocalDateTime.now());
        choix.setDecidedBy(professor);
        choix.setRejectionReason(
                CandidatureService.normalizeRejectionReason(status, rejectionReason)
        );
        CandidatureChoix saved = candidatureChoixRepository.save(choix);

        FormationCandidature formation = saved.getFormationCandidature();
        formation.setStatus(CandidatureService.deriveStatus(formation.getChoix()));
        formationCandidatureRepository.save(formation);

        return candidatureService.toChoiceResponse(saved);
    }

    public StudentProfile getCandidateDocument(String keycloakId, Long studentProfileId) {
        Set<Long> filiereIds = professorService.getFiliereIds(keycloakId);

        long matchingCandidatures =
                candidatureRepository.countByStudentProfileIdAndFiliereIds(
                        studentProfileId,
                        filiereIds
                );

        if (matchingCandidatures == 0) {
            // Do not reveal whether the student exists outside the professor's scope.
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Aucun dossier de candidature accessible pour cet étudiant."
            );
        }

        return candidatureService.getCandidateDocument(studentProfileId);
    }
}
