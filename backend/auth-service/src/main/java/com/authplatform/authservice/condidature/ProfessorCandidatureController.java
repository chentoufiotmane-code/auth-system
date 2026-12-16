package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureBundleExport;
import com.authplatform.authservice.condidature.dto.ExcelExport;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import com.authplatform.authservice.student.StudentProfile;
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

    private static final MediaType EXCEL_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private static final MediaType ZIP_TYPE = MediaType.parseMediaType("application/zip");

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

    // DOWNLOAD THE CANDIDATE LIST OF ONE OF THE PROFESSOR'S FILIERES
    @GetMapping("/candidatures/export/{filiereId}")
    public ResponseEntity<byte[]> exportFiliereCandidates(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long filiereId) {

        ExcelExport export = professorCandidatureService.exportFiliereCandidates(
                jwt.getSubject(),
                filiereId
        );

        return ResponseEntity.ok()
                .contentType(EXCEL_TYPE)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(export.fileName())
                                .build()
                                .toString()
                )
                .body(export.content());
    }

    // DOWNLOAD THE EXCEL LIST AND ALL PDF DOSSIERS OF ONE OF THE PROFESSOR'S FILIERES
    @GetMapping("/candidatures/export/{filiereId}/avec-dossiers")
    public ResponseEntity<byte[]> exportFiliereBundle(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long filiereId) {

        CandidatureBundleExport export =
                professorCandidatureService.exportFiliereBundle(
                        jwt.getSubject(),
                        filiereId
                );

        return ResponseEntity.ok()
                .contentType(ZIP_TYPE)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(export.fileName())
                                .build()
                                .toString()
                )
                .body(export.content());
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
