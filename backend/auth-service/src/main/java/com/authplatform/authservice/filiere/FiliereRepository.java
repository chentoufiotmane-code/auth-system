package com.authplatform.authservice.filiere;

import com.authplatform.authservice.condidature.entity.FormationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FiliereRepository extends JpaRepository<Filiere, Long> {

    List<Filiere> findByActiveTrueAndFormationTypeOrderByNameAsc(FormationType formationType);

    List<Filiere> findByFormationTypeOrderByNameAsc(FormationType formationType);

    List<Filiere> findAllByOrderByFormationTypeAscNameAsc();

    Optional<Filiere> findByIdAndFormationType(Long id, FormationType formationType);

    long countByFormationType(FormationType formationType);

    boolean existsByNameIgnoreCaseAndFormationType(String name, FormationType formationType);

    boolean existsByNameIgnoreCaseAndFormationTypeAndIdNot(
            String name,
            FormationType formationType,
            Long id
    );
}
