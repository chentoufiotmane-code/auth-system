package com.authplatform.authservice.professor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Minimal Keycloak Admin REST client.
 *
 * <p>Uses a confidential client with service accounts enabled to create
 * professor accounts and assign the {@code PROFESSEUR} realm role. Kept
 * dependency-free on purpose (Spring {@link RestClient} + Jackson).</p>
 */
@Service
public class KeycloakAdminService {

    public static final String PROFESSOR_ROLE = "PROFESSEUR";

    private final RestClient restClient;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    public KeycloakAdminService(
            @Value("${app.keycloak.admin.server-url:http://localhost:8083}") String serverUrl,
            @Value("${app.keycloak.admin.realm:auth-platform}") String realm,
            @Value("${app.keycloak.admin.client-id:auth-service-admin}") String clientId,
            @Value("${app.keycloak.admin.client-secret:}") String clientSecret) {

        this.restClient = RestClient.builder().baseUrl(serverUrl).build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public boolean isConfigured() {
        return clientId != null
                && !clientId.isBlank()
                && clientSecret != null
                && !clientSecret.isBlank();
    }

    /**
     * Creates an enabled Keycloak user with a temporary password and the
     * forced {@code UPDATE_PASSWORD} action. Returns the new user id.
     */
    public String createUser(
            String firstName,
            String lastName,
            String email,
            String temporaryPassword) {

        requireConfigured();

        Map<String, Object> representation = Map.of(
                "username", email,
                "email", email,
                "firstName", firstName,
                "lastName", lastName,
                "enabled", true,
                "emailVerified", true,
                "requiredActions", List.of("UPDATE_PASSWORD"),
                "credentials", List.of(Map.of(
                        "type", "password",
                        "value", temporaryPassword,
                        "temporary", true
                ))
        );

        try {
            ResponseEntity<Void> response = restClient.post()
                    .uri("/admin/realms/{realm}/users", realm)
                    .header(HttpHeaders.AUTHORIZATION, bearerToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(representation)
                    .retrieve()
                    .toBodilessEntity();

            URI location = response.getHeaders().getLocation();
            if (location == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Keycloak n'a pas renvoyé l'identifiant du compte créé."
                );
            }

            String path = location.getPath();
            return path.substring(path.lastIndexOf('/') + 1);

        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Un compte existe déjà avec cet email."
                );
            }
            throw keycloakFailure(exception, "création du compte");
        }
    }

    public void assignRealmRole(String userId, String roleName) {
        requireConfigured();

        try {
            JsonNode role = restClient.get()
                    .uri("/admin/realms/{realm}/roles/{role}", realm, roleName)
                    .header(HttpHeaders.AUTHORIZATION, bearerToken())
                    .retrieve()
                    .body(JsonNode.class);

            restClient.post()
                    .uri("/admin/realms/{realm}/users/{userId}/role-mappings/realm",
                            realm, userId)
                    .header(HttpHeaders.AUTHORIZATION, bearerToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(role))
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Le rôle " + roleName + " est introuvable dans Keycloak. "
                                + "Créez-le dans le realm " + realm + "."
                );
            }
            throw keycloakFailure(exception, "attribution du rôle " + roleName);
        }
    }

    public void updateUser(String userId, String firstName, String lastName, boolean enabled) {
        requireConfigured();

        Map<String, Object> representation = Map.of(
                "firstName", firstName,
                "lastName", lastName,
                "enabled", enabled
        );

        try {
            restClient.put()
                    .uri("/admin/realms/{realm}/users/{userId}", realm, userId)
                    .header(HttpHeaders.AUTHORIZATION, bearerToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(representation)
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException exception) {
            throw keycloakFailure(exception, "mise à jour du compte");
        }
    }

    public void deleteUser(String userId) {
        requireConfigured();

        try {
            restClient.delete()
                    .uri("/admin/realms/{realm}/users/{userId}", realm, userId)
                    .header(HttpHeaders.AUTHORIZATION, bearerToken())
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientResponseException exception) {
            throw keycloakFailure(exception, "suppression du compte");
        }
    }

    private String bearerToken() {
        return "Bearer " + serviceAccountToken();
    }

    private String serviceAccountToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        try {
            JsonNode response = restClient.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);

            String token = response != null
                    ? response.path("access_token").asText()
                    : "";

            if (token.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Keycloak n'a pas renvoyé de jeton d'administration."
                );
            }

            return token;

        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de s'authentifier auprès de Keycloak. "
                            + "Vérifiez le client " + clientId + " et son secret."
            );
        }
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La gestion des comptes Keycloak n'est pas configurée "
                            + "(APP_KEYCLOAK_ADMIN_CLIENT_SECRET manquant)."
            );
        }
    }

    private ResponseStatusException keycloakFailure(
            RestClientResponseException exception,
            String action) {

        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Keycloak a refusé la " + action
                        + " (HTTP " + exception.getStatusCode().value() + ")."
        );
    }
}
