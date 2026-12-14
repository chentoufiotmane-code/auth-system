package com.authplatform.authservice.student;

import com.authplatform.authservice.student.dto.StudentProfileRequest;
import com.authplatform.authservice.student.dto.StudentProfileResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentProfileServiceTest {

    private static final String KEYCLOAK_ID = "kc-student-1";

    @Mock
    private StudentProfileRepository repository;

    private StudentProfileService service;

    @BeforeEach
    void setUp() {
        service = new StudentProfileService(repository, new StudentProfileMapper());
    }

    private StudentProfile completeProfile() {
        StudentProfile profile = new StudentProfile();
        profile.setKeycloakId(KEYCLOAK_ID);
        profile.setFirstName("Ahmed");
        profile.setLastName("Benali");
        profile.setEmail("etudiant@test.com");
        profile.setCinOrPassport("AB123456");
        profile.setDiplomaType(DiplomaType.DUT);
        profile.setDocumentName("dossier.pdf");
        profile.setDocumentData(new byte[]{1, 2, 3});
        profile.setFinalized(false);
        return profile;
    }

    @Test
    @DisplayName("Confirming a profile locks it and records the confirmation time")
    void confirmMyProfile_CompleteProfile_Finalizes() {
        StudentProfile profile = completeProfile();

        when(repository.findByKeycloakId(KEYCLOAK_ID))
                .thenReturn(Optional.of(profile));
        when(repository.save(any(StudentProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StudentProfileResponse response = service.confirmMyProfile(KEYCLOAK_ID);

        assertTrue(response.finalized());
        assertNotNull(response.confirmedAt());
        assertTrue(profile.getFinalized());
        verify(repository).save(profile);
    }

    @Test
    @DisplayName("A finalized profile can no longer be updated")
    void updateMyProfile_FinalizedProfile_ThrowsConflict() {
        StudentProfile profile = completeProfile();
        profile.setFinalized(true);

        when(repository.findByKeycloakId(KEYCLOAK_ID))
                .thenReturn(Optional.of(profile));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateMyProfile(KEYCLOAK_ID, validRequest())
        );

        assertEquals(409, exception.getStatusCode().value());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("A profile without a CIN or passport number cannot be confirmed")
    void confirmMyProfile_MissingCin_ThrowsBadRequest() {
        StudentProfile profile = completeProfile();
        profile.setCinOrPassport("  ");

        when(repository.findByKeycloakId(KEYCLOAK_ID))
                .thenReturn(Optional.of(profile));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.confirmMyProfile(KEYCLOAK_ID)
        );

        assertEquals(400, exception.getStatusCode().value());
        verify(repository, never()).save(any());
    }

    private StudentProfileRequest validRequest() {
        return new StudentProfileRequest(
                "Ahmed",
                "Benali",
                "etudiant@test.com",
                "0600000000",
                "AB123456",
                null,
                "Casablanca",
                DiplomaType.DUT,
                "Génie informatique",
                "OFPPT",
                2024,
                null,
                null
        );
    }
}
