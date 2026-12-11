package com.authplatform.authservice.filiere;

import com.authplatform.authservice.config.InstanceConfig;
import com.authplatform.authservice.filiere.dto.FiliereRequest;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FiliereService {

    private final FiliereRepository filiereRepository;
    private final InstanceConfig instanceConfig;

    public FiliereService(FiliereRepository filiereRepository, InstanceConfig instanceConfig) {
        this.filiereRepository = filiereRepository;
        this.instanceConfig = instanceConfig;
    }

    public List<FiliereResponse> getActiveFilieres() {
        return filiereRepository
                .findByActiveTrueAndFormationTypeOrderByNameAsc(instanceConfig.formationType())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Global listing (both formation types) used by the super admin to
     * assign filières to professors.
     */
    public List<FiliereResponse> getAllFilieres() {
        return filiereRepository
                .findAllByOrderByFormationTypeAscNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public FiliereResponse getFiliereById(Long id) {
        Filiere filiere = findFiliere(id);
        return toResponse(filiere);
    }

    @Transactional
    public FiliereResponse addFiliere(FiliereRequest request) {
        String name = request.name().trim();

        if (filiereRepository.existsByNameIgnoreCaseAndFormationType(
                name, instanceConfig.formationType())) {
            throw new IllegalArgumentException("Une filière avec ce nom existe déjà pour cette formation");
        }

        Filiere filiere = new Filiere();
        filiere.setName(name);
        filiere.setDescription(request.description());
        filiere.setFormationType(instanceConfig.formationType());
        filiere.setActive(true);

        return toResponse(filiereRepository.save(filiere));
    }

    @Transactional
    public FiliereResponse updateFiliere(Long id, FiliereRequest request) {
        Filiere filiere = findFiliere(id);
        String name = request.name().trim();

        if (filiereRepository.existsByNameIgnoreCaseAndFormationTypeAndIdNot(
                name, instanceConfig.formationType(), id)) {
            throw new IllegalArgumentException("Une autre filière possède déjà ce nom pour cette formation");
        }

        filiere.setName(name);
        filiere.setDescription(request.description());

        return toResponse(filiereRepository.save(filiere));
    }

    @Transactional
    public void removeFiliere(Long id) {
        Filiere filiere = findFiliere(id);
        filiere.setActive(false);
        filiereRepository.save(filiere);
    }

    private Filiere findFiliere(Long id) {
        return filiereRepository
                .findByIdAndFormationType(id, instanceConfig.formationType())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Filière introuvable : " + id
                ));
    }

    private FiliereResponse toResponse(Filiere filiere) {
        return new FiliereResponse(
                filiere.getId(),
                filiere.getName(),
                filiere.getDescription(),
                filiere.getFormationType()
        );
    }
}
