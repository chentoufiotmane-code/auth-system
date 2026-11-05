package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.CandidatureRequest;
import com.authplatform.authservice.condidature.dto.CandidatureResponse;
import com.authplatform.authservice.condidature.dto.FormationCandidatureRequest;
import com.authplatform.authservice.condidature.entity.Candidature;
import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.condidature.repository.CandidatureRepository;
import com.authplatform.authservice.condidature.repository.FormationCandidatureRepository;
import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.filiere.FiliereRepository;
import com.authplatform.authservice.student.DiplomaType;
import com.authplatform.authservice.student.StudentProfile;
import com.authplatform.authservice.student.StudentProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidatureServiceTest {

    @Mock
    private CandidatureRepository candidatureRepository;

    @Mock
    private FormationCandidatureRepository formationCandidatureRepository;

    @Mock
    private FiliereRepository filiereRepository;

    @Mock
    private StudentProfileRepository studentProfileRepository;

    @InjectMocks
    private CandidatureService candidatureService;

    private StudentProfile completeProfile;
    private Filiere filiereInitiale;
    private Filiere filiereAmenage;
    private Filiere filiereBoth;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(candidatureService, "academicYear", "2025-2026");

        completeProfile = new StudentProfile();
        ReflectionTestUtils.setField(completeProfile, "id", 1L);
        completeProfile.setEmail("etudiant@test.com");
        completeProfile.setFirstName("Ahmed");
        completeProfile.setLastName("Benali");
        completeProfile.setDiplomaType(DiplomaType.DUT);
        completeProfile.setDocumentData(new byte[]{1, 2, 3});
        completeProfile.setDocumentName("dossier.pdf");

        filiereInitiale = new Filiere("Génie Logiciel", "Description");
        filiereInitiale.setId(10L);
        filiereInitiale.setActive(true);
        filiereInitiale.setInitialeAvailable(true);
        filiereInitiale.setAmenageAvailable(false);

        filiereAmenage = new Filiere("Management SI", "Description");
        filiereAmenage.setId(20L);
        filiereAmenage.setActive(true);
        filiereAmenage.setInitialeAvailable(false);
        filiereAmenage.setAmenageAvailable(true);

        filiereBoth = new Filiere("IA & Data Science", "Description");
        filiereBoth.setId(30L);
        filiereBoth.setActive(true);
        filiereBoth.setInitialeAvailable(true);
        filiereBoth.setAmenageAvailable(true);
    }

    @Test
    @DisplayName("Should successfully apply for only Formation Initiale with up to 3 filieres")
    void testSubmitCandidature_FormationInitialeOnly() {
        when(studentProfileRepository.findByEmail("etudiant@test.com"))
                .thenReturn(Optional.of(completeProfile));
        when(candidatureRepository.existsByStudentProfileIdAndAcademicYear(1L, "2025-2026"))
                .thenReturn(false);
        when(filiereRepository.findAllById(any()))
                .thenReturn(List.of(filiereInitiale, filiereBoth));
        when(candidatureRepository.save(any(Candidature.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        CandidatureRequest request = new CandidatureRequest(
                List.of(new FormationCandidatureRequest(FormationType.INITIALE, List.of(10L, 30L)))
        );

        CandidatureResponse response = candidatureService.submitCandidature("etudiant@test.com", request);

        assertNotNull(response);
        assertEquals("2025-2026", response.academicYear());
        assertEquals(1, response.formations().size());
        assertEquals(FormationType.INITIALE, response.formations().get(0).formationType());
        assertEquals(2, response.formations().get(0).filieres().size());
    }

    @Test
    @DisplayName("Should successfully apply for only Formation Temps Amenage")
    void testSubmitCandidature_FormationTempsAmenageOnly() {
        when(studentProfileRepository.findByEmail("etudiant@test.com"))
                .thenReturn(Optional.of(completeProfile));
        when(candidatureRepository.existsByStudentProfileIdAndAcademicYear(1L, "2025-2026"))
                .thenReturn(false);
        when(filiereRepository.findAllById(any()))
                .thenReturn(List.of(filiereAmenage));
        when(candidatureRepository.save(any(Candidature.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        CandidatureRequest request = new CandidatureRequest(
                List.of(new FormationCandidatureRequest(FormationType.TEMPS_AMENAGE, List.of(20L)))
        );

        CandidatureResponse response = candidatureService.submitCandidature("etudiant@test.com", request);

        assertNotNull(response);
        assertEquals(1, response.formations().size());
        assertEquals(FormationType.TEMPS_AMENAGE, response.formations().get(0).formationType());
    }

    @Test
    @DisplayName("Should successfully apply for both Formation Initiale AND Temps Amenage")
    void testSubmitCandidature_BothFormations() {
        when(studentProfileRepository.findByEmail("etudiant@test.com"))
                .thenReturn(Optional.of(completeProfile));
        when(candidatureRepository.existsByStudentProfileIdAndAcademicYear(1L, "2025-2026"))
                .thenReturn(false);
        when(filiereRepository.findAllById(any()))
                .thenReturn(List.of(filiereInitiale, filiereBoth, filiereAmenage));
        when(candidatureRepository.save(any(Candidature.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        CandidatureRequest request = new CandidatureRequest(
                List.of(
                        new FormationCandidatureRequest(FormationType.INITIALE, List.of(10L, 30L)),
                        new FormationCandidatureRequest(FormationType.TEMPS_AMENAGE, List.of(20L, 30L))
                )
        );

        CandidatureResponse response = candidatureService.submitCandidature("etudiant@test.com", request);

        assertNotNull(response);
        assertEquals(2, response.formations().size());
    }

    @Test
    @DisplayName("Should throw exception when student selects more than 3 filieres for a formation")
    void testSubmitCandidature_MoreThanThreeFilieres_ThrowsException() {
        when(studentProfileRepository.findByEmail("etudiant@test.com"))
                .thenReturn(Optional.of(completeProfile));
        when(candidatureRepository.existsByStudentProfileIdAndAcademicYear(1L, "2025-2026"))
                .thenReturn(false);

        CandidatureRequest request = new CandidatureRequest(
                List.of(new FormationCandidatureRequest(FormationType.INITIALE, List.of(1L, 2L, 3L, 4L)))
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> candidatureService.submitCandidature("etudiant@test.com", request)
        );
        assertTrue(ex.getMessage().contains("plus de 3 filières"));
    }

    @Test
    @DisplayName("Should throw exception when student profile is missing uploaded document")
    void testSubmitCandidature_MissingDocument_ThrowsException() {
        completeProfile.setDocumentData(null);
        when(studentProfileRepository.findByEmail("etudiant@test.com"))
                .thenReturn(Optional.of(completeProfile));

        CandidatureRequest request = new CandidatureRequest(
                List.of(new FormationCandidatureRequest(FormationType.INITIALE, List.of(10L)))
        );

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> candidatureService.submitCandidature("etudiant@test.com", request)
        );
        assertTrue(ex.getMessage().contains("dossier justificatif"));
    }

    @Test
    @DisplayName("Should throw exception if filiere is not available for chosen formation type")
    void testSubmitCandidature_FiliereNotAvailableForFormation_ThrowsException() {
        when(studentProfileRepository.findByEmail("etudiant@test.com"))
                .thenReturn(Optional.of(completeProfile));
        when(candidatureRepository.existsByStudentProfileIdAndAcademicYear(1L, "2025-2026"))
                .thenReturn(false);
        // filiereAmenage is NOT available for INITIALE
        when(filiereRepository.findAllById(any()))
                .thenReturn(List.of(filiereAmenage));

        CandidatureRequest request = new CandidatureRequest(
                List.of(new FormationCandidatureRequest(FormationType.INITIALE, List.of(20L)))
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> candidatureService.submitCandidature("etudiant@test.com", request)
        );
        assertTrue(ex.getMessage().contains("n'est pas ouverte"));
    }
}
