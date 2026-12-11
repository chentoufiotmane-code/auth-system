package com.authplatform.authservice.professor;

import com.authplatform.authservice.filiere.FiliereService;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/super-admin/filieres")
public class SuperAdminFiliereController {

    private final FiliereService filiereService;

    public SuperAdminFiliereController(FiliereService filiereService) {
        this.filiereService = filiereService;
    }

    @GetMapping
    public List<FiliereResponse> getAll() {
        return filiereService.getAllFilieres();
    }
}
