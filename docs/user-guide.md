# Using Create: Warpdrive

## Install

1. Install Minecraft 1.21.1 with NeoForge 21.1.233 or newer.
2. Install Create 6.0.10 and Create: Aeronautics 1.3.0 or newer, along with their required dependencies.
3. Put the Warpdrive JAR in the instance's `mods` folder. Install the same mod set on the server and each client for multiplayer.
4. Launch the game and check that Create: Warpdrive appears in the mod list.

## Craft the Armillary

Use a crafting table with this shaped recipe.

| | | |
| --- | --- | --- |
| Empty | Brass Ingot | Empty |
| Brass Ingot | Shaft | Brass Ingot |
| Empty | Amethyst Shard | Empty |

The recipe produces one Armillary. Brass Ingots and the Shaft come from Create. You can also find the block in the Redstone Blocks creative tab or use `/give @s warpdrive:armillary` with commands enabled.

## Craft the Navigation Console

Use this shaped crafting recipe.

| | | |
| --- | --- | --- |
| Empty | Brass Ingot | Empty |
| Redstone Dust | Compass | Redstone Dust |
| Empty | Brass Ingot | Empty |

The recipe produces one Navigation Console. It is also available in the Redstone Blocks creative tab.

## Run the Armillary

1. Place the Armillary.
2. Connect a Create Shaft to either end of its rotation axis. Use Create's wrench to adjust the axis if needed.
3. Supply rotation from a Create kinetic network. The three rings accelerate smoothly and small sparks appear as speed increases.
4. Stop the network to watch the rings slow down.

The Armillary currently consumes 8 stress units per RPM. Check the network's stress capacity if the rings do not turn. The direction of rotation follows the shaft.

## Preview the ship field

Assemble the ship with Create: Aeronautics, then power the Armillary through its shaft. The field is intended to grow over roughly five seconds and shrink when power stops. Its center is calculated from the owning Sable sublevel and its reported connected sublevels, with a three-block margin. The Armillary may sit anywhere on the hull.

## Run the compression preview

Once the field is fully charged on an assembled ship, right-click the Armillary with an empty hand. The field expands slightly, compresses toward its center, flashes and grows back over about 4.5 seconds. Keep the shaft powered throughout. Removing power cancels the preview.

View the ship from outside to see the lensing around the field. The lens pass is disabled inside the field and when Fabulous graphics, Iris or Oculus are active. The world-space field remains visible when the lens pass is disabled.

## Navigate with the console

1. Place the Navigation Console on the assembled ship or a member of its connected group. Place and power an Armillary on the group.
2. Right-click the console with an empty hand. The radar shows server-sampled terrain with contours every 16 blocks. Dark checkerboard areas have no loaded terrain data.
3. Click the radar to select X and Z. Where terrain is available, the console sets altitude eight blocks above the sampled surface. Use **Y -8** and **Y +8** to adjust it.
4. Use **West**, **East**, **North** and **South** to move the scan center. The scan center can be up to 256 blocks from the field center.
5. Check the hull bounds, field charge and destination distance. Press **Engage Warp** when charged. Remain aboard for the flash. The server checks the destination again at the crossing.
6. Press **Esc** to close the console.

The hull display is a wireframe of each hull's bounds and the enclosing field. The console uses the nearest Armillary in the group. Stay within eight blocks of the console while it is open. Terrain is sampled from already loaded chunks and the console does not load distant terrain. A visible map is not a guarantee of clear landing space.

## Jump to a destination

You can also run `/warpdrive destination <x> <y> <z>` in the same dimension, then right-click a charged Armillary with an empty hand. Coordinates mark the field center and may be relative. Use `/warpdrive clear` to remove the selection. With no selected destination, right-clicking the Armillary runs the visual preview only.

The compression sequence crosses after about 2.5 seconds. Remain aboard for the flash. On arrival, an expanding wave, lightning and radial streaks fade over roughly two seconds.

## Jump restrictions

The prototype supports a closed group of up to eight Sable-connected hulls in the same dimension. Place the Armillary on any member of the group. All members move by the same offset and retain their relative orientations. The destination must be 8–256 blocks from the field center, inside the world border and build height, outside the shipyard, in loaded chunks and free of blocks, other ships and entities. The combined world-aligned bounding box must fit within 64 blocks on each axis and 32,768 cubic blocks. Checks are conservative and may reject a clear space near terrain or bystanders.

The jump supports up to 64 world-space entities, including riding trees, that Sable tracks with the hull. Untracked entities near the source block the jump. Destination space must be clear. Players and seated riders should be tested in multiplayer before use in a valued world. Connections must be reported consistently by Sable. Groups with outside loading dependencies are rejected. Cross-dimension jumps remain unsupported. Rendering and relocation have not yet been verified in game.

If the block is missing, check the mod list and `logs/latest.log` for missing dependencies or version mismatches. If it is visible but stationary, check shaft alignment, network speed and stress capacity.
