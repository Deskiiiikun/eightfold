# Progress (newest first)

## 2026-12-24 - Phase 2: fight feel and arenas
- Did: ground-slam telegraph, screen shake payload, per-Lord arena landmarks; smoke.yml now manual; added SPEC.md/PROGRESS.md.
- Files: LordEntity, ShakePayload, client/CameraShake, Combat, EightfoldClient, Structures, smoke.yml.
- Verified: see next entry's build note.
- Next: phase 3 (gear).

## 2026-12-24 - Phase 1: rigs and boss tasks (commit 7182078)
- Did: converter for the old pack's models; RigModel/RigRenderer; BossTask with two shield gates per Lord; phases; web-grab QTE.
- Files: tools/models.py, rigs/, textures/entity/rig/, client/RigModel, client/RigRenderer, BossTask, LordEntity, lang_extra.txt.
- Verified: not compiled at commit time.

## 2026-12-23 - First full build (commit 0aad1e9)
- Did: weapons, nine Lords, Haven, Halls, spires, progression, GUI, music, CI.
- Verified: build and smoke test passed (dedicated server + client screenshots). Owner has not played it yet.
