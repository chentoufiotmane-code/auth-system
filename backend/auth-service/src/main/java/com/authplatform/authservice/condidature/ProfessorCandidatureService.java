package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureBundleExport;
import com.authplatform.authservice.condidature.dto.ExcelExport;
import com.authplatform.authservice.condidature.repository.CandidatureRepository;
import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import com.authplatform.authservice.professor.ProfessorProfile;
import com.authplatform.authservice.professor.ProfessorService;
import com.authplatform.authservice.student.StudentProfile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Professor-facing operations. Every method resolves the professor's scope
 * from the database (never from a client-provided filière) so a professor can
 * only consult and export candidates of their own filières.
 */
@Service
@Transactional(readOnly = true)
public class ProfessorCandidatureService {

    private final ProfessorService professorService;
    private final CandidatureService candidatureService;
    private final CandidatureRepository candidatureRepository;

    public ProfessorCandidatureService(
            ProfessorService professorService,
            CandidatureService candidatureService,
            CandidatureRepository candidatureRepository) {

        this.professorService = professorService;
        this.candidatureService = candidatureService;
        this.candidatureRepository = candidatureRepository;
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

    // DOWNLOAD THE CANDIDATE LIST OF ONE OF THE PROFESSOR'S FILIERES
    public ExcelExport exportFiliereCandidates(String keycloakId, Long filiereId) {
        Set<Long> filiereIds = professorService.getFiliereIds(keycloakId);

        if (!filiereIds.contains(filiereId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas exporter la liste de cette filière."
            );
        }

        return candidatureService.exportFiliereCandidates(filiereId);
    }

    // DOWNLOAD THE EXCEL LIST AND ALL PDF DOSSIERS OF ONE OF THE PROFESSOR'S FILIERES
    public CandidatureBundleExport exportFiliereBundle(String keycloakId, Long filiereId) {
        Set<Long> filiereIds = professorService.getFiliereIds(keycloakId);

        if (!filiereIds.contains(filiereId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas exporter la liste de cette filière."
            );
        }

        return candidatureService.exportFiliereBundle(filiereId);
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
