package com.authplatform.authservice.condidature.entity;

public enum FormationType {
    INITIALE("Formation Initiale"),
    TEMPS_AMENAGE("Formation Temps Aménagé");

    private final String label;

    FormationType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
