# Progress (newest first)

## 2026-12-25 — 3.0 step 1: the spider
- Did: Spider Egg item; meat feeds it (3 -> Stalker, 8 -> War-Mount); right-click to ride once grown; climbs walls ridden or following. Version 3.0.0-alpha.1. Ride-only test suite (smoke.yml suite=ride).
- Files: SpiderEggItem, SpiderPartnerEntity, ModItems, tools/data.py, lang_extra.txt, tools/ci/smoke.sh, smoke.yml, build.gradle
- Verified: build run 51776747466; ride run 51776746048: hatch, grow, mount, climbed a 7-block wall onto the ledge and crossed it. Feel, and the following spider climbing, not tested.
- Next: owner tries the ride (jar from the build run); fix from feedback, then step 2 (combat).

## 2026-12-25 — First slice plan written
- Did: wrote the new plan doc (open world, first hour, slice contents, work order, success checks). No code change.
- Files: SPEC.md (link to the doc)
- Verified: nothing to build.
- Next: owner reads it; then step 1, spider riding and climbing.

## 2026-12-25 — Redesign discussion, second round
- Did: checked ready-made options (Better Combat, Spell Engine, Trinkets, GeckoLib, structure mods, CC0 art); proposed a full Minecraft-native RPG design as mod + modpack. No code change.
- Files: SPEC.md
- Verified: nothing to build.
- Next: owner approves or adjusts; then design one playable slice.

## 2026-12-25 — Redesign discussion opened
- Did: researched popular RPG packs; proposed directions in chat (recommended: spider-centred expedition loop, built as one small polished slice first). No code change.
- Files: SPEC.md
- Verified: nothing to build.
- Next: owner picks a direction.

## 2026-12-25 — Rewritten old patch notes in the website brief
- Did: added section 7 (1.7.0 to 1.10.3 in clearer words) and a rule for older releases.
- Files: docs/eightfold-2.0-website-brief.txt, SPEC.md
- Verified: written from the owner's pasted page only; no code change.
- Next: owner sends the brief to the site's AI.

## 2026-12-25 — Website brief for 2.0
- Later fix: corruption is an artifact feature, not a weapon one; brief corrected.
- Did: wrote the brief for the site's AI (rewritten copy, 2.0 patch notes, archive and release template); version set to 2.0.0.
- Files: docs/eightfold-2.0-website-brief.txt, build.gradle, SPEC.md
- Verified: features taken from the game's lang file and code; build.yml after this commit.
- Next: owner fills release date, jar size, md5.

## 2026-12-25 — Restored the earlier item models
- Did: owner asked for the old models back; reverted the 84 item models to their pre-PR #1 versions, removed textures/item/3d and tools/fix_models.py. Read "old" as the models the mod had before PR #1.
- Files: models/item/*.json, textures/item/3d/, tools/fix_models.py, SPEC.md
- Verified: asset scripts run, no missing textures; build.yml after this commit. Not re-checked in game.
- Next: owner plays the new jar.

## 2026-12-25 — Phase 6, second game run
- Did: checked run 51698180532. Screens, 4-piece glow, 10 weapons, 9 Lords and 8 task bars work, no mod exceptions. Sky Weaver's gale blew the tester off the floating platform; knockback 1.6 -> 1.0.
- Files: BossTask.java
- Verified: screenshots of that run; build.yml after this commit. Fight length and difficulty not measured (needs real play).
- Next: owner plays the jar; fix and balance from their feedback.

## 2026-12-25 — Phase 6, first game run
- Did: extended the smoke run (new screens, armour, boss tasks). Found 62 hand-made item models rejected by 1.21.1 (illegal rotations / out of bounds); tools/fix_models.py bakes quarter turns, snaps other angles, shrinks oversized models and scales display back up. Fixed the script leaving the game menu open, which hid all weapon and boss shots.
- Files: tools/fix_models.py, models/item/*.json (62), tools/ci/smoke.sh
- Verified: run 51694525445 shows the new screens working; static check finds 0 illegal models. Weapons and bosses not yet seen in game.
- Next: rerun smoke, check weapons, bosses, tasks, armour glow.

## 2026-12-25 - Phase 5: journey and roguelike
- Did: a spider gift per Lord (web hook on Z, glide, climb, ...); Echoes with permanent upgrades at Orin; Heat 0-3; boss records and flawless bonus; Halls curses and 12-minute collapse.
- Files: Journey, LordEntity, Halls, Progress, ProgressState, Abilities, Npcs, client/Controls, lang_extra.txt.
- Verified: compile check by build.yml on this commit. Not played yet.
- Next: phase 6 (smoke test, fixes, balance, jar).

## 2026-12-25 - Kept the owner's 3D item models (PR #1)
- Did: rebased on the merged PR; asset scripts now skip JSON files that point at item/3d.
- Files: tools/data.py, tools/content.py, SPEC.md.
- Verified: full asset pipeline rerun leaves the tree unchanged; build.yml compile check.
- Next: phase 5.

## 2026-12-25 - Phase 4: vanilla-style GUI
- Did: six cursor-operated gear slots beside the inventory; advancement-style skill tree; Codex as a book; creative-style tester tabs; vanilla NPC panel.
- Files: client/{Ui,InventoryPanel,CharacterScreen,CodexScreen,TesterScreen,DialogueScreen}, Progress, lang_extra.txt.
- Verified: compile check by build.yml on this commit. Not looked at in game yet (phase 6).
- Next: phase 5 (journey, Halls runs, roguelike extras).

## 2026-12-24 - Phase 3: gear
- Did: white armor with coloured glow at 2/4 pieces and motes at 4; sets Thorn Warden and Shadow Wrap; six rings/amulets (gear slots 4-5); boss drops.
- Files: ArmorSets, AccessoryItem, Combat, SetEffects, Progress, ProgressState, Npcs, Tester, LordEntity, ModItems, client/ArmorGlow, tools/content.py, lang_extra.txt.
- Verified: compile check by build.yml on this commit.
- Next: phase 4 (vanilla-style GUI, including slots 4-5 which the old panel does not show).

## 2026-12-24 - Phase 2: fight feel and arenas
- Did: ground-slam telegraph, screen shake payload, per-Lord arena landmarks; smoke.yml now manual; added SPEC.md/PROGRESS.md.
- Files: LordEntity, ShakePayload, client/CameraShake, Combat, EightfoldClient, Structures, smoke.yml.
- Verified: compiles, phases 1 and 2 (build run 51590616013).
- Next: phase 3 (gear).

## 2026-12-24 - Phase 1: rigs and boss tasks (commit 7182078)
- Did: converter for the old pack's models; RigModel/RigRenderer; BossTask with two shield gates per Lord; phases; web-grab QTE.
- Files: tools/models.py, rigs/, textures/entity/rig/, client/RigModel, client/RigRenderer, BossTask, LordEntity, lang_extra.txt.
- Verified: not compiled at commit time.

## 2026-12-23 - First full build (commit 0aad1e9)
- Did: weapons, nine Lords, Haven, Halls, spires, progression, GUI, music, CI.
- Verified: build and smoke test passed (dedicated server + client screenshots). Owner has not played it yet.
