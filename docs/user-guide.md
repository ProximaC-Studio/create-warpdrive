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

## Run the Armillary

1. Place the Armillary.
2. Connect a Create Shaft to either end of its rotation axis. Use Create's wrench to adjust the axis if needed.
3. Supply rotation from a Create kinetic network. The three rings accelerate smoothly and small sparks appear as speed increases.
4. Stop the network to watch the rings slow down.

The Armillary currently consumes 8 stress units per RPM. Check the network's stress capacity if the rings do not turn. The direction of rotation follows the shaft.

## Current limitations

This release is a visual prototype. It does not select destinations, generate a ship-sized field, or teleport ships. Placing it on an assembled Aeronautics ship has not yet been verified in game.

If the block is missing, check the mod list and `logs/latest.log` for missing dependencies or version mismatches. If it is visible but stationary, check shaft alignment, network speed and stress capacity.
