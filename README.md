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
- `src/main/java/com/mentalfrostbyte/jello/migration/SigmaHooks.java` is the entry point.

The first layer of the 26.4 rendering migration is also in place:

- Legacy Sigma TrueType fonts are exposed as Minecraft 26.4 font definitions under
  `assets/minecraft/font/sigma`, preserving the AWT FontMetrics line heights used by the original UI.
- `SigmaFonts` renders aligned text through the current `GuiGraphicsExtractor`.
- `SigmaUi`, `SigmaTexture`, `SigmaRenderContext` and `SigmaGl` provide 2D image/shape/scissor
  primitives and a compatibility bridge for the legacy retained-mode GUI drawing code.
- Minimal `org.newdawn.slick` compatibility types keep the old GUI source compiling without adding
  Slick, Skija or OpenGL rendering.

### Renderer probe

A temporary developer probe (`-Dsigma.migration.preview=true`) draws the legacy Jello main-menu
backdrop, logo and icon assets through the new helpers. It is not the migrated main menu and will be
replaced by the retained Sigma GUI classes. Add `-Dsigma.migration.screenshot=true` to save one
screenshot after the probe opens.

Build with JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.3'
.\gradlew.bat clean patchClient
```

The patched client is written to `build/libs/Sigma-26.4.1-client.jar`.

The scaffold was launched locally on Minecraft 26.4.1, both the `Minecraft.tick` and `TitleScreen`
hook markers appeared, and the renderer probe drew the legacy backdrop, icons and TTF text correctly.

## Next phase

Port the legacy visual source from `legacy/visual-src` into `src/main/java`, starting with the common
utilities, retained GUI base and then the actual main menu and ClickGUI. Replace the remaining 1.16.4
OpenGL/screen APIs with the 26.4.1 extraction/rendering APIs and remove all gameplay, network, audio,
disk, chat and other non-visual behavior. Once the client is verified, replace `main` with this
migration.

No Fabric or ModernUI runtime will be part of the final client.
