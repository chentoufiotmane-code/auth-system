# Comptes professeurs et administration par filière

Cette fonctionnalité ajoute deux rôles applicatifs en plus du rôle `ADMIN`
existant :

| Rôle Keycloak | Usage |
|---|---|
| `ADMIN` | Super administrateur : voit toutes les candidatures et gère les comptes professeurs. |
| `PROFESSEUR` | Voit et décide uniquement les candidatures de ses filières affectées. |

Les filières d'un professeur sont stockées dans la base applicative
(`professor_profiles` + `professor_filieres`), pas dans Keycloak. Un professeur
peut gérer **1 à 2 filières**, dans l'une ou l'autre formation.

## 1. Configuration Keycloak (une seule fois)

Realm : `auth-platform` (http://localhost:8083, admin / admin).

### 1.1 Créer le rôle `PROFESSEUR`

1. **Realm roles** → **Create role** → nom : `PROFESSEUR`.
2. Vérifier que le compte administrateur existant possède bien le rôle `ADMIN`.

### 1.2 Créer le client de service `auth-service-admin`

Ce client permet au backend de créer les comptes professeurs via l'Admin REST
API de Keycloak.

1. **Clients** → **Create client**
   - Client ID : `auth-service-admin`
   - Client authentication : **On**
   - Authorization : Off
   - Standard flow : Off
   - Service accounts roles : **On**
2. Onglet **Credentials** : copier le **Client secret**.
3. Onglet **Service account roles** → **Assign role** → filtrer sur
   `realm-management` et attribuer :
   - `manage-users`
   - `view-users`
   - `query-users`
   - `view-realm`

### 1.3 Renseigner le secret côté Docker

Un script automatise les étapes 1.1 et 1.2 (rôle + client + rôles du compte de
service) :

```powershell
.\scripts\setup-keycloak-professors.ps1
```

Le script utilise le secret par défaut `change-me-professor-admin`, identique à
celui du `docker-compose.yml`. Pour un autre secret :

```powershell
.\scripts\setup-keycloak-professors.ps1 -ClientSecret "un-secret-fort"
$env:APP_KEYCLOAK_ADMIN_CLIENT_SECRET = "un-secret-fort"
```

Dans `docker/docker-compose.yml`, la variable suivante est déjà transmise aux
deux backends :

```yaml
APP_KEYCLOAK_ADMIN_CLIENT_SECRET: ${APP_KEYCLOAK_ADMIN_CLIENT_SECRET:-change-me-professor-admin}
```

Puis reconstruire les images :

```powershell
cd docker
docker compose --profile initiale --profile amenage up -d --build
```

L'URL Admin API utilisée par le backend est interne au réseau Docker
(`http://keycloak:8080`), alors que l'`issuer` des jetons reste
`http://localhost:8083` pour le navigateur.

## 2. Utilisation

### 2.1 Super administrateur

- **Comptes professeurs** (`/super-admin/professeurs`) :
  - créer un professeur (prénom, nom, email, mot de passe temporaire,
    1 à 2 filières) ;
  - modifier son identité et ses filières ;
  - activer / désactiver son compte (la connexion Keycloak est bloquée).
- **Admin** (`/admin`) : vue globale de toutes les candidatures, quel que soit
  le type de formation. Le panneau « Candidats par filière » affiche le nombre
  de candidats distincts par filière (y compris les filières sans candidature)
  et permet de télécharger la liste des candidats au format Excel, seule ou
  dans une archive ZIP avec les dossiers PDF joints. `/admin/candidatures`
  liste les dossiers et propose les mêmes exports.

Le mot de passe temporaire est affiché une seule fois : le professeur doit le
changer à sa première connexion (`UPDATE_PASSWORD`).

### 2.2 Professeur

- **Mes candidatures** (`/professeur`) :
  - ne liste que les candidatures contenant au moins un vœu dans ses filières ;
  - **seuls les vœux de ses filières sont renvoyés** : les autres choix de
    l'étudiant ne sont ni affichés ni transmis par l'API ;
  - chaque filière affectée propose deux exports : la liste Excel seule, ou
    une archive ZIP contenant l'Excel et le dossier PDF de chaque candidat
    (colonne « Dossier » dans l'Excel). Le traitement et la communication des
    résultats se font hors plateforme ;
  - le dossier PDF de l'étudiant n'est accessible que si l'étudiant a une
    candidature dans le périmètre du professeur.

Un professeur **n'a pas accès aux pages ni aux API étudiant** : `/dashboard`,
`/profile` et `/candidature` le redirigent vers `/professeur`, et les endpoints
`/api/student/**` et `/api/candidatures/**` renvoient `403`. Les comptes
`ADMIN` sont également exclus de ces endpoints.

### 2.3 Étudiant

L'écran candidature affiche les filières choisies par ordre de priorité. Avant
de confirmer, l'étudiant doit lire les mentions légales et cocher la case
d'acceptation. Les choix sont verrouillés après confirmation et l'étudiant peut
télécharger son récépissé PDF.

## 3. Traitement des candidatures

La plateforme n'enregistre aucune décision : elle ne gère que les candidatures
et leur export. Les professeurs téléchargent la liste Excel de leurs filières
(ou l'archive ZIP avec les dossiers PDF), traitent les dossiers et communiquent
la liste retenue pour les épreuves écrites en dehors de la plateforme.

L'archive ZIP contient :

- `candidats-<filière>-<année>.xlsx` : la liste des candidats ;
- `dossiers/<nom>_<prénom>_<id>.pdf` : un dossier par candidat ayant téléversé
  un PDF. La colonne « Dossier » de l'Excel indique le chemin exact du PDF,
  ou « Aucun » si l'étudiant n'a pas joint de document. Les dossiers sont ainsi
  consultables hors ligne, sans revenir dans l'application.

Au démarrage, les anciennes colonnes de décision (`status`, `decided_at`,
`decided_by_professor_id`, `rejection_reason`) sont supprimées de la base si
elles existent encore. L'opération est idempotente.

L'acceptation des mentions légales est enregistrée dans `candidatures` via
`legal_notice_accepted` et `legal_notice_accepted_at` (horodatage serveur). Le
backend refuse toute soumission où `legalNoticeAccepted` est `false`. Les
candidatures créées avant l'ajout de la case sont marquées comme acceptées lors
de la migration afin de rester valides.

## 4. API

Super administrateur (`ADMIN`) :

```
GET    /api/super-admin/professeurs
POST   /api/super-admin/professeurs
PUT    /api/super-admin/professeurs/{id}
PUT    /api/super-admin/professeurs/{id}/statut
GET    /api/super-admin/filieres
GET    /api/admin/candidatures
GET    /api/admin/candidatures/stats/filieres
GET    /api/admin/candidatures/export/{filiereId}
GET    /api/admin/candidatures/export/{filiereId}/avec-dossiers
GET    /api/admin/candidatures/document/{studentId}
```

Professeur (`PROFESSEUR`) :

```
GET   /api/professeur/mes-filieres
GET   /api/professeur/candidatures
GET   /api/professeur/candidatures/export/{filiereId}
GET   /api/professeur/candidatures/export/{filiereId}/avec-dossiers
GET   /api/professeur/candidatures/document/{studentId}
```

L'autorisation est toujours résolue côté serveur à partir du `sub` du JWT :
un professeur ne peut exporter que les filières qui lui sont affectées.

## 5. Vérification rapide

```powershell
cd backend/auth-service
.\mvnw.cmd -B clean test

cd ..\..\frontend\auth-frontend
npm.cmd run build
```

Puis reconstruire les images Docker avec `--build` (les images sont mises en
cache sinon).
