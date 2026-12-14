package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import com.authplatform.authservice.condidature.entity.CandidatureStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CandidatureStatusDerivationTest {

    @Test
    @DisplayName("Any accepted choice makes the whole formation accepted")
    void acceptedWins() {
        assertEquals(
                CandidatureStatus.ACCEPTED,
                CandidatureService.deriveStatus(List.of(
                        choix(CandidatureStatus.ACCEPTED),
                        choix(CandidatureStatus.REJECTED)
                ))
        );
    }

    @Test
    @DisplayName("A rejected choice with a pending one leaves the formation under review")
    void rejectedAndUnderReview() {
        assertEquals(
                CandidatureStatus.UNDER_REVIEW,
                CandidatureService.deriveStatus(List.of(
                        choix(CandidatureStatus.REJECTED),
                        choix(CandidatureStatus.UNDER_REVIEW)
                ))
        );
    }

    @Test
    @DisplayName("All choices rejected makes the whole formation rejected")
    void allRejected() {
        assertEquals(
                CandidatureStatus.REJECTED,
                CandidatureService.deriveStatus(List.of(
                        choix(CandidatureStatus.REJECTED),
                        choix(CandidatureStatus.REJECTED)
                ))
        );
    }

    @Test
    @DisplayName("Under review propagates when nothing is accepted yet")
    void underReview() {
        assertEquals(
                CandidatureStatus.UNDER_REVIEW,
                CandidatureService.deriveStatus(List.of(
                        choix(CandidatureStatus.UNDER_REVIEW),
                        choix(CandidatureStatus.REJECTED)
                ))
        );
    }

    @Test
    @DisplayName("Legacy choices with a null status count as under review")
    void legacyNullStatusIsUnderReview() {
        assertEquals(
                CandidatureStatus.UNDER_REVIEW,
                CandidatureService.deriveStatus(List.of(new CandidatureChoix()))
        );
    }

    @Test
    @DisplayName("An empty formation is under review")
    void emptyFormationIsUnderReview() {
        assertEquals(
                CandidatureStatus.UNDER_REVIEW,
                CandidatureService.deriveStatus(List.of())
        );
    }

    private CandidatureChoix choix(CandidatureStatus status) {
        CandidatureChoix choix = new CandidatureChoix();
        choix.setStatus(status);
        return choix;
    }
}
