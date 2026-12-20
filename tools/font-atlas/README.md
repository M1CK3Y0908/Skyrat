# Sigma Slick/AWT font atlas generator

Sigma 1.16.4 rendered its text with a vendored Slick `TrueTypeFont`: each glyph was
rasterised by Java AWT with anti-aliasing, packed into a texture atlas, and drawn as a
textured quad. The first 26.4 migration used Minecraft's TTF font renderer instead,
which produced visibly jagged glyphs.

`FontAtlasGenerator.java` recreates the legacy glyph generation offline:

- loads each bundled TTF with the same AWT face and pixel size used by the old
  `ResourceRegistry`;
- creates every glyph bitmap with the Slick `getFontImage` metrics and anti-aliasing;
- packs the glyphs into an atlas using the old Slick spacing rules;
- reproduces the legacy `getFont2` Gaussian-blurred shadow atlases for
  `JelloLightFont18_1` and `JelloMediumFont20_1`;
- writes per-atlas metrics (glyph width/height/advance/source position, AWT line height)
  used by `SigmaFonts`.

Generated files are committed under
`src/main/resources/assets/minecraft/sigma/font/atlas`:

- `<name>.png` — white glyph masks with anti-aliased alpha; rendered with a colour tint.
- `<name>.json` — glyph metrics and the AWT line height.

## Rebuild

From the repository root with JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.3'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java tools/font-atlas/FontAtlasGenerator.java
```

The tool is development-time only; the Minecraft client never runs AWT to render
game text. After regenerating, run `.\gradlew.bat clean patchClient`.
