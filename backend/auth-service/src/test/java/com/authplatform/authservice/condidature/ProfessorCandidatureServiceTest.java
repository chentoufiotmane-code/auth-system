package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.ExcelExport;
import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.condidature.repository.CandidatureRepository;
import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.professor.ProfessorProfile;
import com.authplatform.authservice.professor.ProfessorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfessorCandidatureServiceTest {

    @Mock
    private ProfessorService professorService;

    @Mock
    private CandidatureService candidatureService;

    @Mock
    private CandidatureRepository candidatureRepository;

    @InjectMocks
    private ProfessorCandidatureService professorCandidatureService;

    private Filiere ownedFiliere;
    private Filiere foreignFiliere;
    private ProfessorProfile professor;

    @BeforeEach
    void setUp() {
        ownedFiliere = new Filiere("Génie Logiciel", "Desc", FormationType.INITIALE);
        ownedFiliere.setId(10L);

        foreignFiliere = new Filiere("IA & Data Science", "Desc", FormationType.INITIALE);
        foreignFiliere.setId(20L);

        professor = new ProfessorProfile();
        professor.setKeycloakId("prof-1");
        professor.setActive(true);
        professor.setFilieres(Set.of(ownedFiliere));
    }

    @Test
    @DisplayName("A professor without filières sees no candidature")
    void getMyCandidatures_NoFilieres_ReturnsEmpty() {
        when(professorService.getFiliereIds("prof-1")).thenReturn(Set.of());
        when(candidatureService.getCandidaturesForFiliereIds(Set.of()))
                .thenReturn(List.of());

        var result = professorCandidatureService.getMyCandidatures("prof-1");

        assertTrue(result.isEmpty());
        verify(candidatureService).getCandidaturesForFiliereIds(Set.of());
        verify(candidatureRepository, never()).findAllByFiliereIds(anySet());
    }

    @Test
    @DisplayName("A professor cannot export the list of a filière outside their scope")
    void exportFiliereCandidates_ForeignFiliere_Forbidden() {
        when(professorService.getFiliereIds("prof-1"))
                .thenReturn(Set.of(ownedFiliere.getId()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> professorCandidatureService.exportFiliereCandidates(
                        "prof-1", foreignFiliere.getId())
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(candidatureService, never()).exportFiliereCandidates(any());
    }

    @Test
    @DisplayName("A professor can export the candidate list of one of their filières")
    void exportFiliereCandidates_OwnFiliere_Delegates() {
        ExcelExport export = new ExcelExport("candidats.xlsx", new byte[]{1, 2, 3});
        when(professorService.getFiliereIds("prof-1"))
                .thenReturn(Set.of(ownedFiliere.getId()));
        when(candidatureService.exportFiliereCandidates(ownedFiliere.getId()))
                .thenReturn(export);

        var result = professorCandidatureService.exportFiliereCandidates(
                "prof-1", ownedFiliere.getId());

        assertSame(export, result);
        verify(candidatureService).exportFiliereCandidates(ownedFiliere.getId());
    }

    @Test
    @DisplayName("A professor cannot open a dossier outside their scope")
    void getCandidateDocument_ForeignScope_NotFound() {
        when(professorService.getFiliereIds("prof-1"))
                .thenReturn(Set.of(ownedFiliere.getId()));
        when(candidatureRepository.countByStudentProfileIdAndFiliereIds(
                99L, Set.of(ownedFiliere.getId())))
                .thenReturn(0L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> professorCandidatureService.getCandidateDocument("prof-1", 99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(candidatureService, never()).getCandidateDocument(any());
    }
}
