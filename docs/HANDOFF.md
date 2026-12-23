# Current Status & Handoff (2026-12-23)

Arda is switching to a laptop for ~3 weeks. Everything is committed and pushed to `main`.

## Where things stand
- Sprint 2 + Sprint 3 test layer complete: **24 tests green on main** (`mvn test`).
- Deployment pipeline done (issue #40 closed): git tag -> CI jar artifact -> manual SM deploy -> smoke 200 -> rollback rehearsed -> H2 file persistence verified.
- **Live demo:** https://appsdm.playkaptan.org (public for now).

## Tags
- `sprint-2`, `sprint-3` — sprint closures
- `rc-0` — Sprint 2 application code
- `rc-1` — current application code

## Open items
- #36 Sprint 3 plan (living document), #1 project record, #6 quality constraints, #9/#24 sprint plans (living documents).
- Next milestones: Lab 13 live demo (Dec 30), Checkpoint 04 submission (Jan 4-5, Arda submits), final report A-I (Dec 31 - Jan 5), defense statements (each member writes in their own words, template early Jan), Lab 15 final demo + defense (Jan 13).

## Laptop setup checklist
1. Install **Java 17**, **Maven**, **Git**.
2. `git clone https://github.com/Katan21/study-planner` then `mvn test` — expect 24 tests green.
3. Live app is viewable at https://appsdm.playkaptan.org (no key needed).
4. Deploying from the laptop requires a new SSH key pair added to CT109 `authorized_keys` (public key via main chat). The current deploy key stays on ARDAKASA.

## Deploy scripts (on the server)
`/opt/study-planner/{start,smoke,deploy,rollback}.sh` — see README "Deployment" section.
