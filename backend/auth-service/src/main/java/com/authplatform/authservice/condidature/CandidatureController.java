package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.dto.CandidatureRequest;
import com.authplatform.authservice.condidature.dto.CandidatureResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/candidatures")
public class CandidatureController {

    private final CandidatureService candidatureService;

    public CandidatureController(CandidatureService candidatureService) {
        this.candidatureService = candidatureService;
    }

    // SUBMIT CANDIDATURE
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CandidatureResponse submitCandidature(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CandidatureRequest request) {

        String keycloakId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        return candidatureService.submitCandidature(keycloakId, email, request);
    }

    // GET MY CANDIDATURE
    @GetMapping("/me")
    public CandidatureResponse getMyCandidature(
            @AuthenticationPrincipal Jwt jwt) {

        String keycloakId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        return candidatureService.getMyCandidature(keycloakId, email);
    }

    // CANCEL MY CANDIDATURE
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelMyCandidature(
            @AuthenticationPrincipal Jwt jwt) {

        String keycloakId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        candidatureService.cancelMyCandidature(keycloakId, email);
    }
}