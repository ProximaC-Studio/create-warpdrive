# Development notes

## References

- Create's [NeoForge dependency guide](https://wiki.createmod.net/developers/depend-on-create/neoforge-1.21.1) supplies the Create Maven coordinates and release-aligned build number.
- The [Create addon template](https://github.com/StaticFX/create-addon-template) and [discussion](https://www.reddit.com/r/CreateMod/comments/1lc4b58/) informed the project setup.
- [AeroWarptics](https://github.com/ICEconchy/Aerowarptics) documents its use of Sable sublevels, local/world poses and connected hulls. Its code and assets are CC BY-NC-SA 4.0 and are not included here. Review that license before adapting any of them.
- [Sable source](https://github.com/ryanhcode/Sable) is the reference for the future ship integration.

## Current implementation

The Armillary uses Create kinetic input and local ring animation. SableFieldLocator measures the owning sublevel and Sable-reported connections in the owner’s plot space. The server advances field progress and sends bounds and the preview start tick to clients. CompressionCurve supplies the reversible 90-tick sequence. FieldRenderer draws a world-space surface and bands. LensPass samples the scene color and depth after the level render to bend the background around visible fields.

The lens pass handles up to four visible fields and is skipped for a camera inside the field, Fabulous graphics, Iris or Oculus. It uses a screen-space approximation and cannot reveal geometry hidden behind foreground objects. The preview does not move ships. Rendering and Sable integration have not been verified in game.

## Validation

Run `./gradlew build` with Java 21 for the bounds and compression checks. In game, test the field from above, below and around a moving ship. Check foreground occlusion, charging, power loss, window resizing and the graphics fallbacks. Test connected hulls and synchronization on a dedicated server. The locator samples bounds every ten ticks while active, and only includes connections reported by Sable.

## Experimental relocation

JumpService validates the ship and landing box on the server, then queues the crossing for the server post-tick event. At the flash it rechecks the active Armillary, power, bounds, loaded chunks and collisions. PassengerManifest snapshots Sable-tracked entity riding trees before the jump, then translates their positions after the physics teleport. Players receive a vanilla teleport. JumpNotice lets clients rebase old Sable snapshots across the discontinuity for a short period. This behavior needs a live integration test.

The implementation permits only unconnected hulls in the same dimension. Untracked entities near the hull are rejected and passenger count is capped at 64. Its bounding-box checks are deliberately conservative. Sable-reported connections are rejected. The destination is selected per player through a server command and is cleared on logout.

## Validation

Run `./gradlew build` with Java 21 for bounds, compression, jump geometry and snapshot-side checks. In a backed-up test world, try an empty ship, players standing on deck, mobs, seated riders, an obstructed destination, unloaded chunks, power loss, nearby entities, a connected hull and a second jump during cooldown. Check pose synchronization with a second client and verify the ship after restarting the world. Check the lens from above and below, window resizing and graphics fallbacks.

## Next integration

Validate passenger movement and snapshot rebasing with two clients, including riders and late tracking updates. Investigate Sable connection and constraint handling before enabling connected hulls. Cross-dimension transfer requires a separate design. Add navigation UI and arrival effects after the relocation path has been tested.

Avoid committing third-party mod jars. Check the installed Aeronautics/Sable versions against their API before adding compile dependencies.
