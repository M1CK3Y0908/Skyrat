# Sigma 26.4.1 — visual-only direct client migration

This branch is the in-progress migration of the old SigmaClient Minecraft 1.16.4 visual client to a
directly modified Minecraft 26.4.1 client. It does not use Fabric, Fabric API, ModernUI or a mod loader.

The Fabric-based SkyRat mod remains on `main` until this migration produces a runnable and verified
client. The final step of this work is to replace `main` with the migrated Sigma client.

![Migrated Sigma main menu running on Minecraft 26.4.1](docs/main-menu.png)

![Singleplayer hover state in the migrated Sigma main menu](docs/main-menu-hover.png)

![Retained Jello ClickGui over a blurred 26.4.1 world](docs/clickgui.png)

![Right-click settings panel for the migrated ActiveMods module](docs/clickgui-settings.png)

![Migrated KeyStrokes and ActiveMods HUD in a 26.4.1 world](docs/keystrokes-hud.png)

## Current status

### Main menu

The retained Sigma main menu runs on Minecraft 26.4.1 from the migrated 1.16.4 GUI source, not from a
re-creation:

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
- Alt Manager, Switch, Realms and Changelog currently keep their visual hover/click animation but have
  no destination yet. Changelog can reuse the migrated scroll panel widgets; the other destinations
  depend on the later visual-screen pass.
- Connected/click audio, ViaVersion version comparisons, alerts, loading overlays and other
  non-visual main-menu behavior have been removed.

### Visual module core, KeyStrokes and ClickGui

- The old module base, settings classes, event bus and module categories were migrated to a
  visual-only `ModuleManager`. Only retained visual modules exist: currently `ActiveMods` and
  `KeyStrokes`. No combat, movement, world, player, item or exploit modules are registered.
- `ActiveMods` (the Jello array-list HUD) and `KeyStrokes` are migrated from the old Jello modules and
  enabled on startup. Old 1.16.4 keybinding/event-bus hooks were adapted to 26.4 `KeyMapping` state
  polling while keeping the original layouts, animations and rendering. Both render through the
  injected `Hud.extractRenderState` hook and were verified in a local world on 26.4.1. F1 HUD hiding
  and the F3 debug overlay suppress them.
- The retained Jello `ClickGuiScreen` is hosted by `SigmaClickGuiHostScreen` and renders the `Gui`
  panel with the original `PanelGroup`, `ModListView`, `ScrollableContentPanel`, `VerticalScrollBar`,
  `SettingGroup` and `SettingPanel` classes. The world behind it is blurred through 26.4's GUI
  stratum blur, matching the old backdrop.
- Module rows can be toggled; right-clicking a row opens the retained settings panel. `ActiveMods`
  exposes its `Size` (mode dropdown) and `Animations` (checkbox) settings, both rendered by the
  migrated `Dropdown`/`Checkbox`/`Slider`/`ColorPicker` widget set. The settings panel opening and the
  `Animations` checkbox interaction were exercised locally.
- As in the old client, Right Shift is bound to the ClickGui while no screen is open, and Esc or Right
  Shift closes it. The old SDL/GLFW input assumptions were replaced with 26.4 SDL scancodes
  (`InputConstants.KEY_RSHIFT` / `KEY_ESCAPE`).
- The settings panel currently supports the visual setting types Boolean, Number, Mode, Colour and
  SubOption. Input/Textbox/SpeedRamp/FontSwitch are intentionally omitted with their non-visual or
  deprecated widgets. Non-visual ClickGui sections from the old screen (music player, IRC,
  profiles/config persistence, Audio/YouTube managers, notifications, BrainFreeze, Alt Manager) are
  intentionally not being ported.

### Rendering and font migration layer

- Legacy Sigma TrueType fonts are exposed as Minecraft 26.4 font definitions under
  `assets/minecraft/font/sigma`, preserving the AWT FontMetrics line heights used by the original UI.
- `SigmaFonts` renders aligned text through the current `GuiGraphicsExtractor`.
- `SigmaUi`, `SigmaTexture`, `SigmaRenderContext` and `SigmaGl` provide 2D image/shape/scissor
  primitives and a compatibility bridge for the legacy retained-mode GUI drawing code.
- Minimal `org.newdawn.slick` compatibility types keep the old GUI source compiling without adding
  Slick, Skija or OpenGL rendering.
- `SigmaMenuHostScreen` and `SigmaClickGuiHostScreen` are the 26.4 `Screen` hosts that own the
  retained root GUIs and forward mouse, scroll, keyboard and character input to them.

The rest of the old visual source remains imported under `legacy/visual-src` in its original package
layout and is not compiled until each screen/widget is ported. This includes the settings search/text
widgets, Changelog, the remaining visual HUD modules and other retained visual screens.

### Direct-client build

- `build.gradle` downloads the official Minecraft 26.4.1 client and compile-time libraries into the
  ignored `.direct/` directory.
- `tools/patcher` merges the Sigma payload into the official client jar, strips the official jar
  signatures, and injects the visual hooks into `TitleScreen`, `Minecraft` and `Hud`.
- `src/main/java/com/mentalfrostbyte/jello/migration/SigmaHooks.java` is the entry point. The title
  hook replaces the vanilla title screen with the migrated Sigma main menu; the tick and HUD hooks
  drive the visual module manager and HUD rendering.

Build with JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.3'
.\gradlew.bat clean patchClient
```

The patched client is written to `build/libs/Sigma-26.4.1-client.jar`.

Migration-only diagnostics behind JVM switches (`sigma.migration.screenshot`, `.debug`,
`.loadWorld`, `.clickgui`, `.clickguiRightClick`, `.clickguiSettingClick`, `.autoClose`, `.pointer`
and `.autoClick`) are present while screens are being verified and will be removed before the final
client overwrite.

## Next phase

Port the remaining legacy visual source from `legacy/visual-src` into `src/main/java`:

1. Add the remaining visual HUD modules (for example Coords/Compass and a visual-only InfoHUD) so the
   ClickGui gains its category panels and settings coverage grows.
2. Finish the main menu (Changelog and the remaining visual-only destinations).
3. Port the remaining retained visual screens/overlays that do not depend on gameplay, network,
   audio, disk persistence or chat sending.
4. Remove all gameplay, network, audio, disk, chat and other non-visual behavior, then remove the
   migration diagnostics.
5. Run the full local verification and replace `main` with this migration.

No Fabric or ModernUI runtime will be part of the final client.

The original Sigma source is GPL-3.0 licensed; see `LICENSE` and `NOTICE`.
