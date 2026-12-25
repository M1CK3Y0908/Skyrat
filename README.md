# Sigma 26.4.1 — visual-only direct client

This repository hosts the migration of the old SigmaClient Minecraft 1.16.4 visual client to a
directly modified Minecraft 26.4.1 client. It does not use Fabric, Fabric API, ModernUI or a mod loader.
The previous Fabric-based SkyRat mod is preserved in git history; `main` now carries the direct client.

![Retained SKYRAT loading screen on Minecraft 26.4.1](docs/loading-screen.png)

![Migrated Sigma main menu running on Minecraft 26.4.1](docs/main-menu.png)

![Singleplayer hover state in the migrated Sigma main menu](docs/main-menu-hover.png)

![Retained Sigma Changelog overlay](docs/changelog.png)

![Retained Jello ClickGui with BrainFreeze snow and the migrated visual modules over a blurred 26.4.1 world](docs/clickgui.png)

![Right-click settings panel for the migrated ActiveMods module](docs/clickgui-settings.png)

![Migrated KeyStrokes, ActiveMods, Compass, Coords and SkyRat Watermark HUD in a 26.4.1 world](docs/hud.png)

![Migrated SkyRat / Jello watermark in the top-left HUD](docs/watermark.png)

## Current status

### Loading screen

The old Sigma 1.16.4 loading screen is retained as the startup and resource-reload overlay:

- The original `LoadingScreen` draw path was migrated: the blurred loading background, 75% dark
  overlay, rounded progress bar and centered wordmark keep the legacy geometry and colours. The
  retained `LoadingScreen.xd` is called from `LoadingOverlay.extractRenderState` and draws above the
  vanilla Mojang overlay; `LoadingOverlay` continues to own the reload/fade lifecycle.
- The wordmark is now **SKYRAT PROD** instead of SIGMA PROD. SKYRAT uses the original SF UI Display
  Medium face at the original 210px size; a longer word is not squeezed into the old SIGMA width.
  The loading screen keeps the logo's original 78px display height and lets the wordmark and progress
  bar grow to its natural aspect ratio (521 design pixels instead of 455).
- The loading background and PROD mark use the original 1.16.4 art. The background's old runtime blur
  is baked into `loading/back_loading.png` by `tools/loading-art/LoadingArtGenerator.java`.
- The loading textures are registered early through 26.4 texture providers so they are available
  before the initial resource reload completes. Startup loading, progress updates, the transition to
  the SKYRAT main menu and the final menu were exercised on 26.4.1.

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
- The vanilla 60 FPS cap for screens without a level is replaced for the Sigma main menu by the
  active display's refresh rate. It is read from `Window.getActiveVideoMode()` (with the best
  monitor's current mode as a fallback), so it follows the same display mode that vsync paces to:
  at 120 Hz the main menu's frame limit is 120 FPS. The iconified, AFK and other out-of-level menu
  limits keep their vanilla behaviour.
- Singleplayer opens the vanilla 26.4.1 `SelectWorldScreen`, Options opens `OptionsScreen`,
  Multiplayer is wired to `JoinMultiplayerScreen`, and Exit fades out and stops the client. The
  Singleplayer, Options and Exit paths were exercised locally against 26.4.1.
- Changelog opens the retained `ChangelogScreen` overlay with its scrolling `Change` rows and
  animations. Its data is embedded in the client; the old disk-backed `run/changelog.json`, external
  link opening and OS window-title easter egg are removed. Escape fades the overlay back to the main
  menu (exercised locally).
- Alt Manager, Switch and Realms currently keep their visual hover/click animation but have no
  destination yet; those old destinations depended on account/network services or the Classic mode.
- Connected/click audio, ViaVersion version comparisons, alerts and other non-visual main-menu
  behavior have been removed.

### Visual module core, KeyStrokes and ClickGui

- The old module base, settings classes, event bus and module categories were migrated to a
  visual-only `ModuleManager`. Only retained visual modules exist: currently `ActiveMods`,
  `BrainFreeze`, `Compass`, `Coords`, `KeyStrokes` and `Watermark`. No combat, movement, world,
  player, item or exploit modules are registered.
- `ActiveMods` (the Jello array-list HUD), `KeyStrokes`, `Compass` and `Coords` are migrated from the
  old Jello modules and enabled in the visual-only default profile. Old 1.16.4 keybinding/event-bus
  hooks were adapted to 26.4 `KeyMapping`/player/entity APIs while keeping the original layouts,
  animations and rendering. They render through the injected `Hud.extractRenderState` hook and were
  verified together in a local world on 26.4.1. F1 HUD hiding and the F3 debug overlay suppress the
  applicable HUD elements.
- The retained Jello `ClickGuiScreen` is hosted by `SigmaClickGuiHostScreen` and renders the `Gui`
  panel with the original `PanelGroup`, `ModListView`, `ScrollableContentPanel`, `VerticalScrollBar`,
  `SettingGroup` and `SettingPanel` classes. The world behind it is blurred through 26.4's GUI
  stratum blur, matching the old backdrop.
- `BrainFreeze` and the retained `BrainFreezeOverlay` are migrated: enabling the module draws the
  original animated snow particles over the blurred ClickGui backdrop, behind the panels. The old
  snow/AnimationManager classes were adapted to 26.4 window dimensions and verified in the ClickGui.
  The module is enabled in the visual-only default profile.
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
  profiles/config persistence, Audio/YouTube managers, notifications, Alt Manager) are intentionally
  not being ported.

### Watermark and window title

- A retained Sigma Jello-mode watermark is available as the new `Watermark` visual module. It draws
  the faint `SkyRat` / `Jello` mark at the top-left (top-centre while F3 is open), is enabled in the
  default profile and can be toggled off/on from its ClickGui row.
- `SkyRat` keeps the original SF UI Display Regular 56px watermark size and is not horizontally
  compressed; the lower-left `Jello` subtext is retained. The 1x and 2x image assets are generated by
  `tools/watermark-art/WatermarkArtGenerator.java`.
- The vanilla `Minecraft.createTitle()` result is rewritten so the OS window title reads `SkyRat`
  instead of `Minecraft`, e.g. `SkyRat 26.4.1` at the menu and `SkyRat 26.4.1 - Singleplayer` in a
  world. The version and singleplayer/multiplayer suffix are preserved; the patched-client `*` marker
  is dropped.

### Rendering and font migration layer

- Sigma text now uses the legacy Sigma 1.16.4 rendering strategy: Java AWT rasterises each glyph into
  a Slick-style atlas, stores the AWT advances/line heights, and draws the glyph quads through the
  migrated renderer. The generated atlases live in `assets/minecraft/sigma/font/atlas`; the blurred
  `JelloLightFont18_1` / `JelloMediumFont20_1` shadow variants use the old padding, Gaussian blur and
  Slick draw offsets. This replaces the first 26.4 migration's Minecraft TTF text, which was visibly
  jagged. `tools/font-atlas/FontAtlasGenerator.java` documents and rebuilds the atlases from the
  bundled TTFs.
- Minecraft 26.4 TrueType font definitions under `assets/minecraft/font/sigma` remain as a fallback
  when an atlas asset is unavailable (currently Harmony / custom CJK faces). As in Slick, codepoints
  absent from a Latin atlas are not drawn and add no advance.
- `SigmaFonts` renders aligned AWT-atlas text through the current `GuiGraphicsExtractor`.
- `SigmaUi`, `SigmaTexture`, `SigmaRenderContext` and `SigmaGl` provide 2D image/shape/scissor
  primitives and a compatibility bridge for the legacy retained-mode GUI drawing code.
- Minimal `org.newdawn.slick` compatibility types keep the old GUI source compiling without adding
  Slick, Skija or runtime OpenGL text rendering; AWT is used by the development-time atlas generator.
- `SigmaMenuHostScreen` and `SigmaClickGuiHostScreen` are the 26.4 `Screen` hosts that own the
  retained root GUIs and forward mouse, scroll, keyboard and character input to them.

The rest of the old visual source remains imported under `legacy/visual-src` in its original package
layout and is not compiled until each screen/widget is ported. This includes the settings search/text
widgets, the remaining visual HUD modules (for example InfoHUD/TargetHUD/MiniMap) and other retained
visual screens.

### Direct-client build

- `build.gradle` downloads the official Minecraft 26.4.1 client and compile-time libraries into the
  ignored `.direct/` directory.
- `tools/patcher` merges the Sigma payload into the official client jar, strips the official jar
  signatures, and injects the visual hooks into `TitleScreen`, `Minecraft` (`tick` and
  `createTitle`), `Hud`, `LoadingOverlay` and `FramerateLimitTracker` (`getFramerateLimit`).
- `src/main/java/com/mentalfrostbyte/jello/migration/SigmaHooks.java` is the entry point. The title
  hook replaces the vanilla title screen with the migrated Sigma main menu; the tick, HUD and
  createTitle hooks drive the visual module manager, rewritten SkyRat window title and HUD rendering;
  the FramerateLimitTracker hook raises the main menu's 60 FPS cap to the display refresh rate and
  leaves the other throttles alone;
  the LoadingOverlay hooks register the early loading-screen textures and draw the retained SKYRAT
  loading screen over the vanilla overlay.

Build with JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.3'
.\gradlew.bat clean patchClient
```

The patched client is written to `build/libs/Sigma-26.4.1-client.jar`.

The final client was built from a clean tree and launched on Minecraft 26.4.1 without any migration
JVM flags; the injected title hook reached the migrated main menu with no startup errors. During
development, the Changelog open/Escape-close flow, the retained-module HUD including the Watermark,
the six-row ClickGui with BrainFreeze snow, right-click settings and checkbox interaction were exercised
in a local 26.4.1 world before the migration-only diagnostics were removed. The Watermark was toggled
off through its ClickGui row and confirmed to disappear from the HUD; the OS window title was checked
as `SkyRat 26.4.1 - Singleplayer`. On the 120 Hz test display the main menu reported a 120 FPS limit
and ran at about 119 FPS with vsync both enabled and disabled. The Slick/AWT glyph atlases were also
exercised in the main menu, Changelog, HUD, ClickGui and ActiveMods settings screens. The SKYRAT
loading screen was exercised during startup (including a partially and fully filled progress bar)
and through its transition to the main menu.

To regenerate the font atlases after changing a bundled TTF or adding a font size, run from the
repository root with JDK 25:

```powershell
java tools/font-atlas/FontAtlasGenerator.java
```

To regenerate the SKYRAT wordmark and baked loading background from the bundled source art:

```powershell
java tools/loading-art/LoadingArtGenerator.java
```

To regenerate the SkyRat / Jello watermark pair:

```powershell
java tools/watermark-art/WatermarkArtGenerator.java
```

Then rebuild with `.\gradlew.bat clean patchClient`.

## Scope and known placeholders

- This is a visual-only client. Combat, movement, world, player, item and exploit modules, network/IRC,
  audio/music playback, config/profile disk persistence, chat sending, Alt Manager, external-service
  integration and other non-visual Sigma behavior are not present in the compiled client.
- The retained main menu's Alt Manager, Switch and Realms buttons keep their visual hover/click
  animation but currently have no destination. The remaining optional visual HUD screens/widgets
  (for example InfoHUD/TargetHUD/MiniMap) and other retained visual screens remain available under
  `legacy/visual-src` for a future pass.
- The ClickGui settings panel supports the visual Boolean, Number, Mode, Colour and SubOption setting
  types. The old Input/Textbox/SpeedRamp/FontSwitch setting widgets are not compiled.
- The module registry currently contains the retained `ActiveMods`, `BrainFreeze`, `Compass`, `Coords`,
  `KeyStrokes` and `Watermark` visual modules.
- No Fabric or ModernUI runtime is part of the client.

The original Sigma source is GPL-3.0 licensed; see `LICENSE` and `NOTICE`.
