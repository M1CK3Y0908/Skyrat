# Sigma 26.4.1 — visual-only direct client migration

This branch is the in-progress migration of the old SigmaClient Minecraft 1.16.4 visual client to a
directly modified Minecraft 26.4.1 client. It does not use Fabric, Fabric API, ModernUI or a mod loader.

The Fabric-based SkyRat mod remains on `main` until this migration produces a runnable and verified
client. The final step of this work is to replace `main` with the migrated Sigma client.

## Current status

The old Sigma visual source is imported for file-by-file migration under
`legacy/visual-src`. It is kept in its original package layout and is deliberately not compiled:

- `com.mentalfrostbyte.jello.gui` (main menu, ClickGUI, panels, music player, IRC and other visual UI)
- Jello render helpers (`util.client.render`, `util.game.render`)
- settings UI types, GUI visual modules and module base classes
- Jello GUI resources under `assets/minecraft/com/mentalfrostbyte/gui`

A direct-client build scaffold is in place:

- `build.gradle` downloads the official Minecraft 26.4.1 client and compile-time libraries into the
  ignored `.direct/` directory.
- `tools/patcher` merges the Sigma payload into the official client jar, strips the official jar
  signatures, and injects the visual entry hooks into `TitleScreen`, `Minecraft` and `Hud`.
- `src/main/java/com/mentalfrostbyte/jello/migration/SigmaHooks.java` is the temporary entry point.
  It currently only records that the injected hooks are alive; the title screen is still vanilla.

Build with JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.3'
.\gradlew.bat clean patchClient
```

The patched client is written to `build/libs/Sigma-26.4.1-client.jar`.

The scaffold was launched locally on Minecraft 26.4.1 and both the `Minecraft.tick` and
`TitleScreen` hook markers appeared in the client log. The visual UI itself has not been ported yet.

## Next phase

Port the legacy visual source from `legacy/visual-src` into `src/main/java`, starting with the render
helpers and retained GUI base, then the main menu and ClickGUI. Replace the 1.16.4 OpenGL/screen APIs
with the 26.4.1 extraction/rendering APIs and remove all gameplay, network, audio, disk, chat and other
non-visual behavior. Once the client is verified, replace `main` with this migration.

No Fabric or ModernUI runtime will be part of the final client.
