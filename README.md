# Create: Warpdrive

An experimental Create: Aeronautics addon for armillary-powered warp travel on Minecraft 1.21.1 / NeoForge.

## Current prototype

- A craftable armillary block accepting Create shaft rotation
- Three animated rings, a luminous core and procedural sparks
- Sable sublevel detection and a ship-sized translucent field preview
- Bounding-sphere calculation with a three-block margin

Power the Armillary aboard an assembled Sable ship to grow the field. The preview has not yet been verified in game. Warp relocation, gravitational lensing, transit and navigation screens remain planned.

See the [user guide and crafting recipe](docs/user-guide.md) for installation and operation.

## Development

Use Java 21 and run `./gradlew build`. Use `./gradlew runClient` to launch the development client. Install a compatible Create: Aeronautics distribution and its dependencies in the development run's mods directory for integration testing. Third-party jars are not included.

The build uses Create 6.0.10 and NeoForge 21.1.233 for development. The runtime metadata currently targets NeoForge 21.1.233 or newer. Check compatibility against the installed Aeronautics release.

See [development notes](docs/development.md) for references and the integration plan.
