# Unported Sigma 1.16.4 visual source

This directory contains visual interface source imported from the old
SigmaClient Minecraft 1.16.4 project for file-by-file migration to the
Minecraft 26.4.1 client. The files are kept in their original package layout so
they can be compared against upstream.

These sources are **not compiled**. Each file is ported and moved from this
directory into `src/main/java` under the same package, then removed from here
once it has been rewritten for the 26.4.1 screen and rendering APIs.

- Upstream: https://github.com/juzibujiji/SigmaClient
- License: GPL-3.0 (see the repository `LICENSE` and `NOTICE`)
- Imported packages: Jello GUI, render helpers, settings UI, visual modules
  and visual module base classes.
- Jello GUI assets live under `src/main/resources/assets/minecraft/com/mentalfrostbyte/gui`.
