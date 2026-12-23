# Incursions

A Fabric mod for **Minecraft 26.2** focused exclusively on manually triggered cosmic incursion events.

## Design rules

- Single-player / integrated worlds only; no dedicated-server support.
- No villains and no bosses.
- Events begin only when the player runs `/in start`.
- The cinematic transitions daytime to night, creates a cosmic sky atmosphere, presents two planets, builds a distortion effect, brings the planets together, and finishes with a shockwave / world-merging visual.
- During the cinematic, the camera smoothly faces the event and player movement is locked.
- The player is invincible only for the cinematic lock period.
- On completion or cancellation, restore the player's prior movement, invulnerability, and world-time state.

## Build

Requires JDK 25. Run `gradle build`. The mod jar is produced in `build/libs/`.

## Compatibility

- Minecraft: 26.2
- Fabric Loader: 0.19.3
- Fabric API: 0.161.2+26.2
- Fabric Loom: 1.17
- Java: 25

The cinematic renderer and command controller are not implemented in this initial scaffold.
