# Eightfold - rules and decisions

## Project
Minecraft Java 1.21.1 Fabric RPG mod inspired by Spider Riders. Repo Deskiiiikun/eightfold (private).
Goal: a complete, premium, balanced journey with visible progression and VFX. Owner writes Egyptian Arabic; reply in it.
Plan doc (Claude Doc): https://claude.ai/artifact/LsisJpmrUzGEmVLJeDAjL2

## Owner's rules
- One consistent design, no "AI slop". Vanilla / pixel-art GUI (real inventory slots, RLCraft / Prominence feel).
- Free to diverge from the original blueprint and add ideas; very hard features may be dropped.
- Solo play is the main mode; MMO/RPG, roguelike and indie elements for variety.
- Use the models from the old 1.10.3 pack (bosses, scorpion, partner, NPCs); the rest of that old mod is weak.
- Bosses are not just hitting: 2 or 3 phases with tasks mid-fight (mine, sneak, take cover, QTE).
- More armor sets and artifacts with thoughtful passives and builds; armor is white and glows when its 2/4-piece bonus is active.
- Save tokens. Clean code that works. Build phase by phase; gameplay testing is one final phase.
- The owner's computer has limited internet and disk: everything is built in the cloud (GitHub Actions).

## Current decisions
- (old, superseded 2026-12-25) Item models with textures in item/3d/ (owner's PR #1) are hand-made; asset scripts must not overwrite them.
- (old, superseded 2026-12-25) 3D item models must stay loadable on 1.21.1: after editing them run tools/fix_models.py (legal angles and bounds only, design unchanged).
- Current (owner, 2026-12-25): use the earlier item models from before PR #1, not the 3D set. The 3D set stays in git history (merge 1f5192f).
- Current: compile check (build.yml) after each phase; smoke.yml (in-game run) is manual, final phase only.
  Old: "no testing of any kind until the end" (conflicts with CLAUDE.md "verify by building").
- English and Arabic lang rows go in tools/lang_extra.txt (key|en|ar). Asset scripts, in order:
  textures.py, data.py, content.py, then `python3 -I tools/models.py <old-pack-dir>`.
- Rigs: assets/eightfold/rigs/*.json loaded by RigModel. Boss tasks: BossTask.create(lord, gate).
- Commits that should not build use [skip ci].

- Release name is 2.0 (version 2.0.0). (old, superseded 2026-12-25: 1.10.3 notes stay word for word.) Current: old releases keep their files and facts, but their patch-note wording is rewritten; website copy brief is docs/eightfold-2.0-website-brief.txt and must list only real 2.0 features.

- Under discussion (owner, 2026-12-25): the mod feels cheap (village, NPC talk, weapon looks, some ideas unfit for Minecraft). Open to a completely new concept that keeps the core; wants an addictive RPG like RLCraft / Vault Hunters / Prominence. No mod changes until a direction is agreed.

- Redesign constraints (owner, 2026-12-25): only mechanics that suit Minecraft; ready-made mods/systems and free textures are welcome; full RPG experience (exploration, combat, loot, progression).

- Direction approved (owner, 2026-12-25): spider-centred RPG as our mod plus ready-made mods; NOT linear: infinite world, eight repeating land types, any order. First slice plan: https://claude.ai/artifact/4RYsM6eRRrq6vkzWmZP75A. The old phase 6 (testing the current mod) is paused; the current 2.0 build stays as is until the slice plan is agreed.

- Current (owner, 2026-12-25): start building the new direction as version 3.0. The 2.0 build is commit ddde8b5 (run 51703408192); the website brief describes 2.0 only.
- 3.0 work order (from the plan doc): 1 spider ride/climb (owner tries it alone), 2 combat, 3 loot, 4 nest, 5 village, 6 Forest Fang, 7 pack. Current: step 1.

## Phases
1. [done] New rigs + shield-gate/task engine.
2. [done] Nine bosses' tasks, phases, slam telegraph, screen shake, arena landmarks.
3. [done] White armor sets that glow on 2/4 pieces (about 12, unique passives); artifacts Core/Crown/Fang/Seal with 2/4 bonuses; builds.
4. [done] Vanilla-style GUI: artifact/ring/necklace slots in inventory, skill tree like Advancements, Codex book, tester tabs.
5. [done] Journey: spider ability per Lord, Shifting Halls runs (keys, objectives, boons, curses), Echoes meta currency,
   Heat levels, challenges, boss records, bounties.
6. [next] Testing: build, smoke run, fix, balance, deliver jar. Balance targets are in the plan doc (journey ~15 h,
   fights 3-7 min, no one-shots).
