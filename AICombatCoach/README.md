# AI Combat Coach 0.1.2 — Fabric 26.3

Early client/server Fabric mod for a local combat-training companion.

## Commands
- `/coachbot spawn` — spawn coach and mirror your inventory/equipment.
- `/coachbot mirror` — refresh its independent copy.
- `/coachbot inventory` — list the copied inventory in chat.
- `/coachbot follow` — toggle following.
- `/coachbot despawn` — remove owned bots within 64 blocks.

The coach is a server-side humanoid PathfinderMob. Inventory stacks are copied, not moved, and saved with the entity. Integrated singleplayer/LAN is allowed. Dedicated servers require explicit allow-list configuration.

## Build
Requires JDK 25 and Gradle 9.8.2. Run `./build.sh` on Linux or `build.bat` on Windows. The script downloads Gradle 9.8.2 if needed; Java 25 is required. Output: `build/libs/ai-combat-coach-0.1.2.jar`.

This is source code, not yet a tested JAR. Local AI, key analysis, skill playback and Simple Voice Chat are future milestones.
