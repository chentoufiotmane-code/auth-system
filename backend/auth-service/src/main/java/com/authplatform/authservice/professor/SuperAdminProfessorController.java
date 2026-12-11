package com.authplatform.authservice.professor;

import com.authplatform.authservice.professor.dto.ProfessorCreateRequest;
import com.authplatform.authservice.professor.dto.ProfessorResponse;
import com.authplatform.authservice.professor.dto.ProfessorStatusRequest;
import com.authplatform.authservice.professor.dto.ProfessorUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/super-admin/professeurs")
public class SuperAdminProfessorController {

    private final ProfessorService professorService;

    public SuperAdminProfessorController(ProfessorService professorService) {
        this.professorService = professorService;
    }

    @GetMapping
    public List<ProfessorResponse> getAll() {
        return professorService.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProfessorResponse create(@Valid @RequestBody ProfessorCreateRequest request) {
        return professorService.create(request);
    }

    @PutMapping("/{id}")
    public ProfessorResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ProfessorUpdateRequest request) {
        return professorService.update(id, request);
    }

    @PutMapping("/{id}/statut")
    public ProfessorResponse setStatus(
            @PathVariable Long id,
            @Valid @RequestBody ProfessorStatusRequest request) {
        return professorService.setActive(id, request.active());
    }
}
