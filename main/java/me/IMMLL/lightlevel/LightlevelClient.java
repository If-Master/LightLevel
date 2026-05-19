package me.IMMLL.lightlevel;

import me.IMMLL.lightlevel.config.LightConfig;
import me.IMMLL.lightlevel.config.LightConfigScreen;
import me.IMMLL.lightlevel.render.CarpetRenderer;
import me.IMMLL.lightlevel.render.CrossPatternRenderer;
import me.IMMLL.lightlevel.render.NumberRenderer;
import me.IMMLL.lightlevel.scan.LightScanner;
import me.IMMLL.lightlevel.scan.TorchOptimizer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class LightlevelClient implements ClientModInitializer {

    public static LightScanner scanner              = new LightScanner();
    public static TorchOptimizer torchOptimizer     = new TorchOptimizer();
    public static CarpetRenderer carpetRenderer     = new CarpetRenderer();
    public static CrossPatternRenderer crossRenderer = new CrossPatternRenderer();
    public static NumberRenderer numberRenderer     = new NumberRenderer();

    private static KeyBinding toggleKey;
    private static KeyBinding cycleModeKey;
    private static KeyBinding configKey;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("lightlevel", "main"));

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lightlevel.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F4, category
        ));

        cycleModeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lightlevel.cyclemode", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F6, category
        ));

        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lightlevel.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F7, category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                LightLevelMod.config.enabled = !LightLevelMod.config.enabled;
                LightLevelMod.config.save();
                if (client.player != null) {
                    String hudKey = LightLevelMod.config.enabled
                            ? "lightlevel.hud.enabled"
                            : "lightlevel.hud.disabled";
                    client.player.sendMessage(Text.translatable(hudKey), true);
                }
            }

            while (cycleModeKey.wasPressed()) {
                LightConfig.VisualizationMode[] modes = LightConfig.VisualizationMode.values();
                int next = (LightLevelMod.config.visualizationMode.ordinal() + 1) % modes.length;
                LightLevelMod.config.visualizationMode = modes[next];
                LightLevelMod.config.save();
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.literal("Mode: " + LightLevelMod.config.visualizationMode.name()), true);
                }
            }

            while (configKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new LightConfigScreen(null));
                }
            }

            if (LightLevelMod.config.enabled && client.world != null && client.player != null) {
                scanner.update(client.player.getBlockPos(), client.world);
                torchOptimizer.update(scanner.getCache());
            }
        });
    }
}