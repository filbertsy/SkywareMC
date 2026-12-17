# Skyware

A dark-blue and cyan Minecraft Java client interface prototype built with Fabric.

## Current target
- Minecraft Java: 1.21.4
- Fabric Loader: 0.16.10
- Java: 21

## Download
Every push to `main` builds the client and updates the **Skyware Latest** GitHub prerelease.

1. Open the repository's **Releases** page.
2. Open **Skyware Latest**.
3. Download **Skyware.jar** directly.

No artifact ZIP needs to be extracted. Put the downloaded JAR in your Minecraft `mods` folder alongside Fabric API.

To publish a numbered release, push a tag such as `v0.2.0`. GitHub Actions will build it and attach the same `Skyware.jar` filename to that release.

## Controls
- **Right Shift** — open the ClickGUI
- **Escape** — close the ClickGUI
- Click a category to switch sections.
- Click a module card to toggle its prototype state.

## Project structure
- `src/main/java/dev/skyware/SkywareClient.java` — Fabric client entry point and GUI keybind.
- `src/main/java/dev/skyware/gui/SkywareClickGui.java` — ClickGUI layout and interaction.
- `src/main/resources/fabric.mod.json` — Fabric mod metadata.
- `.github/workflows/build.yml` — automatic build and release workflow.

The current module cards are interface prototypes. Their toggles demonstrate the UI and are not connected to gameplay features yet.
