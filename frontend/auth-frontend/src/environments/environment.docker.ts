/**
 * Build configuration used by the Docker images.
 *
 * `apiBaseUrl` is empty so every `/api/...` call stays same-origin and is
 * proxied by nginx to the backend of this composition (initiale or amenage).
 * Both instances share the same Keycloak realm and client.
 */
export const environment = {
  production: true,
  keycloak: {
    url: 'http://localhost:8083',
    realm: 'auth-platform',
    clientId: 'angular-app',
  },
  apiBaseUrl: '',
};
