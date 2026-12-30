# Development notes

## References

- Create's [NeoForge dependency guide](https://wiki.createmod.net/developers/depend-on-create/neoforge-1.21.1) supplies the Create Maven coordinates and release-aligned build number.
- The [Create addon template](https://github.com/StaticFX/create-addon-template) and [discussion](https://www.reddit.com/r/CreateMod/comments/1lc4b58/) informed the project setup.
- [AeroWarptics](https://github.com/ICEconchy/Aerowarptics) documents its use of Sable sublevels, local/world poses and connected hulls. Its code and assets are CC BY-NC-SA 4.0 and are not included here. Review that license before adapting any of them.
- [Sable source](https://github.com/ryanhcode/Sable) is the reference for the future ship integration.

## Planned integration

The current block demonstrates Create kinetic input and local ring animation. It does not move ships. FieldBounds is a standalone geometry helper and is not yet connected to Sable.

Resolve the armillary's owning sublevel, collect the connected hulls, transform their bounds into a common world frame, and supply their corners to FieldBounds. Recompute when the hull changes. Use the resulting center and radius for a client-rendered field. Keep the armillary's placement independent of the field center.

Next implement server-authoritative warp state, destination validation and safe relocation. Synchronize phase, timing and field bounds to tracking clients and passengers. Add the field shader, lightning, transit and arrival effects with a non-shader fallback. Test moving and connected hulls, passengers and dedicated servers in game.

Avoid committing third-party mod jars. Check the installed Aeronautics/Sable versions against their API before adding compile dependencies.
