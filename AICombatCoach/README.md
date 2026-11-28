# AI Combat Coach 0.3.0 — Fabric 26.3

A singleplayer/private-world prototype for Minecraft Java 26.3. This build adds a local LLM connector, a web-search retrieval step and Simple Voice Chat speech input/output.

## Requirements

- Minecraft 26.3, Fabric Loader 0.20.1+, Fabric API 0.165.2+26.3
- Java 25
- Simple Voice Chat 2.6.25 or newer (the mod and API must be installed in the instance)
- Ollama installed and running locally for AI chat
- Linux x86_64 for the automatic speech-model setup in this milestone

## Local AI and web search

The mod talks only to Ollama at http://127.0.0.1:11434; it does not send the full conversation or game data to a cloud AI service. The default local model is qwen3.5:4b.

1. Install Ollama on the same PC and start its local service.
2. In Minecraft run /coachbot ai setup. This asks the local Ollama service to download the model (several GB).
3. Run /coachbot ai status to check availability.
4. Spawn your coach and ask, for example: Coach, wie funktioniert Speer-Dash?

For each question, the mod searches DuckDuckGo's HTML search page and passes a few result titles, snippets and links to the local model. The search query leaves the PC; the LLM prompt and gameplay context are sent only to the local Ollama server. Search results may be blocked or change format, so the mod can fall back to a model-only response. The model is instructed to treat fetched pages as untrusted source material.

## Simple Voice Chat

1. Install Simple Voice Chat 2.6.25+ in the Fabric instance.
2. Run /coachbot voice setup in a Linux x86_64 environment. This downloads the German Vosk speech model, Vosk native library, Piper and the German Thorsten voice (roughly 200–300 MB total; actual download size can vary).
3. Run /coachbot voice status.
4. Speak through Simple Voice Chat and start the request with the wake word Coach, for example: Coach, wie funktioniert Speer-Dash?

Vosk speech recognition runs locally. Piper produces local German speech. Voice audio is played through an entity audio channel attached to your coach and filtered to its owner. Speech models and binaries are stored under config/ai-combat-coach/voice/. No automatic model download occurs until the setup command is used.

## Commands

- /coachbot spawn
- /coachbot mirror
- /coachbot inventory
- /coachbot follow
- /coachbot spar
- /coachbot stop
- /coachbot teach spear
- /coachbot ai setup
- /coachbot ai status
- /coachbot voice setup
- /coachbot voice status
- /coachbot despawn

## Current limits — read this

- The LLM can explain techniques using search results, but this build does not have a general autonomous Minecraft tool/agent that can reproduce arbitrary techniques.
- The CoachBot can currently perform ordinary melee sparring. It cannot yet execute a Spear Dash, inspect your live key presses, measure input timings, or grade your technique automatically.
- If the bot says a technique has been tried in-game, that is not supported by this build; the model prompt explicitly tells it not to claim tests it did not perform.
- The first spear lesson remains text-based.
- Voice recognition is wake-word based (say Coach first). Automatic setup is currently Linux x86_64 only.
- Internet search needs a working internet connection. If the search provider blocks requests, AI answers can still use the local model but will not have fresh sources.

## Build

Requires JDK 25. Run ./build.sh (Linux) or build.bat (Windows). Gradle 9.8.2 is used by CI. Output: build/libs/ai-combat-coach-0.3.0.jar.
