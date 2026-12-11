package com.authplatform.authservice.professor;

import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.filiere.FiliereRepository;
import com.authplatform.authservice.professor.dto.ProfessorCreateRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfessorServiceTest {

    @Mock
    private ProfessorProfileRepository professorRepository;

    @Mock
    private FiliereRepository filiereRepository;

    @Mock
    private KeycloakAdminService keycloakAdminService;

    @InjectMocks
    private ProfessorService professorService;

    @Test
    @DisplayName("A professor cannot be assigned more than two filières")
    void create_MoreThanTwoFilieres_Throws() {
        ProfessorCreateRequest request = new ProfessorCreateRequest(
                "Samir", "Benali", "samir@univ.dz", "password123",
                List.of(1L, 2L, 3L)
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> professorService.create(request)
        );

        assertTrue(exception.getMessage().contains("2 filières"));
        verifyNoInteractions(keycloakAdminService);
        verify(professorRepository, never()).save(any());
    }

    @Test
    @DisplayName("The email must be unique")
    void create_DuplicateEmail_Throws() {
        when(professorRepository.existsByEmailIgnoreCase("samir@univ.dz"))
                .thenReturn(true);

        ProfessorCreateRequest request = new ProfessorCreateRequest(
                "Samir", "Benali", "samir@univ.dz", "password123",
                List.of(1L)
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> professorService.create(request)
        );

        assertTrue(exception.getMessage().contains("existe déjà"));
        verifyNoInteractions(keycloakAdminService);
    }

    @Test
    @DisplayName("At least one filière is required")
    void create_NoFiliere_Throws() {
        ProfessorCreateRequest request = new ProfessorCreateRequest(
                "Samir", "Benali", "samir@univ.dz", "password123", List.of()
        );

        assertThrows(IllegalArgumentException.class,
                () -> professorService.create(request));
        verifyNoInteractions(keycloakAdminService);
    }

    @Test
    @DisplayName("A valid professor is created in Keycloak and locally")
    void create_ValidProfessor_Succeeds() {
        Filiere filiere = new Filiere("Génie Logiciel", "Desc", FormationType.INITIALE);
        filiere.setId(1L);

        when(professorRepository.existsByEmailIgnoreCase("samir@univ.dz"))
                .thenReturn(false);
        when(filiereRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(filiere));
        when(keycloakAdminService.createUser(
                anyString(), anyString(), anyString(), anyString()))
                .thenReturn("kc-1");
        when(professorRepository.save(any(ProfessorProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = professorService.create(new ProfessorCreateRequest(
                "Samir", "Benali", "Samir@Univ.dz", "password123",
                List.of(1L)
        ));

        assertEquals("kc-1", response.keycloakId());
        assertEquals("samir@univ.dz", response.email());
        assertEquals(1, response.filieres().size());
        assertTrue(response.active());
        verify(keycloakAdminService)
                .assignRealmRole("kc-1", KeycloakAdminService.PROFESSOR_ROLE);
    }
}
