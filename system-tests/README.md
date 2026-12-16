# System and browser tests

Runs ST-01 to ST-05 and the browser cases FT-48, FT-49 and IT-10 against the running app.
It needs Node 22+ and Google Chrome, and no npm packages.

## Run

Use three terminals, all started from the project folder.

```sh
# 1. Backend. Either use PostgreSQL (the normal app config):
cd backend && JWT_SECRET=test-secret-key-that-is-long-enough-for-hs256-signing \
  ./mvnw spring-boot:run -Dspring-boot.run.arguments="--app.security.lock-duration-minutes=1"
#    or use the H2 test database (this is how the recorded results were produced):
cd backend && mvn spring-boot:test-run \
  -Dspring-boot.run.arguments="--app.security.max-failed-attempts=5 --app.security.lock-duration-minutes=1"

# 2. Frontend (proxies /api to :8080)
cd frontend && npx vite --port 5173

# 3. Tests
cd system-tests && MAX_ATTEMPTS=5 LOCK_MINUTES=1 node run-system-tests.mjs
```

`MAX_ATTEMPTS` and `LOCK_MINUTES` must match the server's `app.security.*` values. `JWT_SECRET` must match the
server's secret, because ST-03 signs its own expired token with it.

Results are written to `results/system-results.md`, `results/system-results.json` and `results/screenshots/`.
ST-06 and ST-07 are recorded as NOT RUN because the SRS sets no performance or compatibility targets.
