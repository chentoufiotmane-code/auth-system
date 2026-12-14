package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.entity.CandidatureStatus;
import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.condidature.repository.CandidatureChoixRepository;
import com.authplatform.authservice.condidature.repository.CandidatureRepository;
import com.authplatform.authservice.condidature.repository.FormationCandidatureRepository;
import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.professor.ProfessorProfile;
import com.authplatform.authservice.professor.ProfessorService;
import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import com.authplatform.authservice.condidature.entity.FormationCandidature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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

    @Mock
    private CandidatureChoixRepository candidatureChoixRepository;

    @Mock
    private FormationCandidatureRepository formationCandidatureRepository;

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
    @DisplayName("A professor cannot decide for a filière outside their scope")
    void updateChoiceStatus_ForeignFiliere_Forbidden() {
        CandidatureChoix choix = choixOf(foreignFiliere, CandidatureStatus.UNDER_REVIEW);

        when(professorService.requireActiveProfessor("prof-1")).thenReturn(professor);
        when(candidatureChoixRepository.findById(1L)).thenReturn(Optional.of(choix));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> professorCandidatureService.updateChoiceStatus(
                        "prof-1", 1L, CandidatureStatus.ACCEPTED, null)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(candidatureChoixRepository, never()).save(any());
    }

    @Test
    @DisplayName("A decision updates the choice and derives the overall formation status")
    void updateChoiceStatus_OwnFiliere_UpdatesDerivedStatus() {
        FormationCandidature formation = new FormationCandidature();
        formation.setFormationType(FormationType.INITIALE);
        formation.setStatus(CandidatureStatus.UNDER_REVIEW);

        CandidatureChoix choix = choixOf(ownedFiliere, CandidatureStatus.UNDER_REVIEW);
        formation.addChoix(choix);

        when(professorService.requireActiveProfessor("prof-1")).thenReturn(professor);
        when(candidatureChoixRepository.findById(1L)).thenReturn(Optional.of(choix));
        when(candidatureChoixRepository.save(choix)).thenReturn(choix);
        when(candidatureService.toChoiceResponse(choix))
                .thenReturn(null);

        professorCandidatureService.updateChoiceStatus(
                "prof-1", 1L, CandidatureStatus.ACCEPTED, null);

        assertEquals(CandidatureStatus.ACCEPTED, choix.getStatus());
        assertEquals(professor, choix.getDecidedBy());
        assertNotNull(choix.getDecidedAt());
        assertEquals(CandidatureStatus.ACCEPTED, formation.getStatus());
        verify(formationCandidatureRepository).save(formation);
    }

    @Test
    @DisplayName("A professor without filières sees no candidature")
    void getMyCandidatures_NoFilieres_ReturnsEmpty() {
        when(professorService.getFiliereIds("prof-1")).thenReturn(Set.of());
        when(candidatureService.getCandidaturesForFiliereIds(Set.of()))
                .thenReturn(java.util.List.of());

        var result = professorCandidatureService.getMyCandidatures("prof-1");

        assertTrue(result.isEmpty());
        verify(candidatureService).getCandidaturesForFiliereIds(Set.of());
        verify(candidatureRepository, never()).findAllByFiliereIds(anySet());
    }

    @Test
    @DisplayName("Rejecting a choice without a reason is refused")
    void updateChoiceStatus_RejectWithoutReason_ThrowsBadRequest() {
        FormationCandidature formation = new FormationCandidature();
        formation.setFormationType(FormationType.INITIALE);
        formation.setStatus(CandidatureStatus.UNDER_REVIEW);

        CandidatureChoix choix = choixOf(ownedFiliere, CandidatureStatus.UNDER_REVIEW);
        formation.addChoix(choix);

        when(professorService.requireActiveProfessor("prof-1")).thenReturn(professor);
        when(candidatureChoixRepository.findById(1L)).thenReturn(Optional.of(choix));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> professorCandidatureService.updateChoiceStatus(
                        "prof-1", 1L, CandidatureStatus.REJECTED, "   ")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(candidatureChoixRepository, never()).save(any());
    }

    @Test
    @DisplayName("A rejection stores its reason and a later accept clears it")
    void updateChoiceStatus_RejectThenAccept_ManagesReason() {
        FormationCandidature formation = new FormationCandidature();
        formation.setFormationType(FormationType.INITIALE);
        formation.setStatus(CandidatureStatus.UNDER_REVIEW);

        CandidatureChoix choix = choixOf(ownedFiliere, CandidatureStatus.UNDER_REVIEW);
        formation.addChoix(choix);

        when(professorService.requireActiveProfessor("prof-1")).thenReturn(professor);
        when(candidatureChoixRepository.findById(1L)).thenReturn(Optional.of(choix));
        when(candidatureChoixRepository.save(choix)).thenReturn(choix);
        when(candidatureService.toChoiceResponse(choix)).thenReturn(null);

        professorCandidatureService.updateChoiceStatus(
                "prof-1", 1L, CandidatureStatus.REJECTED, "  Dossier incomplet  ");

        assertEquals(CandidatureStatus.REJECTED, choix.getStatus());
        assertEquals("Dossier incomplet", choix.getRejectionReason());

        professorCandidatureService.updateChoiceStatus(
                "prof-1", 1L, CandidatureStatus.ACCEPTED, null);

        assertEquals(CandidatureStatus.ACCEPTED, choix.getStatus());
        assertNull(choix.getRejectionReason());
    }

    private CandidatureChoix choixOf(Filiere filiere, CandidatureStatus status) {
        CandidatureChoix choix = new CandidatureChoix();
        choix.setFiliere(filiere);
        choix.setOrdre(1);
        choix.setStatus(status);
        org.springframework.test.util.ReflectionTestUtils.setField(choix, "id", 1L);
        return choix;
    }
}
