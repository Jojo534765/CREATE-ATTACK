# AI Combat Coach 0.1.3 — Fabric 26.3

This compatibility build targets Fabric API 0.165.2+26.3 or later.

## Commands
- `/coachbot spawn` — spawn coach and mirror your inventory/equipment.
- `/coachbot mirror` — refresh its independent copy.
- `/coachbot inventory` — list the copied inventory in chat.
- `/coachbot follow` — toggle following.
- `/coachbot despawn` — remove owned bots within 64 blocks.

The coach is a server-side humanoid PathfinderMob. Inventory stacks are copied, not moved, and saved with the entity. Integrated singleplayer/LAN is allowed. Dedicated servers require explicit allow-list configuration.

## Build
Requires JDK 25. Run `./build.sh` on Linux or `build.bat` on Windows. The script downloads Gradle 9.8.2 if needed. Output: `build/libs/ai-combat-coach-0.1.3.jar`.

Local AI, key analysis, skill playback and Simple Voice Chat are not in this version yet.
