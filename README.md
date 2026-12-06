# NOCTURNE: Die letzte Schicht

Ein spielbarer Browser-Prototyp eines atmosphärischen First-Person-Horrorspiels. Das Repository enthielt zuvor nur einen kurzen Minecraft-Server-README und keinen vorhandenen Game-Code; dieser Prototyp ist daher ein neuer Startpunkt statt einer Fortsetzung existierender Spiellogik.

## Starten

`index.html` in einem aktuellen Browser öffnen. Three.js wird über jsDelivr geladen, deshalb ist für den ersten Start eine Internetverbindung erforderlich. Funktioniert auf Bazzite/Linux und Windows mit aktuellem Firefox oder Chromium. Alternativ im Projektordner einen lokalen Webserver starten, z. B. `python3 -m http.server 8000`, dann `http://localhost:8000` aufrufen.

## Steuerung

- WASD: bewegen
- Maus: umsehen
- Shift: sprinten (kostet Ausdauer)
- Strg: schleichen
- Leertaste: springen
- F: Taschenlampe
- E: Questgegenstand aufnehmen
- Esc: Maus freigeben

## Im Prototyp enthalten

- 3D-Gebäude mit unterschiedlich großen Bereichen, dunkler Beleuchtung, Fog und Schatten
- Eigene, animierte Pippo-Maskottchenfigur mit leuchtenden Augen und Verfolgungslogik
- Taschenlampe, Sprinten, Schleichen und Springen
- Questkette mit vier Gegenständen und synthetischen Umgebungs-, Interaktions- und Schrittgeräuschen (Audio startet erst nach dem Klick)
- Maussteuerung via Pointer Lock

## Noch nicht enthalten

Das hier ist bewusst ein erster spielbarer Vertical Slice, kein vierstündiges fertiges Spiel: Online-Multiplayer, echte 3D-Asset-/Motion-Capture-Animationen, gespeicherter Spielfortschritt, vollständiges Leveldesign und mehrere Stunden Story brauchen weitere Entwicklungsarbeit. Die aktuelle KI jagt den Spieler im offenen Gebäudelayout; Türen, Kollisionen und echte Navigation durch komplexe Grundrisse müssen für einen größeren Level ergänzt werden.
