# Development notes

## References

- Create's [NeoForge dependency guide](https://wiki.createmod.net/developers/depend-on-create/neoforge-1.21.1) supplies the Create Maven coordinates and release-aligned build number.
- The [Create addon template](https://github.com/StaticFX/create-addon-template) and [discussion](https://www.reddit.com/r/CreateMod/comments/1lc4b58/) informed the project setup.
- [AeroWarptics](https://github.com/ICEconchy/Aerowarptics) documents its use of Sable sublevels, local/world poses and connected hulls. Its code and assets are CC BY-NC-SA 4.0 and are not included here. Review that license before adapting any of them.
- [Sable source](https://github.com/ryanhcode/Sable) is the reference for the future ship integration.

## Current implementation

The Armillary uses Create kinetic input and local ring animation. SableFieldLocator measures the owning sublevel and Sable-reported connections in the owner’s plot space. The server advances field progress and sends bounds and the preview start tick to clients. CompressionCurve supplies the reversible 90-tick sequence. FieldRenderer draws a world-space surface and bands. LensPass samples the scene color and depth after the level render to bend the background around visible fields.

The lens pass handles up to four visible fields and is skipped for a camera inside the field, Fabulous graphics, Iris or Oculus. It uses a screen-space approximation and cannot reveal geometry hidden behind foreground objects. The preview does not move ships. Rendering and Sable integration have not been verified in game.

## Navigation console

NavigationService resolves the console and nearest Armillary on the server. It requires a nearby player with an open console session and rate-limits requests. TerrainGrid samples a fixed 25 by 25 grid at eight-block spacing from loaded chunks. The client interpolates contour lines and projects the hull bounding boxes into a 3D wireframe. The display is approximate and does not include caves or exact block geometry.

NavRequest carries the selected coordinates to the server. Engagement uses the same JumpService validation as the command workflow. NavReply contains terrain and hull telemetry. Opening or refreshing the screen never forces a chunk load.

## Validation

Run `./gradlew build` with Java 21 for the bounds and compression checks. In game, test the field from above, below and around a moving ship. Check foreground occlusion, charging, power loss, window resizing and the graphics fallbacks. Test connected hulls and synchronization on a dedicated server. The locator samples bounds every ten ticks while active, and only includes connections reported by Sable.

## Experimental relocation

JumpService validates the ship and landing box on the server, then queues the crossing for the server post-tick event. At the flash it rechecks the active Armillary, power, bounds, loaded chunks and collisions. PassengerManifest snapshots Sable-tracked entity riding trees before the jump, then translates their positions after the physics teleport. Players receive a vanilla teleport. JumpNotice lets clients rebase old Sable snapshots across the discontinuity for a short period. This behavior needs a live integration test.

WarpGroup requires a closed Sable-reported connection set of at most eight hulls, with no outside loading dependencies. GroupRelocator translates each body in one server tick, preserving orientations and relative offsets. It attempts to restore poses and velocities if a backend call fails midway. Recovery is best effort. The passenger manifest is deduplicated across hulls and capped at 64 entities. Untracked entities near the hulls are rejected. Combined bounds and destination checks are deliberately conservative.

ArrivalRenderer draws world-space streaks, arcs and wavefronts. ArrivalCurve controls their timing, and LensPass supplies the expanding lens where supported. The server synchronizes the arrival flag after a successful jump. The destination is selected per player through a server command and is cleared on logout.

## Validation

Run `./gradlew build` with Java 21 for bounds, compression, jump geometry, snapshot-side, connected-group and terrain-grid checks. In a backed-up test world, try an empty ship, players standing on deck, mobs, seated riders, an obstructed destination, unloaded chunks, power loss, nearby entities, connected hulls, an outside dependency and a second jump during cooldown. Check pose synchronization with a second client and verify the ship after restarting the world. Check the lens from above and below, window resizing and graphics fallbacks. Test console opening, panning, unloaded terrain, altitude selection, invalid destinations, moving ships and multiplayer interaction.

## Next integration

Validate passenger movement and snapshot rebasing with two clients, including riders and late tracking updates. Validate docked hulls, joints and recovery with the installed Sable physics backend. Connections not reported by Sable cannot be guaranteed to survive a jump. Cross-dimension transfer requires a separate design. Validate the console and its terrain sampling in game before expanding the map to exact hull geometry.

Avoid committing third-party mod jars. Check the installed Aeronautics/Sable versions against their API before adding compile dependencies.
