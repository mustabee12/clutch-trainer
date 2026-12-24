# Ultimate Clutch Trainer (Minecraft 1.21.11, Fabric)

**Status: not yet compiled or played.** Expect to fix some build errors on the first run.

## Build
- GitHub: upload the contents of this folder (including the hidden `.github` folder) to a new repository,
  open Actions, and download `clutchtrainer-jar`.
- Or locally with JDK 21: `./gradlew build` (Windows: `gradlew.bat build`). The JAR is in `build/libs`
  (use the one without `-sources`).

## Install
Install Fabric Loader 0.20.1+ for 1.21.11, then put the JAR and Fabric API in `mods`.
Back up your world first. Minecraft may warn about experimental settings (the mod adds a dimension).

## Controls
F4 toggle, J menu (both rebindable). Commands: /clutch toggle, random, endless, practice <id>, list,
preview <id>, enable/disable <id|all>, difficulty <easy|normal|hard|insane|random>,
randomize <height|surface|start|obstacles>, height <0-120>, interval <min> <max>,
skip, restart, pause, stats.

## Known limitations
- Single player only.
- Many of the 60 entries are variants of one mechanic (height, size, push, obstacles).
- Placing a block does not cancel fall damage, so block clutches are short void saves.
- Slime Wall and Honey Wall are replaced by placing an item at the foot of or beside a wall.
- The time limit is 10 s for every entry, and fall speed is vanilla apart from sideways pushes.
- Statistics show in chat, not in a separate screen. Preview is a text description. The HUD is a boss bar, titles and chat.
- Custom mode is made of enable/disable plus the difficulty, height and randomize commands.
- Keep the fall damage game rule on, or failures are not detected.

## Test checklist
Inventory and position restored after success, failure, skip, F4 off and quitting mid-fall;
arena empty afterwards; stats survive a restart; every entry from the menu; check latest.log.
