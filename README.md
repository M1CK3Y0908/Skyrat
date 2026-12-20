# Sigma 26.4.1 — visual-only direct client migration

This branch is the in-progress migration of the old SigmaClient Minecraft 1.16.4 visual client to a
directly modified Minecraft 26.4.1 client. It does not use Fabric, Fabric API, ModernUI or a mod loader.

The Fabric-based SkyRat mod remains on `main` until this migration produces a runnable and verified
client. The final step of this work is to replace `main` with the migrated Sigma client.

![Migrated Sigma main menu running on Minecraft 26.4.1](docs/main-menu.png)

![Singleplayer hover state in the migrated Sigma main menu](docs/main-menu-hover.png)

## Current status

The retained Sigma main menu is now running on Minecraft 26.4.1 from the migrated 1.16.4 GUI source,
not from a re-creation:

- `MainMenuScreen`, `JelloMainMenu`, `MainMenuButton`, `FloatingBubble`, the retained
  `CustomGuiScreen`/`AnimatedIconPanel` tree, buttons, texts and the Jello render helpers have been
  moved file-by-file from `legacy/visual-src` into `src/main/java` and adapted to the 26.4 APIs.
- The three 3840x1080 Jello panorama layers, bubbles, logo, five icon buttons, top text buttons,
  version/copyright text and hover labels are rendered by that retained code.
- Hovering a main icon animates it and reveals its label; the top text buttons animate their
  underline. Main-menu input is forwarded at the original 20 Hz update cadence while drawing uses
  26.4's `GuiGraphicsExtractor` inside a design-pixel pose.
- Singleplayer opens the vanilla 26.4.1 `SelectWorldScreen`, Options opens `OptionsScreen`,
  Multiplayer is wired to `JoinMultiplayerScreen`, and Exit fades out and stops the client. The
  Singleplayer, Options and Exit paths were exercised locally against 26.4.1.
- Alt Manager, Switch, Realms and Changelog currently keep their visual hover/click animation but
  have no destination yet. Changelog needs the retained scroll panel widgets; the other destinations
  depend on the later visual-screen pass.
- Connected/click audio, ViaVersion version comparisons, alerts, loading overlays and other
  non-visual main-menu behavior have been removed.

The rest of the old Sigma visual source remains imported under `legacy/visual-src` in its original
package layout and is deliberately not compiled yet. This includes the ClickGUI, panels, music
player, IRC, profiles, settings UI and visual modules.

### Rendering and font migration layer

- Legacy Sigma TrueType fonts are exposed as Minecraft 26.4 font definitions under
  `assets/minecraft/font/sigma`, preserving the AWT FontMetrics line heights used by the original UI.
- `SigmaFonts` renders aligned text through the current `GuiGraphicsExtractor`.
- `SigmaUi`, `SigmaTexture`, `SigmaRenderContext` and `SigmaGl` provide 2D image/shape/scissor
  primitives and a compatibility bridge for the legacy retained-mode GUI drawing code.
- Minimal `org.newdawn.slick` compatibility types keep the old GUI source compiling without adding
  Slick, Skija or OpenGL rendering.
- `SigmaMenuHostScreen` is the minimal 26.4 `Screen` host that owns the retained root GUI and forwards
  mouse, scroll, keyboard and character input to it.

### Direct-client build

- `build.gradle` downloads the official Minecraft 26.4.1 client and compile-time libraries into the
  ignored `.direct/` directory.
- `tools/patcher` merges the Sigma payload into the official client jar, strips the official jar
  signatures, and injects the visual hooks into `TitleScreen`, `Minecraft` and `Hud`.
- `src/main/java/com/mentalfrostbyte/jello/migration/SigmaHooks.java` is the entry point. The title
  hook replaces the vanilla title screen with the migrated Sigma main menu.

Build with JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.3'
.\gradlew.bat clean patchClient
```

The patched client is written to `build/libs/Sigma-26.4.1-client.jar`.

Migration-only diagnostics behind JVM switches (`sigma.migration.screenshot`, `.debug`, `.pointer`
and `.autoClick`) are present while screens are being verified and will be removed before the final
client overwrite.

## Next phase

Port the remaining legacy visual source from `legacy/visual-src` into `src/main/java`:

1. Finish the main menu (Changelog scroll panel and the remaining visual-only destinations).
2. Port the ClickGUI, module panels, settings, music player, IRC, profiles, BrainFreeze and other
   retained visual screens.
3. Port the key-strokes display and other retained HUD visuals.
4. Remove all gameplay, network, audio, disk, chat and other non-visual behavior.
5. Remove migration diagnostics, run the full local verification and replace `main` with this
   migration.

No Fabric or ModernUI runtime will be part of the final client.

The original Sigma source is GPL-3.0 licensed; see `LICENSE` and `NOTICE`.
