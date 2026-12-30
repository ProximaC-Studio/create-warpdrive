# Create: Warpdrive

An experimental Create: Aeronautics addon for armillary-powered warp effects and short-range ship jumps on Minecraft 1.21.1 / NeoForge.

## Current prototype

- Craftable Armillary with Create shaft input, rotating rings and procedural sparks
- Sable hull measurement with a three-block safety margin
- Synchronized field charging, gravitational lensing and a compression flash
- Same-dimension jumps for up to eight Sable-connected hulls with tracked passengers
- Cinematic arrival waves, lightning, star streaks and lensing
- Craftable navigation console with terrain contours, hull telemetry and warp controls

Place a Navigation Console on an assembled ship and right-click it. Select a destination on the radar, adjust altitude and engage when the Armillary is charged. The `/warpdrive destination <x> <y> <z>` command remains available.

This is a development build. Ship relocation and rendering still need in-game validation. Connected hulls and passenger synchronization are experimental. Cross-dimension jumps are not supported.

See the [user guide and crafting recipe](docs/user-guide.md).

## Development

Use Java 21 and run `./gradlew build`. Use `./gradlew runClient` to launch the development client. Install a compatible Create: Aeronautics distribution and its dependencies in the development run's mods directory for integration testing. Third-party jars are not included.

The build uses Create 6.0.10 and NeoForge 21.1.233 for development. Check compatibility against the installed Aeronautics release.

See [development notes](docs/development.md) for references and the integration plan.
