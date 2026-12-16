package com.authplatform.authservice.condidature.entity;

import com.authplatform.authservice.filiere.Filiere;
import jakarta.persistence.*;

@Entity
@Table(
        name = "candidature_choix",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_formation_filiere",
                columnNames = {"formation_candidature_id", "filiere_id"}
        )
)
public class CandidatureChoix {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formation_candidature_id", nullable = false)
    private FormationCandidature formationCandidature;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filiere_id", nullable = false)
    private Filiere filiere;

    @Column(name = "ordre")
    private Integer ordre;

    public CandidatureChoix() {
    }

    public Long getId() {
        return id;
    }

    public FormationCandidature getFormationCandidature() {
        return formationCandidature;
    }

    public void setFormationCandidature(
            FormationCandidature formationCandidature) {
        this.formationCandidature = formationCandidature;
    }

    public Filiere getFiliere() {
        return filiere;
    }

    public void setFiliere(Filiere filiere) {
        this.filiere = filiere;
    }

    public Integer getOrdre() {
        return ordre;
    }

    public void setOrdre(Integer ordre) {
        this.ordre = ordre;
    }
}
