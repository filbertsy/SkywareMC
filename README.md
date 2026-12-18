# Skyware
A dark navy and cyan Minecraft Java client interface prototype built with Fabric.
Target: Minecraft 1.21.4, Fabric Loader 0.16.10, Java 21.
GitHub Actions builds the remapped client JAR as Skyware.jar. Put it in the mods folder alongside Fabric API.
Right Shift opens the ClickGUI; Escape closes it. Module switches save their state in config/skyware.properties; entries are client-display placeholders.
The root skyware.sh script recreates the Gradle project, Fabric metadata, entry point, ClickGUI, notifications, and README.
It preserves .github/workflows, .git, and itself. Run from the repository root with bash skyware.sh.
