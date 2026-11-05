package com.authplatform.authservice.filiere;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FiliereDataInitializer implements CommandLineRunner {

    private final FiliereRepository filiereRepository;

    public FiliereDataInitializer(FiliereRepository filiereRepository) {
        this.filiereRepository = filiereRepository;
    }

    @Override
    public void run(String... args) {
        if (filiereRepository.count() == 0) {
            List<Filiere> initialFilieres = List.of(
                    createFiliere(
                            "Génie Logiciel et Technologies Web",
                            "Formation d'ingénierie logicielle avancée, architectures distribuées, frameworks modernes et méthodologies Agiles.",
                            true,
                            true
                    ),
                    createFiliere(
                            "Intelligence Artificielle et Science des Données",
                            "Machine learning, Deep learning, Big Data Analytics et traitement automatique des langues et vision par ordinateur.",
                            true,
                            true
                    ),
                    createFiliere(
                            "Cybersécurité et Confiance Numérique",
                            "Sécurité des réseaux, audits de sécurité, cryptographie appliquée, tests d'intrusion et gestion des risques SSI.",
                            true,
                            true
                    ),
                    createFiliere(
                            "Cloud Computing et Ingénierie DevOps",
                            "Architectures conteneurisées, orchestration Kubernetes, infrastructures cloud hybrides et pipelines CI/CD.",
                            true,
                            false
                    ),
                    createFiliere(
                            "Systèmes Embarqués et Internet des Objets (IoT)",
                            "Conception de systèmes temps-réel, microcontrôleurs, capteurs connectés et protocoles IoT.",
                            true,
                            false
                    ),
                    createFiliere(
                            "Management des Systèmes d'Information et Transformation Digitale",
                            "Gouvernance SI, pilotage de projets technologiques, audit organisationnel et management de la transition numérique.",
                            false,
                            true
                    )
            );

            filiereRepository.saveAll(initialFilieres);
        }
    }

    private Filiere createFiliere(String name, String description, boolean initiale, boolean amenage) {
        Filiere f = new Filiere(name, description);
        f.setInitialeAvailable(initiale);
        f.setAmenageAvailable(amenage);
        f.setActive(true);
        return f;
    }
}
