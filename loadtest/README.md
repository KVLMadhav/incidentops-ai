# k6 load scripts

None of these call an AI or model endpoint, and none can reach a paid provider.
`alerts.js` writes rows: run it only against a disposable local stack.

```sh
export BASE_URL=http://localhost:8080 EMAIL=<user> PASSWORD=<password> TEAM_ID=<team uuid> SERVICE_ID=<service uuid>
k6 run --summary-export=docs/performance/raw/login.json loadtest/login.js
k6 run --summary-export=docs/performance/raw/incidents.json loadtest/incidents.js
k6 run --summary-export=docs/performance/raw/dashboard.json loadtest/dashboard.js
k6 run --summary-export=docs/performance/raw/alerts.json loadtest/alerts.js
```

Record results in [docs/performance/results.md](../docs/performance/results.md) together with the machine, date and data volume.
