package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureChoixResponse;
import com.authplatform.authservice.condidature.dto.StatusUpdateRequest;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import com.authplatform.authservice.student.StudentProfile;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/professeur")
public class ProfessorCandidatureController {

    private final ProfessorCandidatureService professorCandidatureService;

    public ProfessorCandidatureController(
            ProfessorCandidatureService professorCandidatureService) {
        this.professorCandidatureService = professorCandidatureService;
    }

    @GetMapping("/mes-filieres")
    public List<FiliereResponse> getMyFilieres(@AuthenticationPrincipal Jwt jwt) {
        return professorCandidatureService.getMyFilieres(jwt.getSubject());
    }

    @GetMapping("/candidatures")
    public List<AdminCandidatureResponse> getMyCandidatures(
            @AuthenticationPrincipal Jwt jwt) {
        return professorCandidatureService.getMyCandidatures(jwt.getSubject());
    }

    @PatchMapping("/candidatures/choix/{choixId}/statut")
    public CandidatureChoixResponse updateChoiceStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long choixId,
            @Valid @RequestBody StatusUpdateRequest request) {

        return professorCandidatureService.updateChoiceStatus(
                jwt.getSubject(),
                choixId,
                request.status(),
                request.rejectionReason()
        );
    }

    @GetMapping("/candidatures/document/{studentId}")
    public ResponseEntity<byte[]> getStudentDocument(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long studentId) {

        StudentProfile profile = professorCandidatureService.getCandidateDocument(
                jwt.getSubject(),
                studentId
        );

        String filename = profile.getDocumentName() != null
                ? profile.getDocumentName()
                : "dossier-etudiant.pdf";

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
