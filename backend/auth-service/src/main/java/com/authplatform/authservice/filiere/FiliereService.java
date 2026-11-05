package com.authplatform.authservice.filiere;

import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.filiere.dto.FiliereRequest;
import com.authplatform.authservice.filiere.dto.FiliereResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FiliereService {

    private final FiliereRepository filiereRepository;

    public FiliereService(FiliereRepository filiereRepository) {
        this.filiereRepository = filiereRepository;
    }

    public List<FiliereResponse> getActiveFilieres() {
        return filiereRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public FiliereResponse getFiliereById(Long id) {
        Filiere filiere = filiereRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Filière introuvable : " + id
                        ));

        return toResponse(filiere);
    }

    // ADD FILIERE
    @Transactional
    public FiliereResponse addFiliere(FiliereRequest request) {

        if (filiereRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new IllegalArgumentException(
                    "Une filière avec ce nom existe déjà"
            );
        }

        Filiere filiere = new Filiere();

        filiere.setName(request.name().trim());
        filiere.setDescription(request.description());
        filiere.setActive(true);
        filiere.setInitialeAvailable(request.initialeAvailable());
        filiere.setAmenageAvailable(request.amenageAvailable());

        Filiere savedFiliere = filiereRepository.save(filiere);

        return toResponse(savedFiliere);
    }

    // UPDATE FILIERE
    @Transactional
    public FiliereResponse updateFiliere(Long id, FiliereRequest request) {

        Filiere filiere = findFiliere(id);

        if (filiereRepository.existsByNameIgnoreCaseAndIdNot(
                request.name().trim(), id)) {

            throw new IllegalArgumentException(
                    "Une autre filière possède déjà ce nom"
            );
        }

        filiere.setName(request.name().trim());
        filiere.setDescription(request.description());
        filiere.setInitialeAvailable(request.initialeAvailable());
        filiere.setAmenageAvailable(request.amenageAvailable());

        Filiere updatedFiliere = filiereRepository.save(filiere);

        return toResponse(updatedFiliere);
    }

    // REMOVE FILIERE (SOFT DELETE)
    @Transactional
    public void removeFiliere(Long id) {

        Filiere filiere = findFiliere(id);

        filiere.setActive(false);

        filiereRepository.save(filiere);
    }

    // FIND FILIERE
    private Filiere findFiliere(Long id) {
        return filiereRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Filière introuvable : " + id
                        ));
    }

    public List<FiliereResponse> getFilieresByFormation(FormationType type) {

        List<Filiere> filieres;

        if (type == FormationType.INITIALE) {
            filieres = filiereRepository
                    .findByActiveTrueAndInitialeAvailableTrueOrderByNameAsc();
        } else {
            filieres = filiereRepository
                    .findByActiveTrueAndAmenageAvailableTrueOrderByNameAsc();
        }

        return filieres.stream()
                .map(this::toResponse)
                .toList();
    }

    // ENTITY TO DTO
    private FiliereResponse toResponse(Filiere filiere) {
        return new FiliereResponse(
                filiere.getId(),
                filiere.getName(),
                filiere.getDescription(),
                filiere.isInitialeAvailable(),
                filiere.isAmenageAvailable()
        );
    }
}
