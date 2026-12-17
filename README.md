# AbyssalCraft 1.21.1

Unofficial Java 21 / NeoForge 1.21.1 port of [Shinoow’s AbyssalCraft](https://github.com/Shinoow/AbyssalCraft).
This is a new-world port. It is not a converter for 1.12.2 saves, and it does not depend on the old Forge binary.

## Development

- Install a JDK 21 (not only a JRE).
- Run `./gradlew build` on Unix or `gradlew.bat build` on Windows.
- Run `./gradlew runClient` to open a disposable NeoForge client.
- Use `./gradlew runGameTestServer` for the GameTest server configuration.
- The mod and its corresponding sources JAR are in `build/libs/`.

See [progress and known differences](docs/PORT_STATUS.md) before treating this as a drop-in replacement for the legacy release.

## Original textures, local use only

No original protected texture, model, or sound is distributed by this repository or by its build. The source project licenses its code separately from its [art and audio](https://github.com/Shinoow/AbyssalCraft/blob/3301772d65f114341e743e5afc51ac1befa27cfe/LICENSE_ASSETS.md).
The port uses vanilla or original replacement assets by default.

To use compatible original textures in your own instance:

1. Download the original **Minecraft 1.12.2** AbyssalCraft JAR from the [publisher’s distribution page](https://www.curseforge.com/minecraft/mc-mods/abyssalcraft/files/all?version=1.12.2). Keep it outside the 1.21.1 `mods` folder.
2. Build or get this port’s **1.21.1** JAR. Put only the modern mod JAR in the 1.21.1 instance’s `mods` folder.
3. Run this from the source checkout. Replace all three paths with your files and **instance folder**. On Unix use `python3` instead of `py -3`.

```powershell
py -3 tools/import_legacy_textures.py "C:\Downloads\AbyssalCraft-1.12.2.jar" "$env:APPDATA\.minecraft" --mod-jar "build\libs\abyssalcraft-0.1.0-alpha.4.jar"
```

4. In the 1.21.1 client, enable **AbyssalCraft Original Textures - local** under **Options → Resource Packs** and move it above **Mod Resources** in the Selected column. The importer writes a separate pack and never changes either JAR. Do not upload or share that pack.

The importer matches block and item texture slots from the old asset metadata without importing its models. Install Pillow (`py -3 -m pip install Pillow`) to enable layered textures and four local creature skins. The Abyssal Zombie skin is converted to modern mirrored limbs. Asorah, Dragon Minion, and Lesser Shoggoth transfer selected legacy surfaces onto the port’s own models; unmapped details keep the built-in artwork. These are not the old models or their emissive layers. For layered Overworld ore textures, add `--minecraft-jar "path\to\versions\1.21.1\1.21.1.jar"` if the vanilla client JAR is not in the instance’s versions folder. Other incompatible UV layouts keep their replacement art. Sounds and models are not imported. To update a pack made by an older importer, move its ZIP out of `resourcepacks`, rerun the installer, then enable the newly generated pack.

## Attribution and licensing

Original game design and upstream source: Shinoow and AbyssalCraft contributors. See `NOTICE`, `LICENSE` (LGPL v3), and `COPYING` (GPL v3 referenced by the LGPL), plus original notices retained on modified upstream files. This is independent and not endorsed by Shinoow.
