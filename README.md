# Sigma 26.4.1 — visual-only direct client migration

This branch is the in-progress migration of the old SigmaClient Minecraft 1.16.4 visual client to a
directly modified Minecraft 26.4.1 client. It does not use Fabric, Fabric API, ModernUI or a mod loader.

The Fabric-based SkyRat mod remains on `main` until this migration produces a runnable and verified
client. The final step of this work is to replace `main` with the migrated Sigma client.

## Current status

Imported the old SigmaClient visual-source packages for file-by-file migration:

- `com.mentalfrostbyte.jello.gui` (main menu, ClickGUI, panels, music player, IRC and other visual UI)
- Jello render helpers (`util.client.render`, `util.game.render`)
- settings UI types, GUI visual modules and module base classes
- Jello GUI resources under `assets/minecraft/com/mentalfrostbyte/gui`

They still target the old 1.16.4 screen and OpenGL APIs. The next phase is to replace those APIs with the
26.4.1 extraction/rendering APIs, remove all gameplay, network, audio, disk, chat and other non-visual
behavior, and add the 26.4.1 direct-client entry hooks and local build.

No Fabric or ModernUI runtime will be part of the final client.
