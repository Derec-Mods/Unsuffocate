[![Support me on Ko-fi](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/donate/kofi-singular-alt_vector.svg)](https://ko-fi.com/derexxd) 

> If this project helped you, please consider leaving some stars [on the Github](https://github.com/Derec-Mods)! 

Lightweight plugin that rescues suffocating mobs in a radius around you, heals them to full HP with 5 seconds of damage immunity, and teleports them to the nearest safe 2-block air pocket, your location, or specific coordinates.

Designed to be simple, server-friendly, and zero-overhead with no background listeners or tick tasks.

_This was created for use on my forever world, called "derex smp". Check it out in action, server ip: `mc.longhorns.dev`_

## Features
- On-demand `/unsuffocate` command with zero background tick overhead (no event listeners)
- Scans a configurable radius around you (default `40` blocks, max `150`) for non-player living mobs currently suffocating in blocks
- Restores rescued mobs to full HP and grants 5 seconds of damage immunity (`100` ticks)
- Teleports mobs asynchronously (`teleportAsync`) to their nearest safe 2-block-tall air pocket, your exact location (`me`), or `<x> <y> <z>` coordinates
- Tab-completes radius presets, `me`, and your current `x`, `y`, `z` block coordinates
- Uses zero-allocation `World#getType` checks with vertical-first search and per-command coordinate caching

## Commands
- `/unsuffocate` — Moves suffocating mobs within 40 blocks to their nearest safe spot
- `/unsuffocate <radius>` — Same as above with a custom radius (1–150)
- `/unsuffocate [radius] me` — Teleports suffocating mobs in the radius to your location
- `/unsuffocate [radius] <x> <y> <z>` — Teleports suffocating mobs in the radius to the given coordinates

Permission: `unsuffocate.use` (default: `op`)

## Join our dev discord!  
![Discord](https://i.imgur.com/u3V5mdF.png)
[https://discord.gg/HM5XEe6pW6](https://discord.gg/HM5XEe6pW6)

## ❤️ Credits:

Developed by DerexXD

CxrruptVxid for griefing a lot of villagers that caused us to code this mod

CoreProtect (IntelliDev)

License: MIT
