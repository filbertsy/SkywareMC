package dev.skyware;
import dev.skyware.gui.SkywareClickGui;
import dev.skyware.gui.SkywareNotifications;
import dev.skyware.modules.Aimbot;
import dev.skyware.modules.Triggerbot;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
public final class SkywareClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;
    @Override public void onInitializeClient() {
        SkywareNotifications.initialize();
        Triggerbot.initialize();
        Aimbot.initialize();
        SkywareNotifications.show("Skyware loaded.");
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.skyware.open_gui", InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT, "category.skyware.general"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) client.setScreen(new SkywareClickGui());
        });
    }
}
