package com.authplatform.authservice.filiere;

import com.authplatform.authservice.condidature.entity.FormationType;
import jakarta.persistence.*;

@Entity
@Table(
        name = "filieres",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_filiere_name_formation_type",
                columnNames = {"name", "formation_type"}
        )
)
public class Filiere {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "formation_type",
            nullable = false,
            columnDefinition = "varchar(20) default 'INITIALE'"
    )
    private FormationType formationType;

    @Column(nullable = false)
    private boolean active = true;

    public Filiere() {
    }

    public Filiere(String name, String description, FormationType formationType) {
        this.name = name;
        this.description = description;
        this.formationType = formationType;
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public FormationType getFormationType() {
        return formationType;
    }

    public void setFormationType(FormationType formationType) {
        this.formationType = formationType;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
