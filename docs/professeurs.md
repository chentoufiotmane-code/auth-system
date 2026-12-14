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
  le type de formation. Le statut global applique la décision à tous les vœux.
  Un panneau « Candidats par filière » affiche le nombre de candidats distincts
  par filière (y compris les filières sans candidature) et la répartition par
  statut (en examen / admis / refusés).

Le mot de passe temporaire est affiché une seule fois : le professeur doit le
changer à sa première connexion (`UPDATE_PASSWORD`).

### 2.2 Professeur

- **Mes candidatures** (`/professeur`) :
  - ne liste que les candidatures contenant au moins un vœu dans ses filières ;
  - **seuls les vœux de ses filières sont renvoyés** : les autres choix de
    l'étudiant ne sont ni affichés ni transmis par l'API ;
  - chaque vœu affiche son propre statut ; les boutons Accepter / Refuser
    sont disponibles sur chacun de ces vœux, puis un bouton Modifier permet
    de revenir sur une décision ;
  - le dossier PDF de l'étudiant n'est accessible que si l'étudiant a une
    candidature dans le périmètre du professeur.

Un professeur **n'a pas accès aux pages ni aux API étudiant** : `/dashboard`,
`/profile` et `/candidature` le redirigent vers `/professeur`, et les endpoints
`/api/student/**` et `/api/candidatures/**` renvoient `403`. Les comptes
`ADMIN` sont également exclus de ces endpoints.

### 2.3 Étudiant

L'écran candidature affiche désormais le statut de **chaque filière choisie**
en plus du statut global de la formation.

## 3. Modèle de décision

La décision est enregistrée au niveau du vœu (`candidature_choix`) avec :

- `status` : `UNDER_REVIEW`, `ACCEPTED`, `REJECTED` ;
- `decided_at` : date de la décision ;
- `decided_by_professor_id` : professeur auteur de la décision ;
- `rejection_reason` : motif obligatoire en cas de refus.

Le statut de la formation est recalculé automatiquement :

1. au moins un vœu `ACCEPTED` → `ACCEPTED` ;
2. sinon au moins un `UNDER_REVIEW` → `UNDER_REVIEW` ;
3. sinon tous les vœux `REJECTED` → `REJECTED` ;
4. sinon `UNDER_REVIEW`.

Au démarrage, les anciennes valeurs `SUBMITTED` et les statuts `null` sont
migrés vers `UNDER_REVIEW`. L'opération est idempotente.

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
PATCH  /api/admin/candidatures/{formationId}/status
GET    /api/admin/candidatures/document/{studentId}
```

Professeur (`PROFESSEUR`) :

```
GET   /api/professeur/mes-filieres
GET   /api/professeur/candidatures
PATCH /api/professeur/candidatures/choix/{choixId}/statut
GET   /api/professeur/candidatures/document/{studentId}
```

L'autorisation est toujours résolue côté serveur à partir du `sub` du JWT :
un identifiant de filière envoyé par le client n'est jamais utilisé pour
autoriser une décision.

## 5. Vérification rapide

```powershell
cd backend/auth-service
.\mvnw.cmd -B clean test

cd ..\..\frontend\auth-frontend
npm.cmd run build
```

Puis reconstruire les images Docker avec `--build` (les images sont mises en
cache sinon).
