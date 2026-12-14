package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.FiliereCandidatureStats;
import com.authplatform.authservice.condidature.dto.FormationCandidatureResponse;
import com.authplatform.authservice.condidature.dto.StatusUpdateRequest;
import com.authplatform.authservice.student.StudentProfile;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/candidatures")
public class AdminCandidatureController {

    private final CandidatureService candidatureService;

    public AdminCandidatureController(CandidatureService candidatureService) {
        this.candidatureService = candidatureService;
    }

    // LIST ALL CANDIDATURES
    @GetMapping
    public List<AdminCandidatureResponse> getAllCandidatures() {
        return candidatureService.getAllCandidatures();
    }

    // CANDIDATE COUNTS PER FILIERE (GLOBAL, ALL FORMATION TYPES)
    @GetMapping("/stats/filieres")
    public List<FiliereCandidatureStats> getFiliereStats() {
        return candidatureService.getFiliereCandidatureStats();
    }

    // UPDATE FORMATION STATUS
    @PatchMapping("/{formationId}/status")
    public FormationCandidatureResponse updateFormationStatus(
            @PathVariable Long formationId,
            @Valid @RequestBody StatusUpdateRequest request) {

        return candidatureService.updateFormationStatus(
                formationId,
                request.status(),
                request.rejectionReason()
        );
    }

    // GET STUDENT DOCUMENT (PDF)
    @GetMapping("/document/{studentId}")
    public ResponseEntity<byte[]> getStudentDocument(@PathVariable Long studentId) {
        StudentProfile profile = candidatureService.getCandidateDocument(studentId);

        String filename = profile.getDocumentName() != null ? profile.getDocumentName() : "dossier-etudiant.pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(filename)
                                .build()
                                .toString()
                )
                .body(profile.getDocumentData());
    }
}
