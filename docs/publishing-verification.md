# Publishing verification

Prepared 1 December 2026 (Asia/Calcutta) for `https://github.com/KVLMadhav/incidentops-ai`.

## Change scope

The complete repository was cloned into a separate publishing checkout. Its three published commits are retained. Four new commits organize the existing implementation by the supplied milestone numbers:

1. Foundation security and service catalog: feature guide and neutral smoke-test records.
2. Alerts and incident lifecycle: feature guide, fixtures and PostgreSQL test comment.
3. Reliable event delivery and caching: code-guide headings, compatibility comment and archived verification.
4. SLA and notification operations: feature guide, fixtures, editable comments and current publishing documentation.

These commits organize existing functionality; they do not claim four new implementations or reconstruct historical source states. The original local foundation-only project is preserved separately.

Obsolete publishing instructions were removed from the README. Earlier verification records were moved to `docs/history`, retaining their observed results as historical evidence rather than current claims.

## Naming and compatibility checks

- Filenames and classes describe features rather than numbered implementation sessions.
- Editable source comments and disposable demo/test labels use feature names.
- Applied Flyway SQL files remain byte-for-byte unchanged, including historical comments, to preserve database checksums.
- The Compose project name and Grafana dashboard UID remain unchanged because they identify existing volumes and dashboards.
- Private environment files, build products, logs and dependencies are excluded from publishing.

## Executed checks

| Check | Result | Observed evidence |
|---|---|---|
| Java 21 backend package | PASS | 75 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS; 55.644 seconds |
| Frontend API-client tests | PASS | 7 tests, 0 failures, 0 skipped |
| Frontend production bundle | PASS | Vite built 26 modules; JavaScript 245.51 kB before gzip |
| PowerShell syntax | PASS | All 6 scripts parsed without errors |
| Feature-based filenames and editable comments | PASS | No numbered-session filenames or editable source comments naming the first two sessions |
| Applied migration compatibility | PASS | No SQL migration changes relative to original commit `04f77e8` |
| Dashboard compatibility | PASS | Valid JSON; existing dashboard UID retained; descriptive `sla` tag |
| Publishing file audit | PASS | No tracked environment secrets, private-key files, dependencies or generated build directories |
| Private-key / GitHub-token pattern scan | PASS | No matching private keys or GitHub access-token literals found |
| PostgreSQL/Kafka/Redis Testcontainers and live Compose | NOT TESTED | Docker is not available on PATH in this checkout environment |
| Browser interaction and live smoke scripts | NOT TESTED | No live Compose stack started; client tests/build and script parsing were executed |

The ordinary backend suites use H2 in PostgreSQL compatibility mode. Their results do not establish real PostgreSQL locking or actual Redis outage recovery. Those infrastructure checks remain in the existing GitHub Actions workflow and verification helpers.

### Baseline failure and repair

The initial backend package ran 75 tests and failed one outbox concurrency test: `Worker should have reached Kafka send`. That attempt is recorded as FAIL, not reused as successful evidence. The test originally compared a newly stored availability timestamp with an independent wall clock before testing competing claims.

The repaired test fixes dispatch time to one second after the stored availability timestamp. It retains the assertions for a single Kafka send, rejection of a competing live claim, broker acknowledgement, event fields and rejection of publication inside a business transaction. No application retry, lease or authorization behavior was relaxed. The complete package was then rerun successfully.

### Exact commands

Using JDK 21, from `backend`:

```powershell
./mvnw.cmd -B -ntp package
```

The baseline attempt and repaired run used this same command. Final observed output:

```text
Tests run: 75, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 55.644 s
Finished at: 2026-12-01T23:55:48+05:30
```

From `frontend`, using Node 22.15.0:

```powershell
npm ci --no-audit --no-fund
npm test
npm run build
```

Repository checks included `git diff --check`, `git diff --exit-code 04f77e8 -- backend/src/main/resources/db/migration`, feature-name/comment scans, parsing the dashboard JSON and every PowerShell script, and auditing tracked files and high-confidence credential patterns. Verification logs are outside the repository under the current user's temporary directory; generated outputs remain ignored.

## Publishing sequence

The four organization commits use these messages:

1. `1: Clarify foundation security and service catalog verification`
2. `2: Organize alert and incident lifecycle verification`
3. `3: Organize reliable event delivery and cache verification`
4. `4: Organize SLA notifications and finalize publishing documentation`

The target is `origin/main` at the repository linked above. Publishing uses a normal fast-forward push, retaining the earlier history. Compare `git rev-parse HEAD` with `git ls-remote origin refs/heads/main` to verify the published revision. The push outcome is reported after the remote write, rather than claimed in advance in this commit.
