# Study Planner

Semester project for **Software Development Methodologies** (L1, Group 3).

## Product Goal
A web application where university students enter their exam dates and
the system generates an automatic day-by-day study plan with countdown
and warnings.

## Team
- Baiastan Sadyrov
- Arda Ulaş Kılıçkaya
- Ali Abdullayev
- Bohdan Shemet

## Status
- [x] Team formed
- [x] Product goal defined
- [ ] Product goal confirmed with instructor (instructor redirected: "keep working" — goal executed autonomously by SM)
- [x] Backlog on issue board

## Tech Stack
- Backend: Spring Boot (Java 17+), REST API
- Storage: H2 (file-based in deployed environment)
- Frontend: plain HTML + JavaScript (fetch)
- CI: GitHub Actions (build + test); release workflow builds a versioned jar artifact on tags

## Links
- Issue board: https://github.com/Katan21/study-planner/issues

## How to Run
1. `git clone https://github.com/Katan21/study-planner`
2. `mvn spring-boot:run`
3. Open http://localhost:8080

## Deployment (Lab 13 — delivery)

**Release path:** git tag (`rc-*`, `sprint-*`, `v*`) -> GitHub Actions
`release` workflow builds the jar and uploads a **versioned artifact** ->
manual deploy approval by the Scrum Master -> SSH deploy to the demo
server -> smoke checks -> rollback to the previous release.

**Demo server:** Debian 12 container (hostname `sdm-study-planner`),
reachable over SSH via the Cloudflare Access tunnel `sdm.playkaptan.org`
(key-based auth only; no passwords or secrets in repo/docs).

**Server layout:** `/opt/study-planner/{start,smoke,deploy,rollback}.sh`,
released jars in `releases/`, H2 file DB in `data/studyplanner.mv.db`
(persists across restarts; back up this file before major upgrades).

**Deploy (from a workstation with tunnel access and the deploy key):**
```
# 1. build the jar from a tag (reproducible; CI builds the same tag)
git checkout rc-1 && mvn -q -DskipTests package
# 2. copy the jar to the server incoming dir
#    (same ProxyCommand as SSH: cloudflared access ssh --hostname sdm.playkaptan.org)
scp target/study-planner-0.0.1-SNAPSHOT.jar root@sdm.playkaptan.org:/opt/study-planner/incoming/rc-1.jar
# 3. deploy + smoke (index/exams/plan must all return 200)
/opt/study-planner/deploy.sh rc-1 /opt/study-planner/incoming/rc-1.jar
# 4. rollback to the previous release if needed
/opt/study-planner/rollback.sh
```

**Configuration:** port 8080; H2 file URL and `ddl-auto` are passed at
deploy time in `start.sh` (environment-specific values stay out of source.
