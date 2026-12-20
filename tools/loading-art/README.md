# SKYRAT loading-screen art generator

The retained Sigma 1.16.4 loading screen drew `sigma/logo.png` over a blurred,
darkened version of `loading/back.png`. In 26.4 the background is baked once at
development time by `LoadingArtGenerator.java`, and the old SIGMA wordmark is
replaced with SKYRAT:

- `back.png` is scaled to 25%, padded by 25px, Gaussian-blurred with the legacy
  kernel and saturation-adjusted by 1.1, producing
  `loading/back_loading.png`;
- `sigma/logo.png` keeps its original 910x156 canvas and pixel-identical PROD
  mark; the SIGMA word is replaced by an SF UI Display Medium SKYRAT word fitted
  to the original word's rectangle.

The runtime client only loads the resulting PNGs; it does not run AWT image
processing.

## Rebuild

From the repository root with JDK 25:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.3'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java tools/loading-art/LoadingArtGenerator.java
```

Then rebuild with `.\gradlew.bat clean patchClient`.
