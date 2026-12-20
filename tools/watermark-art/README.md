# SkyRat watermark generator

The Sigma 1.16.4 Jello UI draws a faint 170x104 watermark in the top-left of
the HUD: a large `Sigma` word with the smaller `Jello` subtext below. The
Watermark module keeps that reference look, but rebuilds the image with
`SkyRat` in place of `Sigma`.

- `SkyRat` uses the original SF UI Display Regular face at the original large
  56px size, at its natural width (not squeezed into the old Sigma width).
- The original lower-left `Jello` subtext pixels are copied from the supplied
  Sigma sources (`jello_watermark_source.png` /
  `jello_watermark_source@2x.png`).
- The watermark canvas widens from 170x104 to 202x104 (404x208 at 2x); its
  height and low opacity stay the same. The output replaces both
  `sigma/jello_watermark.png`, `sigma/jello_watermark@2x.png` and the legacy
  2x resource under `sigma/textures/ui/legacy/jello_watermark_2x.png`.

## Rebuild

From the repository root with JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.3'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java tools/watermark-art/WatermarkArtGenerator.java
```

Then rebuild with `.\gradlew.bat clean patchClient`.
