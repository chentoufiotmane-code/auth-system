package com.authplatform.authservice.filiere;

import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.filiere.dto.FiliereRequest;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/filieres")
public class FiliereController {
    private final FiliereService filiereService;

    public FiliereController(FiliereService filiereService) {
        this.filiereService = filiereService;
    }

    // GET ALL
    @GetMapping
    public List<FiliereResponse> getActiveFilieres() {
        return filiereService.getActiveFilieres();
    }

    // GET BY ID
    @GetMapping("/{id}")
    public FiliereResponse getFiliereById(@PathVariable Long id) {
        return filiereService.getFiliereById(id);
    }

    @GetMapping("/formation/{type}")
    public List<FiliereResponse> getFilieresByFormation(
            @PathVariable FormationType type) {

        return filiereService.getFilieresByFormation(type);
    }
    // ADD
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FiliereResponse addFiliere(
            @Valid @RequestBody FiliereRequest request) {

        return filiereService.addFiliere(request);
    }

    // UPDATE
    @PutMapping("/{id}")
    public FiliereResponse updateFiliere(
            @PathVariable Long id,
            @Valid @RequestBody FiliereRequest request) {

        return filiereService.updateFiliere(id, request);
    }

    // REMOVE
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFiliere(@PathVariable Long id) {
        filiereService.removeFiliere(id);
    }
}
