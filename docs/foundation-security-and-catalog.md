# Foundation security and service catalog

Milestone **1** establishes identity, team membership and service ownership. Source filenames and comments describe features; the milestone number belongs in the Git commit message.

The backend verifies passwords and access credentials in `service/AuthService.java` and `security/SecurityConfig.java`. Refresh sessions are persisted and revoked server-side. `identity/team/TeamService.java` checks current team membership, while `catalog/ServiceCatalogService.java` scopes service operations to permitted teams. Controllers return DTOs rather than password-bearing entities.

Admins manage members and services. Incident managers manage permitted operational data. Responders and viewers can read only the resources allowed by the backend. A guessed identifier must not reveal another team's service.

From `backend`, with JDK 21:

```powershell
./mvnw.cmd -B '-Dtest=AdminBootstrapTest,AuthIntegrationTest,RefreshIntegrationTest,CatalogSecurityIntegrationTest' test
```

With Docker available, PostgreSQL verification is:

```powershell
./mvnw.cmd -B -Ppostgres-it '-Dtest=AdminBootstrapTest,AuthIntegrationTest,RefreshIntegrationTest,CatalogSecurityIntegrationTest' '-Dit.test=PostgresAuthIT,PostgresRefreshIT,PostgresCatalogIT' verify
```

For a running local stack, use `./scripts/smoke-auth-catalog.ps1` from the repository root. It checks authentication, refresh reuse/logout, catalog changes, viewer denials and guessed-ID isolation without printing credentials.

Existing numbered Flyway migrations are immutable deployment history. Keep their contents unchanged when organizing source or comments.
