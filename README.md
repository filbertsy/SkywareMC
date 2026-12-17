# Skyware

A dark-blue and cyan Minecraft Java client interface prototype built with Fabric.

## Current target
- Minecraft Java: 1.21.4
- Fabric Loader: 0.16.10
- Java: 21

## Build
Every push to `main` starts the **Build Skyware** GitHub Actions workflow.

1. Open the repository's **Actions** tab.
2. Select the latest **Build Skyware** run.
3. Wait for the build job to finish.
4. Download the `Skyware-...` artifact from the run's Artifacts section.

The compiled mod JAR is inside the downloaded artifact.

## Controls
- **Right Shift** — open the ClickGUI
- **Escape** — close the ClickGUI
- Click a category to switch sections.
- Click a module card to toggle its prototype state.

## Project structure
- `src/main/java/dev/skyware/SkywareClient.java` — Fabric client entry point and GUI keybind.
- `src/main/java/dev/skyware/gui/SkywareClickGui.java` — ClickGUI layout and interaction.
- `src/main/resources/fabric.mod.json` — Fabric mod metadata.
- `.github/workflows/build.yml` — automatic GitHub Actions build.

The current module cards are interface prototypes. Their toggles demonstrate the UI and are not connected to gameplay features yet.
