# AI Combat Coach 0.2.0 — Fabric 26.3

This is an early interactive prototype for singleplayer and private LAN worlds.

## New in 0.2.0
- Responds to direct chat from the player who owns the nearby coach.
- Recognizes basic German chat intents and answers using scripted dialogue (not an LLM).
- Starts a first text-based spear-dash lesson.
- Can start sparring with `/coachbot spar` or chat: `Coach, kämpf gegen mich`.
- Fights back in melee after a living entity damages it.
- Stop sparring with `/coachbot stop` or `Coach stopp`.

## Commands
- `/coachbot spawn`
- `/coachbot mirror`
- `/coachbot inventory`
- `/coachbot follow`
- `/coachbot spar`
- `/coachbot teach spear`
- `/coachbot stop`
- `/coachbot despawn`

## Chat examples
- `Coach, hallo`
- `Coach, bring mir Speer-Dash bei`
- `Coach, weiter`
- `Coach, kämpf gegen mich`
- `Coach, stopp`
- `Coach, was kannst du?`

The coach only reacts to its owner while the owner is within 32 blocks. The dialogue is keyword-based and scripted. It is not a real AI conversation.

## Important features not yet implemented
- No speech input or spoken voice output yet.
- No Simple Voice Chat integration yet.
- No local speech/LLM/TTS models yet.
- No live keybind capture or input timing analysis yet.
- No animated spear-dash demonstration or automatic technique scoring yet.

## Build
Requires JDK 25. Run `./build.sh` (Linux) or `build.bat` (Windows). Gradle 9.8.2 is downloaded if needed.
Output: `build/libs/ai-combat-coach-0.2.0.jar`.

Fabric API 0.165.2+26.3 or later is supported.
