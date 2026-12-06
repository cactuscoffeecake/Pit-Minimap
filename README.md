# Pit Minimap (Forge 1.8.9, client-side)

A terrain-only minimap for The Hypixel Pit. It never shows other players.

Zoomed out all the way, it shows the **whole Pit on a fixed, north-up map** and your arrow moves across it. Zoom in and your arrow stays centered while the map scrolls under it.

## First-time setup
1. Join the Pit and stand in the middle of the map.
2. Run `/pitmap center`.
3. Run `/pitmap area <blocks>` to set how far the map reaches from the center (default 100). Raise it if the edges are cut off, lower it to zoom in.

## Moving and resizing
- `/pitmap edit` opens an editor: drag the map to move it, scroll over it to resize it, ESC to save.
- `/pitmap size <60-300>`, `/pitmap pos <x%> <y%>`, `/pitmap corner <tl|tr|bl|br>`, `/pitmap opacity <20-100>`

## Controls (rebindable under Controls > Pit Minimap)
- M: toggle map
- Numpad +/-: zoom in/out (zoom out all the way to get the fixed full map)
- B: drop a quick waypoint at your position

## Commands: /pitmap (alias /pmap)
- Layout: `edit`, `size`, `pos`, `corner`, `opacity`
- Zoom: `zoom <12-300>`, `zoom full`, `center [x z]`, `area <20-300>` (size of the full map)
- Toggles: `toggle`, `coords`, `shade`, `pitonly`, `waypoints`, `rotate` (zoomed-in only)
- Waypoints: `wp add <name>`, `wp remove <name>`, `wp list`, `wp clear`

Settings and waypoints save to `config/pitminimap.cfg`.

## Build
Use the GitHub Actions workflow from the setup guide, or build locally with JDK 8 and Gradle 2.14.1.
