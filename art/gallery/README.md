# Gallery images

The CurseForge gallery images in this folder (`nerotrees_gallery_<slug>.jpg`, 1920x1080, no overlay) are captured
automatically from the game and saved as JPEG to keep them small. A few are cropped. The ones in the wiki are the same
pictures at 1280x720, in `wiki/images/`.

## Captions for the store page

In this order, elders first:

| Picture | Title | Caption |
|---------|-------|---------|
| `elders` | A grove of elders | Some of the twelve species, fully grown. Every one starts as a seed in your hand. |
| `face` | Elders have faces | Come close and an elder wakes up, looks at you and shows its mood. |
| `ancestor_heart` | The heart of an Ancestor | Under a giant Ancestor tree lie rooms among the roots. This one holds its glowing heart. |
| `stages` | From seed to elder | Trees grow block by block, day by day, through every stage. |
| `veinroot` | Veinroot | Its roots drink ore from the ground, and the ore ripens as fruit in its crown. |
| `lantern_willow` | Lantern Willow | Curtains of hanging lights that glow all night. |
| `emberpalm` | Emberpalm | Colours like cooling fire. Beside lava it needs no water. |
| `airbloom` | Airbloom | On a world without air, you can breathe around it. |
| `frostspire` | Frostspire | Tiers of aurora. It freezes still water around it. |
| `voidbloom` | Voidbloom | It grows downwards, with its roots in the air. |
| `chimewood` | Chimewood | It rings when somebody walks past, always in tune. |
| `grafts` | Grafting | One tree, several crowns: graft branches of other species onto it. |
| `woken_oak` | Waking a tree | Heartsap gives an ordinary tree a Heart and a face. Its own blocks stay as they were. |
| `ancestor_geode` | Crystal room | Another room under an Ancestor, full of crystals. |
| `night` | Evening in the grove | Frostspire, Voidbloom and their neighbours at dusk. |

## Run it

```
./gradlew :fabric:26.4.1:captureGallery
```

(`gradlew.bat` on Windows.) This is a **local** task: it opens a Minecraft window on your desktop, creates a throwaway
creative world, builds the showcase scene, saves a 1920x1080 PNG per shot here
(`nerotrees_gallery_<nn>_<slug>.png`, not committed) and closes the game. Leave the
window alone while it runs.

It is opt-in. Nothing in the normal build depends on it (`build`, `check`, `assemble` and the publish tasks never run
it), and its code lives in the Fabric 26.4.1 `gametest` source set (`fabric/src/gametest/`), which is not part of the
released mod jar. Crash reporting is switched off for the capture run's own game folder
(`fabric/versions/26.4.1/runs/trees/`).

The images contain no player data: the HUD, hand and chat are hidden, no player names are in frame, and the run uses the
development placeholder account.

## How a shot works

The shots are data, in `fabric/src/gametest/resources/gallery_shots.json`:

- `origin`: where the player stands (`pos`, `yaw`, `pitch`) while commands run. Yaw 0 looks south, 90 west, 180 north,
  -90 east; positive pitch looks down.
- `setup`: commands run once at the origin, normally a floor and the mod's own `gallery` command.
- `shots`: for each one, `commands` run at the origin, then the camera is pinned at `camera` (the player's feet; the
  eye is 1.62 higher) with `yaw` and `pitch`, and the frame is saved as `nerotrees_gallery_<nn>_<slug>.png`. A shot with
  `open` right-clicks that block first (stand within reach), and a shot with `useItem` uses the item in the main
  hand, so the frame shows the screen that opens. Further shot options: `sneak` (sneak while opening), `key` (press a
  key, such as `"m"`), `screen` (open a client screen by class name), `invoke` (call methods of the open screen by
  name), `hud` (show the HUD for this shot), `from` (stand there first, near enough to wake a face)
  and `renderDistance`. `{player}` in a command is the capture account's
  name.

In a command list, `wait <ticks>` waits, a command that starts with `/` is sent by the player, and any other runs on
the server as the player.

## Add or retune a shot

Edit `gallery_shots.json`, run the task again and look at the result.

## Graphics backend

The capture runs on OpenGL: the task writes that choice into the run directory's `options.txt` before the game starts.
On a new checkout the game may write its own options first and stop with a graphics device error; run the task
again and it uses OpenGL.
