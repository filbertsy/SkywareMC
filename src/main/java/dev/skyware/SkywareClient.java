package dev.skyware;

import dev.skyware.gui.SkywareClickGui;
import dev.skyware.gui.SkywareNotifications;
import dev.skyware.modules.ModuleRegistry;
import dev.skyware.modules.combat.CombatHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class SkywareClient implements ClientModInitializer {

    public static final String MOD_ID = "skyware";

    @Nullable
    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        ModuleRegistry.registerAll();
        SkywareNotifications.initialize();
        CombatHandler.initialize();
        SkywareNotifications.show("Skyware loaded.");

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.skyware.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.skyware.general"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client == null || client.player == null) return;
            if (openGuiKey != null) {
                while (openGuiKey.wasPressed()) {
                    if (client.currentScreen instanceof SkywareClickGui gui && !gui.isClosing()) {
                        gui.requestClose();
                    } else if (!(client.currentScreen instanceof SkywareClickGui)) {
                        client.setScreen(new SkywareClickGui());
                    }
                }
            }
        });
    }
}
