package com.authplatform.authservice.filiere;

import com.authplatform.authservice.condidature.entity.FormationType;
import com.authplatform.authservice.config.InstanceConfig;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds the filières that belong to the formation type served by this
 * deployment. Because both instances share the same database, each instance
 * only fills in its own rows and the two seeder runs never collide.
 */
@Component
public class FiliereDataInitializer implements CommandLineRunner {

    private static final List<Seed> INITIALE_SEEDS = List.of(
            new Seed(
                    "Génie Logiciel et Technologies Web",
                    "Formation d'ingénierie logicielle avancée, architectures distribuées, frameworks modernes et méthodologies Agiles."
            ),
            new Seed(
                    "Intelligence Artificielle et Science des Données",
                    "Machine learning, Deep learning, Big Data Analytics et traitement automatique des langues et vision par ordinateur."
            ),
            new Seed(
                    "Cybersécurité et Confiance Numérique",
                    "Sécurité des réseaux, audits de sécurité, cryptographie appliquée, tests d'intrusion et gestion des risques SSI."
            ),
            new Seed(
                    "Cloud Computing et Ingénierie DevOps",
                    "Architectures conteneurisées, orchestration Kubernetes, infrastructures cloud hybrides et pipelines CI/CD."
            ),
            new Seed(
                    "Systèmes Embarqués et Internet des Objets (IoT)",
                    "Conception de systèmes temps-réel, microcontrôleurs, capteurs connectés et protocoles IoT."
            )
    );

    private static final List<Seed> TEMPS_AMENAGE_SEEDS = List.of(
            new Seed(
                    "Génie Logiciel et Technologies Web",
                    "Formation d'ingénierie logicielle avancée, architectures distribuées, frameworks modernes et méthodologies Agiles."
            ),
            new Seed(
                    "Intelligence Artificielle et Science des Données",
                    "Machine learning, Deep learning, Big Data Analytics et traitement automatique des langues et vision par ordinateur."
            ),
            new Seed(
                    "Cybersécurité et Confiance Numérique",
                    "Sécurité des réseaux, audits de sécurité, cryptographie appliquée, tests d'intrusion et gestion des risques SSI."
            ),
            new Seed(
                    "Management des Systèmes d'Information et Transformation Digitale",
                    "Gouvernance SI, pilotage de projets technologiques, audit organisationnel et management de la transition numérique."
            )
    );

    private final FiliereRepository filiereRepository;
    private final InstanceConfig instanceConfig;

    public FiliereDataInitializer(
            FiliereRepository filiereRepository,
            InstanceConfig instanceConfig) {
        this.filiereRepository = filiereRepository;
        this.instanceConfig = instanceConfig;
    }

    @Override
    public void run(String... args) {
        FormationType formationType = instanceConfig.formationType();

        List<Seed> seeds = switch (formationType) {
            case INITIALE -> INITIALE_SEEDS;
            case TEMPS_AMENAGE -> TEMPS_AMENAGE_SEEDS;
        };

        seed(formationType, seeds);
    }

    private void seed(FormationType formationType, List<Seed> seeds) {
        if (filiereRepository.countByFormationType(formationType) > 0) {
            return;
        }

        List<Filiere> filieres = seeds.stream()
                .map(seed -> {
                    Filiere filiere = new Filiere(seed.name(), seed.description(), formationType);
                    filiere.setActive(true);
                    return filiere;
                })
                .toList();

        filiereRepository.saveAll(filieres);
    }

    private record Seed(String name, String description) {
    }
}
