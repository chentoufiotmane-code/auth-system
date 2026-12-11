# Creates the Keycloak objects required by the professor feature:
#   - realm role PROFESSEUR
#   - confidential client auth-service-admin (service account)
#   - realm-management roles for that service account
#
# Usage (Keycloak container must be running):
#   .\scripts\setup-keycloak-professors.ps1 -ClientSecret "the-secret"
#
# The same secret must be exported as APP_KEYCLOAK_ADMIN_CLIENT_SECRET
# before rebuilding the backend containers.

param(
    [string]$Container = "auth-keycloak",
    [string]$Realm = "auth-platform",
    [string]$ClientId = "auth-service-admin",
    [string]$ClientSecret = "change-me-professor-admin",
    [string]$AdminUser = "admin",
    [string]$AdminPassword = "admin"
)

$ErrorActionPreference = "Stop"

$bash = @'
set -e
REALM="$1"
CLIENT_ID="$2"
CLIENT_SECRET="$3"
ADMIN_USER="$4"
ADMIN_PASSWORD="$5"
KC=/opt/keycloak/bin/kcadm.sh

echo "Logging in to Keycloak..."
$KC config credentials --server http://localhost:8080 --realm master \
  --user "$ADMIN_USER" --password "$ADMIN_PASSWORD"

if $KC get "roles/PROFESSEUR" -r "$REALM" >/dev/null 2>&1; then
  echo "Role PROFESSEUR already exists."
else
  $KC create roles -r "$REALM" -s name=PROFESSEUR
  echo "Role PROFESSEUR created."
fi

EXISTING_CLIENT=$($KC get clients -r "$REALM" -q clientId="$CLIENT_ID" --fields id 2>/dev/null || true)

if echo "$EXISTING_CLIENT" | grep -q '"id"'; then
  echo "Client $CLIENT_ID already exists."
else
  $KC create clients -r "$REALM" \
    -s clientId="$CLIENT_ID" \
    -s enabled=true \
    -s clientAuthenticatorType=client-secret \
    -s secret="$CLIENT_SECRET" \
    -s serviceAccountsEnabled=true \
    -s standardFlowEnabled=false \
    -s directAccessGrantsEnabled=false \
    -s publicClient=false
  echo "Client $CLIENT_ID created."
fi

for ROLE in manage-users view-users query-users view-realm; do
  $KC add-roles -r "$REALM" \
    --uusername "service-account-$CLIENT_ID" \
    --cclientid realm-management \
    --rolename "$ROLE" >/dev/null 2>&1 || true
done
echo "Realm-management roles ensured."

echo "Done. Set APP_KEYCLOAK_ADMIN_CLIENT_SECRET=$CLIENT_SECRET before rebuilding."
'@

Write-Host "Configuring Keycloak for professor accounts..." -ForegroundColor Cyan

$bash | docker exec -i $Container bash -s -- $Realm $ClientId $ClientSecret $AdminUser $AdminPassword

if ($LASTEXITCODE -ne 0) {
    Write-Host "Keycloak setup failed (exit $LASTEXITCODE)." -ForegroundColor Red
    exit $LASTEXITCODE
}

Write-Host ""
Write-Host "Keycloak is ready." -ForegroundColor Green
Write-Host "Now rebuild the backends with the secret, for example:" -ForegroundColor Yellow
Write-Host "  `$env:APP_KEYCLOAK_ADMIN_CLIENT_SECRET = `"$ClientSecret`"" -ForegroundColor Yellow
Write-Host "  cd docker" -ForegroundColor Yellow
Write-Host "  docker compose --profile initiale --profile amenage up -d --build" -ForegroundColor Yellow
