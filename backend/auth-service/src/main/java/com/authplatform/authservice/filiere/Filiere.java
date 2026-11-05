package com.authplatform.authservice.filiere;

import jakarta.persistence.*;

@Entity
@Table(name = "filieres")
public class Filiere {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean initialeAvailable = true;

    @Column(nullable = false)
    private boolean amenageAvailable = false;

    public Filiere() {
    }

    public Filiere(String name, String description) {
        this.name = name;
        this.description = description;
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isInitialeAvailable() {
        return initialeAvailable;
    }

    public void setInitialeAvailable(boolean initialeAvailable) {
        this.initialeAvailable = initialeAvailable;
    }

    public boolean isAmenageAvailable() {
        return amenageAvailable;
    }

    public void setAmenageAvailable(boolean amenageAvailable) {
        this.amenageAvailable = amenageAvailable;
    }
}
