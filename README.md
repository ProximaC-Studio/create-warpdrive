# Create: Warpdrive

An experimental Create: Aeronautics addon for armillary-powered warp effects on Minecraft 1.21.1 / NeoForge.

## Current prototype

- Craftable Armillary with Create shaft input, rotating rings and procedural sparks
- Sable hull measurement with a three-block safety margin
- Synchronized field charging and a right-click compression preview
- A translucent field, screen-space gravitational lensing and a central flash

Power an Armillary on an assembled ship, wait for the field to charge, then right-click it with an empty hand. The preview compresses and restores the field over about 4.5 seconds. Ship relocation is not implemented. In-game rendering and integration still need validation.

See the [user guide and crafting recipe](docs/user-guide.md).

## Development

Use Java 21 and run `./gradlew build`. Use `./gradlew runClient` to launch the development client. Install a compatible Create: Aeronautics distribution and its dependencies in the development run's mods directory for integration testing. Third-party jars are not included.

The build uses Create 6.0.10 and NeoForge 21.1.233 for development. Check compatibility against the installed Aeronautics release.

See [development notes](docs/development.md) for references and the integration plan.
