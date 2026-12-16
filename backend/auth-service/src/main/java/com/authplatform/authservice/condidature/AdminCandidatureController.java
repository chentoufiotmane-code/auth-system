package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.AdminCandidatureResponse;
import com.authplatform.authservice.condidature.dto.CandidatureBundleExport;
import com.authplatform.authservice.condidature.dto.ExcelExport;
import com.authplatform.authservice.condidature.dto.FiliereCandidatureStats;
import com.authplatform.authservice.student.StudentProfile;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/candidatures")
public class AdminCandidatureController {

    private static final MediaType EXCEL_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private static final MediaType ZIP_TYPE = MediaType.parseMediaType("application/zip");

    private final CandidatureService candidatureService;

    public AdminCandidatureController(CandidatureService candidatureService) {
        this.candidatureService = candidatureService;
    }

    @GetMapping
    public List<AdminCandidatureResponse> getAllCandidatures() {
        return candidatureService.getAllCandidatures();
    }

    // CANDIDATE COUNTS PER FILIERE (GLOBAL, ALL FORMATION TYPES)
    @GetMapping("/stats/filieres")
    public List<FiliereCandidatureStats> getFiliereStats() {
        return candidatureService.getFiliereCandidatureStats();
    }

    // DOWNLOAD THE CANDIDATE LIST OF A FILIERE (.xlsx)
    @GetMapping("/export/{filiereId}")
    public ResponseEntity<byte[]> exportFiliereCandidates(
            @PathVariable Long filiereId) {

        ExcelExport export = candidatureService.exportFiliereCandidates(filiereId);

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

    // DOWNLOAD THE EXCEL LIST AND ALL PDF DOSSIERS OF A FILIERE (.zip)
    @GetMapping("/export/{filiereId}/avec-dossiers")
    public ResponseEntity<byte[]> exportFiliereBundle(
            @PathVariable Long filiereId) {

        CandidatureBundleExport export =
                candidatureService.exportFiliereBundle(filiereId);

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

    // GET STUDENT DOCUMENT (PDF)
    @GetMapping("/document/{studentId}")
    public ResponseEntity<byte[]> getStudentDocument(@PathVariable Long studentId) {
        StudentProfile profile = candidatureService.getCandidateDocument(studentId);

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
