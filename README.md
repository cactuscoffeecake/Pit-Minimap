# Pit Minimap (Forge 1.8.9, client-side)

A terrain-only minimap for The Hypixel Pit. It never shows other players.

## Build
1. Install JDK 8.
2. Add a Gradle wrapper for Gradle 2.14 (the version ForgeGradle 2.1 needs), or use a 1.8.9 Forge template project and drop `src/` into it.
3. Run `gradlew setupDecompWorkspace`, then `gradlew build`.
4. The jar appears in `build/libs/`. Put it in your `.minecraft/mods` folder with Forge 1.8.9 installed.

## Controls (rebindable under Controls > Pit Minimap)
- M: toggle map
- Numpad +/-: zoom in/out
- B: drop a quick waypoint at your position

## Commands: /pitmap (alias /pmap)
- `toggle`, `rotate`, `coords`, `shade`, `waypoints`, `pitonly`
- `zoom <12-160>`, `size <60-200>`, `opacity <20-100>`, `corner <tl|tr|bl|br>`
- `wp add <name>`, `wp remove <name>`, `wp list`, `wp clear`

Settings and waypoints save to `config/pitminimap.cfg`.
